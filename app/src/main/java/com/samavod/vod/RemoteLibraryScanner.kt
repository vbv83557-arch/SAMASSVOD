package com.samavod.vod

import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class RemoteLibraryScanner(
    private val accountUrl:String,
    private val repository:OpenListRepository,
    private val db:ScanDatabase,
    private val listPage:(String,Int,Int,Boolean,RequestCancellation)->ApiResult<DirectoryPage> = repository::list,
){
    private val cancelled=AtomicBoolean(false)
    private val paused=AtomicBoolean(false)
    // Pause-and-stop: the user paused and the foreground service is ending, so the run must
    // unwind at the next checkpoint (checkpoint rows stay saved) instead of parking in the
    // paused loop while the dataSync quota burns. Resume starts a fresh service/run.
    private val pauseStopRequested=AtomicBoolean(false)
    // Monotonic count of cancel requests. A cancel that lands exactly while a new run resets
    // its state must survive that reset instead of being swallowed.
    private val cancelRequests=AtomicLong(0L)
    private val stateLock=Any()
    /** Test hook: runs right after a new run resets its state, inside the reset boundary. */
    @Volatile internal var afterRunStateReset:(()->Unit)?=null
    /** Test hook: runs the first time a checkpoint starts waiting because the run is paused. */
    @Volatile internal var onPauseWait:(()->Unit)?=null
    // Set by beginRun(), which the service calls before it publishes this scanner to external
    // control. scan() then inherits that generation instead of taking a snapshot after a cancel
    // may already have arrived.
    @Volatile private var preparedGeneration:Long?=null
    @Volatile private var requestCancellation=RequestCancellation()
    @Volatile private var activeRunId=0L
    @Volatile private var requestsMade=0
    @Volatile private var foldersSkipped=0
    @Volatile private var requestsAvoided=0
    @Volatile private var retryCount=0
    @Volatile var lastDiff:InventoryDiff=InventoryDiff();private set
    val isCancelled get()=cancelled.get()
    /** True while the run is parked in the paused checkpoint. */
    internal val isPaused get()=paused.get()
    fun cancel(){
        // Count first: a scan that starts after this point must observe the request.
        cancelRequests.incrementAndGet()
        cancelled.set(true)
        requestCancellation.cancel()
    }
    fun pause(value:Boolean){paused.set(value)}
    /** Pause and unwind at the next checkpoint so the FGS can end; saved progress is kept. */
    fun requestPauseStop(){pauseStopRequested.set(true);paused.set(true);requestCancellation.cancel()}
    internal val isPauseStopRequested get()=pauseStopRequested.get()
    private fun resetRunStateLocked(){
        cancelled.set(false);paused.set(false);pauseStopRequested.set(false);requestCancellation=RequestCancellation();lastDiff=InventoryDiff()
    }
    /**
     * Prepares a run before the scanner becomes reachable by external cancel/pause control.
     *
     * The service publishes `activeScanner` and only then calls [scan]. Any control that lands in
     * that window must not be erased by scan's state reset, so the reset and the cancel-count
     * snapshot both happen here, while the scanner is still private to the caller.
     */
    internal fun beginRun():Long=synchronized(stateLock){
        val generation=cancelRequests.get()
        resetRunStateLocked()
        preparedGeneration=generation
        generation
    }
    private fun checkpoint(){
        // The hook fires once per checkpoint, before the wait, so a test can observe the paused
        // state deterministically instead of sleeping and hoping.
        if(paused.get()&&!cancelled.get())onPauseWait?.invoke()
        while(paused.get()&&!cancelled.get()&&!pauseStopRequested.get()){Thread.sleep(150)}
        if(pauseStopRequested.get()&&!cancelled.get())throw ScanPausedException()
        if(cancelled.get()||Thread.currentThread().isInterrupted)throw InterruptedException("Scan cancelled")
    }

    private fun getPage(path:String,page:Int):DirectoryPage{
        var attempt=0
        while(true){
            checkpoint()
            requestsMade++;db.updateScanTelemetry(activeRunId,requestsMade,foldersSkipped,requestsAvoided,retryCount)
            when(val result=listPage(path,page,100,true,requestCancellation)){
                is ApiResult.Success->return result.value
                is ApiResult.Cancelled->throw InterruptedException("Scan cancelled")
                is ApiResult.Loading->throw IllegalStateException("Request did not start")
                is ApiResult.Failure->{
                    val cause=result.cause
                    val transient=cause is SocketTimeoutException||cause is ConnectException||cause is SocketException||result.message.contains("SQLITE_BUSY",true)||result.message.contains("database is locked",true)
                    if(!transient||attempt>=3)throw IllegalStateException(path+": "+result.message,cause)
                    val delay=300L shl attempt;attempt++;retryCount++;db.updateScanTelemetry(activeRunId,requestsMade,foldersSkipped,requestsAvoided,retryCount)
                    val until=android.os.SystemClock.elapsedRealtime()+delay
                    while(android.os.SystemClock.elapsedRealtime()<until){checkpoint();Thread.sleep(50)}
                }
            }
        }
    }

    // A file with a hash is reliable without parsing its modified stamp at all;
    // both checks are pure, so testing the hash first changes nothing else.
    private fun reliableListing(items:List<FileItem>)=items.all{item->if(item.isDirectory)reliableModifiedValue(item.modified) else !item.hash.isNullOrBlank()||reliableModifiedValue(item.modified)}
    private fun folderFingerprint(items:List<FileItem>):String=remoteFolderFingerprint(items)

    fun scan(root:String="/",mode:String="FULL",runId:Long,onProgress:(Int,String)->Unit):List<FileItem>{
        require(mode in setOf("FULL","UPDATE","TEMP","SMART"))
        // A cancelled RequestCancellation token is sticky (no reset), so a scanner instance
        // reused after cancel() would fail every later run. Start each run with fresh state.
        // The reset must not swallow a cancel() that arrives at the same moment: compare the
        // cancel count taken before the reset and restore the request if it moved.
        val entryCancelCount=cancelRequests.get()
        synchronized(stateLock){
            val prepared=preparedGeneration
            preparedGeneration=null
            if(prepared==null){
                cancelled.set(false);paused.set(false);pauseStopRequested.set(false);requestCancellation=RequestCancellation();lastDiff=InventoryDiff()
                afterRunStateReset?.invoke()
                if(cancelRequests.get()!=entryCancelCount){cancelled.set(true);requestCancellation.cancel()}
            }else{
                // beginRun() already reset the state before this scanner was published. Only a
                // cancel that arrived after that snapshot still has to claim this run.
                afterRunStateReset?.invoke()
                if(cancelRequests.get()!=prepared){cancelled.set(true);requestCancellation.cancel()}
            }
        }
        // A cancel that already claimed this run must not open a checkpoint it will never publish.
        if(cancelled.get())throw InterruptedException("Scan cancelled")
        activeRunId=runId;requestsMade=0;foldersSkipped=0;requestsAvoided=0;retryCount=0
        db.beginRemoteScanCheckpoint(runId,accountUrl,mode,root)
        while(true){
            checkpoint()
            val path=db.nextRemoteScanFolder(runId)?:break
            // Checkpoint rows for this run are only added by
            // recordRemoteScanFolder at the end of a folder iteration (pages
            // land in the separate page-items table), so one COUNT(*) per
            // folder serves every safety check below instead of re-scanning
            // up to 30,000 checkpoint rows on every page.
            val checkpointCount=db.remoteScanCheckpointCount(runId)
            if(checkpointCount>=30_000)throw IllegalStateException("Safety limit reached; refusing to commit a partial inventory")
            db.beginRemoteScanFolder(runId,path)
            var cursor=db.remoteScanPageCursor(runId)
            val direct=mutableListOf<FileItem>();var page=cursor.nextPage;var total=cursor.total
            if(cursor.activePath==path&&page>1){
                val first=getPage(path,1)
                if(first.fromStaleCache)throw IllegalStateException(path+": refusing cached data while validating a resumed folder")
                val currentFirstPage=folderFingerprint(first.items)
                if(first.total!=cursor.total||currentFirstPage!=cursor.firstPageFingerprint){
                    db.resetRemoteScanPages(runId,path);cursor=db.remoteScanPageCursor(runId);page=1;total=0
                }else{
                    direct.addAll(db.remoteScanPageItems(runId,path));total=first.total
                }
            }
            while(true){
                checkpoint()
                val listing=getPage(path,page)
                checkpoint()
                if(listing.fromStaleCache)throw IllegalStateException(path+": refusing cached data for index reconciliation")
                if(checkpointCount+direct.size+listing.items.size>30_000)throw IllegalStateException("Safety limit reached; refusing to commit a partial inventory")
                if(page==1){total=listing.total}else if(listing.total!=total)throw IllegalStateException(path+": directory changed during pagination; retry to validate saved pages")
                val firstPage=if(page==1)folderFingerprint(listing.items)else ""
                db.saveRemoteScanPage(runId,path,page,total,firstPage,listing.items)
                direct.addAll(listing.items);page++
                if((page-1)*100>=total)break
            }
            checkpoint()
            val currentFingerprint=folderFingerprint(direct)
            val canSkip=mode=="SMART"&&reliableListing(direct)&&db.folderFingerprint(accountUrl,path)==currentFingerprint
            val subtree=if(canSkip)db.remoteSubtree(accountUrl,path)else emptyList()
            if(checkpointCount+direct.size+subtree.size>30_000)throw IllegalStateException("Safety limit reached; refusing to commit a partial inventory")
            val retained=if(canSkip)db.folderFingerprintsUnder(accountUrl,path)else emptyMap()
            if(canSkip){foldersSkipped+=retained.size;requestsAvoided+=db.cachedSubtreeRequestCount(accountUrl,path)}
            val children=if(canSkip)emptyList()else direct.filter{it.isDirectory}.map{it.path}
            db.recordRemoteScanFolder(runId,path,direct+subtree,children,currentFingerprint,retained)
            db.updateScanTelemetry(runId,requestsMade,foldersSkipped,requestsAvoided,retryCount)
            val recordedCount=db.remoteScanCheckpointCount(runId)
            db.updateScanProgress(runId,recordedCount,db.nextRemoteScanFolder(runId)?:path)
            onProgress(recordedCount,path)
        }
        checkpoint()
        val found=db.remoteScanCheckpointItems(runId);val fingerprints=db.remoteScanCheckpointFingerprints(runId)
        if(mode=="TEMP")db.replaceTemporaryScan(accountUrl,root,found)
        else if(root=="/")lastDiff=db.commitRemoteScan(accountUrl,found,replace=true,folderFingerprints=fingerprints)
        else{
            // Path Scan publish happens only after the full traversal above succeeded
            // (checkpoint() throws on cancel/failure before this point). Remove rows that
            // vanished under the scanned root instead of leaving them indexed forever;
            // rows outside the root are untouched.
            lastDiff=db.commitRemotePathScan(accountUrl,root,found,fingerprints)
        }
        db.clearRemoteScanCheckpoint(runId)
        return found
    }
}

