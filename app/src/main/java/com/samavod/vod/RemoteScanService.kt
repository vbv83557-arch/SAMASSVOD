package com.samavod.vod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.edit
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class RemoteScanService : Service() {
    private val worker=Executors.newSingleThreadExecutor()
    private var database:ScanDatabase?=null
    private var activeScanner:RemoteLibraryScanner?=null
    // Control can arrive while the worker is still preparing the scanner. The gate remembers those
    // requests and applies them to the run that is about to be published (see ScanControlGate).
    private val control=ScanControlGate()
    private val running=AtomicBoolean(false)
    private var currentRunId=0L
    private var currentMode="FULL"
    private var currentCount=0
    private var currentPath="/"
    // dataSync quota accounting (batch 3 task 6): approximate local counter, persisted across
    // service restarts; the system timer stays authoritative. Warning surfaces in the scan
    // notification; any richer UI display is left to the project lead.
    private var quota:FgsQuotaCounter?=null
    // Session state is touched from the main thread (start/end), the scan
    // worker (publish) and the heartbeat timer, so transitions hold
    // quotaLock and the fields are volatile for lock-free readers.
    private val quotaLock=Any()
    @Volatile private var quotaSessionStartMs=0L
    @Volatile private var quotaSessionLastSeenMs=0L
    private var quotaHeartbeatTimer:ScheduledExecutorService?=null
    private fun quotaCounter():FgsQuotaCounter=quota?:FgsQuotaCounter.decode(getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE).getString(QUOTA_KEY,null)).also{quota=it}
    // A repeated start while a session is already open keeps the earliest start: the FGS
    // stayed foreground throughout, so overwriting would erase the earlier slice (batch 7 task 2).
    // Batch 8 task 1: the open start is persisted synchronously (commit, not apply) before
    // foreground work begins, so a process kill without onDestroy no longer loses the slice.
    // A persisted open value found here belongs to a killed process: recover it (closed at
    // its last heartbeat, see FgsOpenSession) and replace it with the new session in the
    // same commit that stores the recovered sessions, so it cannot be recovered twice.
    private fun quotaSessionStarted(){synchronized(quotaLock){
        if(quotaSessionStartMs>0)return
        val prefs=getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE)
        val counter=quotaCounter()
        val now=System.currentTimeMillis()
        FgsOpenSession.recover(counter,prefs.getString(QUOTA_OPEN_KEY,null),now)
        quotaSessionStartMs=now;quotaSessionLastSeenMs=now
        prefs.edit(commit=true){putString(QUOTA_KEY,counter.encode());putString(QUOTA_OPEN_KEY,FgsOpenSession.encode(now,now))}
    }}
    // Throttled heartbeat bounding the slice lost to a kill to the time since
    // the last heartbeat. Driven by a periodic timer (batch 11 task 101), not
    // only by publish(): a long page fetch with no progress callbacks used to
    // leave lastSeen at the session start, so a kill then recovered a
    // zero-length slice and lost the whole foreground time. commit(), not
    // apply(): an apply() still queued when the process is killed never
    // reaches disk, which is exactly the case the heartbeat exists for; once
    // a minute the synchronous write is cheap.
    private fun quotaSessionHeartbeat(){synchronized(quotaLock){
        if(quotaSessionStartMs<=0)return
        val now=System.currentTimeMillis()
        if(!FgsOpenSession.heartbeatDue(quotaSessionLastSeenMs,now,QUOTA_HEARTBEAT_MS))return
        quotaSessionLastSeenMs=now
        getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE).edit(commit=true){putString(QUOTA_OPEN_KEY,FgsOpenSession.encode(quotaSessionStartMs,now))}
    }}
    private fun quotaSessionEnded(){synchronized(quotaLock){
        val prefs=getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE)
        if(quotaSessionStartMs>0){
            val counter=quotaCounter();counter.record(quotaSessionStartMs,System.currentTimeMillis())
            // Record + clear the open value in one commit: a kill between the two would
            // otherwise recover an already-recorded slice (harmless, usedMs merges, but
            // the persisted state should say the session ended).
            prefs.edit(commit=true){putString(QUOTA_KEY,counter.encode());remove(QUOTA_OPEN_KEY)}
            quotaSessionStartMs=0L;quotaSessionLastSeenMs=0L
        }else{
            // No session opened in this process (e.g. cancel/destroy after a kill-restart):
            // a persisted open value is a killed session, recover it instead of dropping it.
            val encoded=prefs.getString(QUOTA_OPEN_KEY,null)?:return
            val counter=quotaCounter()
            FgsOpenSession.recover(counter,encoded,System.currentTimeMillis())
            prefs.edit(commit=true){putString(QUOTA_KEY,counter.encode());remove(QUOTA_OPEN_KEY)}
        }
    }}
    private fun quotaWarningText():String{
        val open=if(quotaSessionStartMs>0)quotaSessionStartMs else null
        // One clock read and one session merge per publish: the minutes shown
        // and the warning level now always describe the same instant.
        val counter=quotaCounter();val remaining=counter.remainingMs(System.currentTimeMillis(),open);val remainingMin=remaining/60000
        return when(counter.warningForRemaining(remaining)){
            FgsQuotaCounter.Warning.CRITICAL->" • ⚠ dataSync quota nearly exhausted (~$remainingMin min left today)"
            FgsQuotaCounter.Warning.WARN->" • dataSync quota low (~$remainingMin min left today)"
            FgsQuotaCounter.Warning.NONE->""
        }
    }

    override fun onCreate(){super.onCreate();ensureChannel()
        // Periodic quota heartbeat independent of scan progress (see
        // quotaSessionHeartbeat). Daemon thread; shut down in onDestroy. The
        // heartbeat itself no-ops while no session is open.
        quotaHeartbeatTimer=Executors.newSingleThreadScheduledExecutor{runnable->Thread(runnable,"fgs-quota-heartbeat").apply{isDaemon=true}}
            .also{it.scheduleAtFixedRate({quotaSessionHeartbeat()},QUOTA_HEARTBEAT_MS,QUOTA_HEARTBEAT_MS,TimeUnit.MILLISECONDS)}
    }
    override fun onBind(intent:Intent?):IBinder?=null
    // Android 15+ limits dataSync foreground services; pause the saved scan so it can be resumed later instead of being killed with an ANR.
    // Hardened (batch 3 task 5): stop the scanner explicitly instead of relying on onDestroy,
    // mark Paused even if the timeout lands before runScan published currentRunId, and stop
    // immediately. The worker's terminal write goes through FgsTimeoutPolicy so it can never
    // overwrite this Paused with Completed/Failed/Cancelled.
    override fun onTimeout(startId:Int,fgsType:Int){
        control.pause();activeScanner?.cancel()
        val db=database();val runId=FgsTimeoutPolicy.timeoutRunId(currentRunId,db.resumableScan()?.id)
        if(runId>0)db.setScanStatus(runId,"Paused")
        finishService()
    }

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val action=intent?.action
        when(action){
            // Pause ends the foreground service (batch 3 task 4): a paused scan must not keep
            // burning the dataSync quota parked in the checkpoint loop. The worker unwinds at
            // its next checkpoint with progress saved, then runScan's finally stops the FGS.
            ACTION_PAUSE->{val live=control.pauseStop();if(currentRunId>0)database?.setScanStatus(currentRunId,"Paused");if(!live||!running.get())finishService();return START_STICKY}
            // Resume after a pause-stop restarts the service/run from the saved checkpoint;
            // resume of a still-running (legacy parked) run just unpauses it. ACTION_RESUME
            // always arrives via startForegroundService(), so startForeground() must run first
            // in both cases or Android kills the service with
            // ForegroundServiceDidNotStartInTimeException (publish() is only notify()).
            ACTION_RESUME->{quotaSessionStarted();startForeground(NOTIFICATION_ID,notification(NotificationTexts.scanPreparing(LanguageManager.rtl(this))));if(running.get()){control.resume();if(currentRunId>0)database?.setScanStatus(currentRunId,"Running");publish()}else{worker.submit{resumeSavedScan()}};return START_STICKY}
            ACTION_CANCEL->{control.cancel();if(!running.get()){database().resumableScan()?.let{database().finishScan(it.id,it.count,"Cancelled","Cancelled by user")};quotaSessionEnded();stopSelf()};return START_STICKY}
        }
        quotaSessionStarted();startForeground(NOTIFICATION_ID,notification("Preparing scan…"))
        if(action==ACTION_START){val id=intent.getLongExtra(EXTRA_RUN_ID,0L);val account=intent.getStringExtra(EXTRA_ACCOUNT).orEmpty();val mode=intent.getStringExtra(EXTRA_MODE).orEmpty();val root=intent.getStringExtra(EXTRA_ROOT).orEmpty();val taskId=intent.getLongExtra(EXTRA_TASK_ID,0L);worker.submit{runScan(id,account,mode,root,taskId)}}
        else worker.submit{resumeSavedScan()}
        return START_STICKY
    }

    private fun resumeSavedScan(){
        val db=database()
        val saved=db.resumableScan()
        if(saved==null){finishService();return}
        runScan(saved.id,saved.account,saved.mode,saved.root,0L)
    }

    @Synchronized private fun runScan(runId:Long,accountUrl:String,mode:String,root:String,taskId:Long){
        if(!running.compareAndSet(false,true))return
        currentRunId=runId;currentMode=mode;currentCount=database().remoteScanCheckpointCount(runId);currentPath=database().resumableScan()?.activePath?:root
        val db=database();var done=false
        try{
            val profiles=db.accounts();val account=findSavedAccount(profiles,accountUrl)?:throw IllegalStateException("The saved OpenList account no longer exists")
            val token=AccountRepository(db,SecureStore(this)).token(account);if(token.isBlank())throw IllegalStateException("Re-enter the OpenList token for this account to resume scanning")
            db.setScanStatus(runId,"Running")
            val cache=CacheManager(this,db);val repository=OpenListRepository(OpenListApi(ConnectionConfig(account.baseUrl,token)),cache,account.baseUrl)
            val scanner=RemoteLibraryScanner(account.baseUrl,repository,db)
            // Prepare the run generation while the scanner is still private: a cancel/pause that
            // lands after publishing must be observed by scan() instead of being reset away.
            scanner.beginRun()
            activeScanner=scanner
            control.attach(scanner)
            val result=scanner.scan(root,mode,runId){count,path->currentCount=count;currentPath=path;db.updateScanProgress(runId,count,path);publish()}
            // A timeout/pause may have marked Paused while the last page was in flight; that
            // Paused wins over this Completed write or the resumable checkpoint is lost.
            if(FgsTimeoutPolicy.pausedWins(db.resumableScan()?.status)){db.setScanStatus(runId,"Paused");if(taskId>0)db.updateTask(taskId,"Paused")}
            else{db.finishScan(runId,result.size,"Completed",diff=scanner.lastDiff);if(taskId>0)db.updateTask(taskId,"Completed",1)}
            done=true
        }catch(error:Exception){
            // FgsTimeoutPolicy decides (Paused persisted or ScanPausedException wins);
            // a pause-stop request that unwound as a generic error is still Paused (#253).
            val status=if(activeScanner?.isPauseStopRequested==true)"Paused" else FgsTimeoutPolicy.finalStatus(db.resumableScan()?.status,error,activeScanner?.isCancelled==true)
            when(status){"Paused"->db.setScanStatus(runId,"Paused");"Cancelled"->db.finishScan(runId,currentCount,"Cancelled","Cancelled by user");else->db.finishScan(runId,currentCount,"Failed",error.message?:"Scan failed")}
            if(taskId>0)db.updateTask(taskId,status,error=error.message.orEmpty())
            AppLog.error("remote scan service",error)
        }finally{
            activeScanner=null;running.set(false)
            // A request that arrived for the run that just ended must not leak into the next one.
            control.detach()
            // A paused run ends the FGS too: its checkpoint is saved and resume restarts the
            // service, so nothing may stay foreground while Paused.
            if(done||database().resumableScan()?.status=="Paused"||database().resumableScan()==null)finishService()else publish()
        }
    }

    private fun database()=database?:ScanDatabase(this).also{database=it}
    private fun finishService(){quotaSessionEnded();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}
    private fun ensureChannel(){getSystemService(NotificationManager::class.java)?.createNotificationChannel(NotificationChannel(CHANNEL_ID,NotificationTexts.scanChannel(LanguageManager.rtl(this)),NotificationManager.IMPORTANCE_LOW).apply{description=NotificationTexts.scanChannelDescription(LanguageManager.rtl(this@RemoteScanService))})}
    private fun publish(){quotaSessionHeartbeat();if(running.get())getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID,notification(NotificationTexts.scanProgress(LanguageManager.rtl(this),currentMode,currentCount,currentPath)+quotaWarningText()))}
    // Progress publishes rebuild the notification per scanned folder; the
    // pending intents and cancel icon never change for this service instance,
    // so they are created once instead of on every publish. The intents carry
    // no extras, so the cached instances are the ones FLAG_UPDATE_CURRENT
    // would have returned each time. Title/cancel text stay per-call below,
    // so a language/RTL change is still picked up on the next publish.
    private val openPendingIntent by lazy{PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)}
    private val cancelPendingIntent by lazy{PendingIntent.getService(this,1,Intent(this,RemoteScanService::class.java).setAction(ACTION_CANCEL),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)}
    private val cancelIcon by lazy{android.graphics.drawable.Icon.createWithResource(this,android.R.drawable.ic_media_pause)}
    @Suppress("DEPRECATION")
    private fun notification(text:String):Notification{
        val builder=Notification.Builder(this,CHANNEL_ID)
        return builder.setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle(NotificationTexts.scanTitle(LanguageManager.rtl(this))).setContentText(text.take(150)).setContentIntent(openPendingIntent).setOngoing(running.get()).addAction(Notification.Action.Builder(cancelIcon,NotificationTexts.cancel(LanguageManager.rtl(this)),cancelPendingIntent).build()).build()
    }

    override fun onDestroy(){quotaHeartbeatTimer?.shutdownNow();quotaHeartbeatTimer=null;quotaSessionEnded();activeScanner?.cancel();worker.shutdownNow();database?.close();database=null;super.onDestroy()}

    companion object{
        private const val CHANNEL_ID="samavod_remote_scan"
        private const val QUOTA_PREFS="fgs_quota"
        private const val QUOTA_KEY="sessions"
        private const val QUOTA_OPEN_KEY="open_session"
        private const val QUOTA_HEARTBEAT_MS=60_000L
        private const val NOTIFICATION_ID=73115
        private const val EXTRA_RUN_ID="run_id"
        private const val EXTRA_TASK_ID="task_id"
        private const val EXTRA_ACCOUNT="account"
        private const val EXTRA_MODE="mode"
        private const val EXTRA_ROOT="root"
        const val ACTION_START="com.samavod.vod.action.SCAN_START"
        const val ACTION_PAUSE="com.samavod.vod.action.SCAN_PAUSE"
        const val ACTION_RESUME="com.samavod.vod.action.SCAN_RESUME"
        const val ACTION_CANCEL="com.samavod.vod.action.SCAN_CANCEL"
        const val ACTION_RECOVER="com.samavod.vod.action.SCAN_RECOVER"
        // A scan can be started/resumed with a raw spelling of the account
        // (case, default port, trailing slash) while saved profiles are
        // canonical (P12); match by canonical identity so a live account is
        // not reported as deleted. A non-default port stays different.
        internal fun findSavedAccount(profiles:List<AccountProfile>,accountUrl:String):AccountProfile?{
            val wanted=AccountTokenKey.normalize(accountUrl)
            return profiles.firstOrNull{AccountTokenKey.normalize(it.baseUrl)==wanted}
        }
        fun start(context:Context,id:Long,account:String,mode:String,root:String,taskId:Long=0L){val intent=Intent(context,RemoteScanService::class.java).setAction(ACTION_START).putExtra(EXTRA_RUN_ID,id).putExtra(EXTRA_ACCOUNT,account).putExtra(EXTRA_MODE,mode).putExtra(EXTRA_ROOT,root).putExtra(EXTRA_TASK_ID,taskId);context.startForegroundService(intent)}
        // ACTION_RECOVER and ACTION_RESUME call startForeground() (resume restarts a pause-stopped
        // service from its checkpoint), so both must arrive via startForegroundService(). Pause and
        // cancel never promote a dead service, so they stay plain startService().
        fun control(context:Context,action:String){val intent=Intent(context,RemoteScanService::class.java).setAction(action);if(action==ACTION_RECOVER||action==ACTION_RESUME)context.startForegroundService(intent)else context.startService(intent)}
    }
}
