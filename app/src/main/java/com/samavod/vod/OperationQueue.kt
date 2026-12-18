package com.samavod.vod

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.FutureTask
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** One worker prevents concurrent OpenList mutations; work remains cancellable at its checkpoints. */
class OperationQueue(private val db:ScanDatabase,private val onUpdate:(Long)->Unit={}){
    private val activeStatuses=setOf("Waiting","Running","Paused")
    private val executor=Executors.newSingleThreadExecutor()
    private val cancelled=ConcurrentHashMap<Long,AtomicBoolean>()
    private val paused=ConcurrentHashMap<Long,AtomicBoolean>()
    private val running=ConcurrentHashMap<Long,Future<*>>()
    private val activeContexts=ConcurrentHashMap<Long,OperationContext>()
    private val retryable=ConcurrentHashMap<Long,OperationWork>()
    private val safeRetryAfterProgress=ConcurrentHashMap.newKeySet<Long>()
    private val retryInFlight=ConcurrentHashMap.newKeySet<Long>()
    private val retryOriginByTask=ConcurrentHashMap<Long,Long>()
    private val activeKeys=ConcurrentHashMap<String,Long>()
    @Volatile private var recoveryResolver:((FileOperation)->OperationWork?)?=null
    /** Result of one synchronous enqueue attempt: the task id and whether it was linked as a retry. */
    private data class EnqueueResult(val id:Long,val retryLinked:Boolean)
    /** Test seam: runs after a retry is enqueued, before retry() decides its result. */
    @Volatile internal var afterRetryEnqueueForTest:((Long)->Unit)?=null
    /** Test seam emitted after terminal cleanup removes the task's active key and retry linkage. */
    @Volatile internal var afterTaskCleanupForTest:((Long)->Unit)?=null
    init { db.markInterruptedTasks() }

    fun setRecoveryResolver(resolver:(FileOperation)->OperationWork?){recoveryResolver=resolver}

    fun enqueue(type:String,source:String,target:String,total:Int,retrySafeAfterProgress:Boolean=false,resumePayload:String="",accountUrls:Set<String> = emptySet(),accountScopeKnown:Boolean=accountUrls.isNotEmpty(),work:OperationWork):Long =
        enqueueInternal(type,source,target,total,retrySafeAfterProgress,resumePayload,accountUrls,accountScopeKnown,null,work).id