/**
 * True when [value] is a trustworthy modified stamp: a positive epoch number or a
 * parseable ISO instant/offset date-time. The common OpenList shape
 * (yyyy-MM-ddTHH:mm:ss[.fraction](Z|±HH:mm)) is accepted via the already-merged
 * [StrictIsoModified] fast parse instead of Instant.parse for every item of every
 * SMART folder listing; anything it does not prove valid (null) falls through to
 * the original parse attempts, so the result is identical for every input. This
 * reuses the merged helper rather than duplicating its strict-shape check.
 */
internal fun reliableModifiedValue(value:String):Boolean{
    val text=value.trim();if(text.isBlank()||text=="0"||text=="null")return false
    if(text.toLongOrNull()?.let{it>0}==true)return true
    if(StrictIsoModified.parseMillisOrNull(text)!=null)return true
    return try{Instant.parse(text);true}catch(_:Exception){try{OffsetDateTime.parse(text);true}catch(_:Exception){false}}
}

/** Paths already indexed under [root] that a completed Path Scan no longer reports. */
internal fun staleInventoryPaths(existing:List<FileItem>,found:List<FileItem>,root:String):List<String>{
    // Canonical spellings on every side: a "//Movies//" root or a
    // twin-spelled found/existing path is the same folder/file.
    val normalized=RemoteInventoryPolicy.canonicalPath(root).ifBlank{"/"}
    val prefix=if(normalized=="/")"/" else normalized+"/"
    val keep=found.mapTo(HashSet()){RemoteInventoryPolicy.canonicalPath(it.path)}
    return existing.map{RemoteInventoryPolicy.canonicalPath(it.path)}
        .filter{it.startsWith(prefix)&&it!=normalized&&it !in keep}
        .distinct().sorted()
}

