package com.samavod.vod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import java.util.concurrent.Executors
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
    private var quotaSessionStartMs=0L
    private fun quotaCounter():FgsQuotaCounter=quota?:FgsQuotaCounter.decode(getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE).getString(QUOTA_KEY,null)).also{quota=it}
    private fun quotaSessionStarted(){quotaSessionStartMs=System.currentTimeMillis()}
    private fun quotaSessionEnded(){
        if(quotaSessionStartMs>0){val counter=quotaCounter();counter.record(quotaSessionStartMs,System.currentTimeMillis());getSharedPreferences(QUOTA_PREFS,MODE_PRIVATE).edit().putString(QUOTA_KEY,counter.encode()).apply();quotaSessionStartMs=0L}
    }
    private fun quotaWarningText():String{
        val open=if(quotaSessionStartMs>0)quotaSessionStartMs else null
        val remainingMin=quotaCounter().remainingMs(System.currentTimeMillis(),open)/60000
        return when(quotaCounter().warning(System.currentTimeMillis(),open)){
            FgsQuotaCounter.Warning.CRITICAL->" • ⚠ dataSync quota nearly exhausted (~$remainingMin min left today)"
            FgsQuotaCounter.Warning.WARN->" • dataSync quota low (~$remainingMin min left today)"
            FgsQuotaCounter.Warning.NONE->""
        }
    }

    override fun onCreate(){super.onCreate();ensureChannel()}
    override fun onBind(intent:Intent?):IBinder?=null
    // Android 15+ limits dataSync foreground services; pause the saved scan so it can be resumed later instead of being killed with an ANR.
    override fun onTimeout(startId:Int,fgsType:Int){if(currentRunId>0)database?.setScanStatus(currentRunId,"Paused");finishService()}

    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        val action=intent?.action
        when(action){
            ACTION_PAUSE->{control.pause();if(currentRunId>0)database?.setScanStatus(currentRunId,"Paused");publish();if(!running.get())stopSelf();return START_STICKY}
            ACTION_RESUME->{control.resume();if(currentRunId>0)database?.setScanStatus(currentRunId,"Running");publish();if(!running.get())stopSelf();return START_STICKY}
            ACTION_CANCEL->{control.cancel();if(!running.get()){database().resumableScan()?.let{database().finishScan(it.id,it.count,"Cancelled","Cancelled by user")};stopSelf()};return START_STICKY}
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
            val profiles=db.accounts();val account=profiles.firstOrNull{it.baseUrl==accountUrl}?:throw IllegalStateException("The saved OpenList account no longer exists")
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
            db.finishScan(runId,result.size,"Completed",diff=scanner.lastDiff);if(taskId>0)db.updateTask(taskId,"Completed",1)
            done=true
        }catch(error:Exception){
            val cancelled=error is InterruptedException||activeScanner?.isCancelled==true
            val paused=runId>0&&db.resumableScan()?.status=="Paused"
            when{paused->db.setScanStatus(runId,"Paused");cancelled->db.finishScan(runId,currentCount,"Cancelled","Cancelled by user");else->db.finishScan(runId,currentCount,"Failed",error.message?:"Scan failed")}
            if(taskId>0)db.updateTask(taskId,if(paused)"Paused" else if(cancelled)"Cancelled" else "Failed",error=error.message.orEmpty())
            AppLog.error("remote scan service",error)
        }finally{
            activeScanner=null;running.set(false)
            // A request that arrived for the run that just ended must not leak into the next one.
            control.detach()
            if(done||activeScanner==null&&database().resumableScan()==null)finishService()else publish()
        }
    }

    private fun database()=database?:ScanDatabase(this).also{database=it}
    private fun finishService(){quotaSessionEnded();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()}
    private fun ensureChannel(){if(Build.VERSION.SDK_INT>=26){getSystemService(NotificationManager::class.java)?.createNotificationChannel(NotificationChannel(CHANNEL_ID,"Library scan",NotificationManager.IMPORTANCE_LOW).apply{description="Shows ongoing OpenList scan progress"})}}
    private fun publish(){if(running.get())getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID,notification("$currentMode • $currentCount items • $currentPath"+quotaWarningText()))}
    @Suppress("DEPRECATION")
    private fun notification(text:String):Notification{
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val cancel=PendingIntent.getService(this,1,Intent(this,RemoteScanService::class.java).setAction(ACTION_CANCEL),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=Notification.Builder(this,CHANNEL_ID)
        return builder.setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle("SAMAVOD • OpenList scan").setContentText(text.take(150)).setContentIntent(open).setOngoing(running.get()).addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,android.R.drawable.ic_media_pause),"Cancel",cancel).build()).build()
    }

    override fun onDestroy(){activeScanner?.cancel();worker.shutdownNow();database?.close();database=null;super.onDestroy()}

    companion object{
        private const val CHANNEL_ID="samavod_remote_scan"
        private const val QUOTA_PREFS="fgs_quota"
        private const val QUOTA_KEY="sessions"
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
        fun start(context:Context,id:Long,account:String,mode:String,root:String,taskId:Long=0L){val intent=Intent(context,RemoteScanService::class.java).setAction(ACTION_START).putExtra(EXTRA_RUN_ID,id).putExtra(EXTRA_ACCOUNT,account).putExtra(EXTRA_MODE,mode).putExtra(EXTRA_ROOT,root).putExtra(EXTRA_TASK_ID,taskId);if(Build.VERSION.SDK_INT>=26)context.startForegroundService(intent)else context.startService(intent)}
        // Only ACTION_RECOVER calls startForeground(); pause/resume/cancel on a dead service would crash after startForegroundService().
        fun control(context:Context,action:String){val intent=Intent(context,RemoteScanService::class.java).setAction(action);if(Build.VERSION.SDK_INT>=26&&action==ACTION_RECOVER)context.startForegroundService(intent)else context.startService(intent)}
    }
}