    @Synchronized private fun enqueueInternal(type:String,source:String,target:String,total:Int,retrySafeAfterProgress:Boolean,resumePayload:String,accountUrls:Set<String>,accountScopeKnown:Boolean,retryOriginId:Long?,work:OperationWork):EnqueueResult{
        val key=operationKey(type,source,target,resumePayload,accountUrls)
        activeKeys[key]?.let { activeId ->
            val status=db.taskById(activeId)?.status
            if (activeId != retryOriginId && status in activeStatuses) return EnqueueResult(activeId,false)
            activeKeys.remove(key,activeId)
        }
        // P0-04: only an active task whose key prefix (type/source/target/
        // resumePayload) can still equal the new key needs its account scope
        // loaded from the database. The full-key comparison below is unchanged,
        // so deduplication semantics (including first-match order) are exact;
        // what disappears is one operationAccounts query per unrelated task.
        db.tasks().firstOrNull { task ->
            task.status in activeStatuses &&
                key.startsWith(operationKeyPrefix(task.type,task.source,task.target,task.resumePayload)) &&
                operationKey(task.type,task.source,task.target,task.resumePayload,db.operationAccounts(task.id).toSet())==key
        }?.let { existing ->
            activeKeys.putIfAbsent(key,existing.id)
            return EnqueueResult(existing.id,false)
        }
        val id=db.newTask(type,source,target,total,resumePayload,accountUrls,accountScopeKnown)
        activeKeys[key]=id
        if(retryOriginId!=null)retryOriginByTask[id]=retryOriginId;val stop=AtomicBoolean(false);val hold=AtomicBoolean(false)
        cancelled[id]=stop;paused[id]=hold;retryable[id]=work;if(retrySafeAfterProgress)safeRetryAfterProgress.add(id)
        val future=FutureTask<Unit>(Runnable {
            db.updateTask(id,"Running");onUpdate(id)
            AppLog.info("queue:$type","$source → $target")
            val context=OperationContext(id,total,stop,hold){done->db.updateTask(id,if(hold.get())"Paused" else "Running",done);onUpdate(id)}
            activeContexts[id]=context
            try{
                work.run(context)
                if(stop.get())db.updateTask(id,"Cancelled")else{val retryOrigin=retryOriginByTask[id];if(retryOrigin!=null){db.completeRetriedTask(id,retryOrigin,total);retryable.remove(retryOrigin);safeRetryAfterProgress.remove(retryOrigin)}else db.updateTask(id,"Completed",total);retryable.remove(id);safeRetryAfterProgress.remove(id);AppLog.info("queue:$type","Completed: $target")};onUpdate(id)
            }catch(e:Exception){
                if(stop.get()||e is InterruptedException){db.updateTask(id,"Cancelled",error="Stopped between operation steps");AppLog.info("queue:$type","Cancelled between steps")}
                else{db.updateTask(id,"Failed",error=e.message?:"Operation failed");AppLog.error("queue:$type",e)};onUpdate(id)
            }finally{
                activeContexts.remove(id);running.remove(id);cancelled.remove(id);paused.remove(id)
                activeKeys.remove(key,id)
                retryOriginByTask.remove(id)?.let{retryInFlight.remove(it)}
                afterTaskCleanupForTest?.invoke(id)
            }
        }, Unit)
        running[id]=future
        executor.execute(future)
        return EnqueueResult(id,retryOriginId!=null)
    }
    fun pause(id:Long):Boolean{val flag=paused[id]?:return false;if(db.taskById(id)?.status!="Running")return false;flag.set(true);db.updateTask(id,"Paused");onUpdate(id);return true}
    fun resume(id:Long):Boolean{val flag=paused[id]?:return false;if(db.taskById(id)?.status!="Paused")return false;flag.set(false);db.updateTask(id,"Running");onUpdate(id);return true}
    @Synchronized fun cancel(id:Long):Boolean{val flag=cancelled[id]?:return false;flag.set(true);paused[id]?.set(false);activeContexts[id]?.signalCancellation();val task=db.taskById(id);if(task?.status=="Waiting"){val future=running[id];if(future?.cancel(false)==true){val key=operationKey(task.type,task.source,task.target,task.resumePayload,db.operationAccounts(id).toSet());db.updateTask(id,"Cancelled");activeKeys.remove(key,id);running.remove(id);cancelled.remove(id);paused.remove(id);retryOriginByTask.remove(id)?.let{retryInFlight.remove(it)};onUpdate(id)}};return true}
    private fun workFor(task:FileOperation):OperationWork?=retryable[task.id]?:recoveryResolver?.invoke(task)
    private fun persistedRetryIsSafe(task:FileOperation):Boolean=try{org.json.JSONObject(task.resumePayload).optBoolean("safeRetryAfterProgress")}catch(_:Exception){false}
    fun canRetry(id:Long):Boolean{val task=db.taskById(id)?:return false;if(task.status!="Failed"&&task.status!="Cancelled")return false;if(id !in safeRetryAfterProgress&&!persistedRetryIsSafe(task))return false;return try{workFor(task)!=null}catch(_:Exception){false}}
    fun retry(id:Long):Long?{
        val task=db.taskById(id)?:return null
        if(task.status!="Failed"&&task.status!="Cancelled")return null
        // Same safety gate as canRetry: a direct caller must not re-run an
        // operation never declared safe after progress.
        if(id !in safeRetryAfterProgress&&!persistedRetryIsSafe(task))return null
        if(!retryInFlight.add(id))return null
        return try{
            val work=workFor(task) ?: run { retryInFlight.remove(id); return null }
            // The association comes from the synchronous enqueue result. Reading the worker-owned
            // retryOriginByTask map here would race with a retry that finishes before this check.
            val enqueued=enqueueInternal(task.type,task.source,task.target,task.total,id in safeRetryAfterProgress||persistedRetryIsSafe(task),task.resumePayload,db.operationAccounts(task.id).toSet(),db.operationScopeKnown(task.id),id,work)
            afterRetryEnqueueForTest?.invoke(enqueued.id)
            if (!enqueued.retryLinked) {
                retryInFlight.remove(id)
                return null
            }
            enqueued.id
        }catch(error:Throwable){
            retryInFlight.remove(id)
            throw error
        }
    }
    fun close(){executor.shutdown()}
    // Duplicate-enqueue identity must match the stored side: newTask
    // trims the type and operation_accounts rows are read back through
    // OperationTaskPolicy.canonicalAccount, so a live enqueue spelled
    // " Download " / "https://EXAMPLE.com:443/" is the same operation
    // as the stored "Download" / "https://example.com" -- comparing
    // the incoming spelling literally queued (and ran) it twice.
    // Source/target/resumePayload stay literal: they are recovery
    // identity, and a non-default port stays a different account.
    private fun operationKeyPrefix(type:String,source:String,target:String,resumePayload:String):String =
        listOf(type.trim(),source,target,resumePayload).joinToString("\u0000")+"\u0000"
    private fun operationKey(type:String,source:String,target:String,resumePayload:String,accountUrls:Set<String>):String =
        operationKeyPrefix(type,source,target,resumePayload)+accountUrls.map{OperationTaskPolicy.canonicalAccount(it)}.filter{it.isNotBlank()}.distinct().sorted().joinToString(",")
}

fun interface OperationWork{fun run(context:OperationContext)}
class OperationContext internal constructor(val id:Long,val total:Int,private val cancelled:AtomicBoolean,private val paused:AtomicBoolean,private val onProgress:(Int)->Unit){
    private val cancelAction=AtomicReference<(() -> Unit)?>(null)
    fun onCancel(action:()->Unit){cancelAction.set(action);if(cancelled.get())signalCancellation()}
    internal fun signalCancellation(){try{cancelAction.get()?.invoke()}catch(_:Exception){}}
    val isCancelled get()=cancelled.get()
    private var bytesCompleted=0L
    private var startTime=System.currentTimeMillis()
    private var lastProgressTime=startTime
    private var lastProgressBytes=0L
    fun checkpoint(){while(paused.get()&&!cancelled.get())Thread.sleep(150);if(cancelled.get())throw InterruptedException("Cancelled by user")}
    fun progress(completed:Int){checkpoint();onProgress(completed.coerceIn(0,total))}
    fun bytes(completed:Long){checkpoint();bytesCompleted=completed;val now=System.currentTimeMillis();val elapsed=(now-lastProgressTime).coerceAtLeast(1);val delta=completed-lastProgressBytes;lastProgressTime=now;lastProgressBytes=completed}
    fun speedBps():Long{val elapsed=(System.currentTimeMillis()-startTime).coerceAtLeast(1);return (bytesCompleted*1000/elapsed)}
    fun etaSeconds():Long{val speed=speedBps();if(speed<=0)return -1;return ((total.toLong()-bytesCompleted)/speed).coerceAtLeast(0)}
    fun elapsedSeconds():Long=(System.currentTimeMillis()-startTime)/1000
}