/** The run was paused and the foreground service is ending; checkpoint progress stays resumable. */
internal class ScanPausedException : InterruptedException("Scan paused")

/**
 * SHA-256 folder fingerprint, streamed field by field (P0-04).
 *
 * The digest input is byte-for-byte the previous material: items sorted by
 * path (stable for duplicate paths), fields joined by U+001F, rows joined
 * by "\n", UTF-8. Stored fingerprints therefore stay valid across the
 * change and SMART scans keep reusing unchanged subtrees. What disappears
 * is the one giant intermediate string (plus a list and joined string per
 * item and a String.format per digest byte) for large folders.
 */
internal fun remoteFolderFingerprint(items:List<FileItem>):String{
    val digest=java.security.MessageDigest.getInstance("SHA-256")
    val fieldSeparator=byteArrayOf(0x1f)
    val rowSeparator=byteArrayOf('\n'.code.toByte())
    var first=true
    for(item in items.sortedBy{it.path}){
        if(!first)digest.update(rowSeparator)
        first=false
        digest.update(item.path.toByteArray(Charsets.UTF_8));digest.update(fieldSeparator)
        digest.update(item.name.toByteArray(Charsets.UTF_8));digest.update(fieldSeparator)
        digest.update(item.isDirectory.toString().toByteArray(Charsets.UTF_8));digest.update(fieldSeparator)
        digest.update(item.size.toString().toByteArray(Charsets.UTF_8));digest.update(fieldSeparator)
        digest.update(item.modified.toByteArray(Charsets.UTF_8));digest.update(fieldSeparator)
        digest.update(item.hash.orEmpty().toByteArray(Charsets.UTF_8))
    }
    val hex="0123456789abcdef"
    val out=StringBuilder(64)
    for(byte in digest.digest()){
        val value=byte.toInt() and 0xff
        out.append(hex[value ushr 4]);out.append(hex[value and 0x0f])
    }
    return out.toString()
}
