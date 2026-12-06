package com.samavod.vod

import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.concurrent.atomic.AtomicReference

/** Cross-server bytes are streamed through a bounded pipe; same-server copies use OpenList endpoints. */
class CrossAccountTransfer(private val source:OpenListRepository,private val sourceApi:OpenListApi,private val target:OpenListRepository,private val targetApi:OpenListApi){
    data class PathEntry(val item:FileItem,val sourceParent:String,val targetParent:String)
    fun transfer(items:List<FileItem>,sourceParent:String,targetParent:String,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null)=transferPaths(items.map{PathEntry(it,sourceParent,targetParent)},move,isCancelled,progress,onItemResult,sourceCancellation,targetCancellation)
    fun transferPaths(entries:List<PathEntry>,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null){
        entries.forEachIndexed{index,entry->
            try{
                check(!isCancelled()){ "Transfer cancelled between items" }
                copyEntry(entry.item,entry.sourceParent,entry.targetParent,isCancelled,sourceCancellation,targetCancellation)
                if(move){check(!isCancelled()){ "Transfer cancelled before source deletion; source item was retained" };sourceCancellation?.throwIfCancelled();val deleted=source.delete(entry.sourceParent,listOf(entry.item.name),sourceCancellation);if(deleted !is ApiResult.Success)throw IllegalStateException("Copied ${entry.item.name} but source deletion failed: ${(deleted as? ApiResult.Failure)?.message.orEmpty()}")}
                progress(index+1)
                onItemResult?.invoke(entry.item,true,null)
            }catch(error:Throwable){
                onItemResult?.invoke(entry.item,false,error.message?:error.javaClass.simpleName)
                entries.drop(index+1).forEach{remaining->onItemResult?.invoke(remaining.item,false,"Not attempted: an earlier item failed or the operation was cancelled")}
                throw error
            }
        }
    }
    private fun copyEntry(item:FileItem,sourceParent:String,targetParent:String,isCancelled:()->Boolean,sourceCancellation:RequestCancellation?,targetCancellation:RequestCancellation?){
        check(!isCancelled()){ "Transfer cancelled" };ensureTargetDirectory(targetParent,isCancelled,targetCancellation)
        val targetPath=targetParent.trimEnd('/')+"/"+item.name
        val existing=findTargetItem(targetParent,item.name,isCancelled,targetCancellation)
        if(existing!=null&&existing.isDirectory!=item.isDirectory)throw IllegalStateException("Destination has a conflicting item named ${item.name}; nothing was overwritten")
        if(item.isDirectory){if(existing==null){val created=target.createFolder(targetPath,targetCancellation);if(created !is ApiResult.Success)throw IllegalStateException("Cannot create $targetPath: ${(created as? ApiResult.Failure)?.message.orEmpty()}")};var childPage=1;var childTotal:Int;do{check(!isCancelled()){ "Transfer cancelled" };val listing=source.list(item.path,childPage,100,true,sourceCancellation);val entries=when(listing){is ApiResult.Success->{childTotal=listing.value.total;listing.value.items};is ApiResult.Failure->throw IllegalStateException(listing.message);else->throw IllegalStateException("Could not list ${item.path}")};entries.forEach{copyEntry(it,item.path,targetPath,isCancelled,sourceCancellation,targetCancellation)};childPage++}while((childPage-1)*100<childTotal)
        }else{
            if(existing!=null)throw IllegalStateException("Destination already contains ${item.name}; nothing was overwritten")
            val pipeIn=PipedInputStream(64*1024);val pipeOut=PipedOutputStream(pipeIn);val failure=AtomicReference<Throwable?>();val checked=object:OutputStream(){override fun write(value:Int){if(isCancelled())throw InterruptedException("Transfer cancelled");pipeOut.write(value)};override fun write(bytes:ByteArray,offset:Int,length:Int){if(isCancelled())throw InterruptedException("Transfer cancelled");pipeOut.write(bytes,offset,length)};override fun flush()=pipeOut.flush();override fun close()=pipeOut.close()};val producer=Thread{try{sourceApi.download(item.path,checked,sourceCancellation)}catch(t:Throwable){failure.set(t);try{pipeOut.close()}catch(_:Exception){}}finally{try{pipeOut.close()}catch(_:Exception){}}};producer.start();try{targetApi.upload(targetPath,pipeIn,item.size,"application/octet-stream",targetCancellation);producer.join();failure.get()?.let{throw IllegalStateException("Download failed for ${item.name}",it)};check(!isCancelled()){ "Transfer cancelled" };val verify=target.details(targetPath,targetCancellation);if(verify !is ApiResult.Success||verify.value.item.size!=item.size)throw IllegalStateException("Transfer verification failed for ${item.name}")}finally{try{pipeIn.close()}catch(_:Exception){};producer.interrupt()}
        }
    }
    private fun findTargetItem(parent:String,name:String,isCancelled:()->Boolean,cancellation:RequestCancellation?):FileItem?{var page=1;var total:Int;do{check(!isCancelled()){ "Transfer cancelled" };val listing=target.list(parent,page,100,true,cancellation);val value=when(listing){is ApiResult.Success->listing.value;is ApiResult.Failure->throw IllegalStateException("Cannot inspect destination: ${listing.message}");else->throw IllegalStateException("Destination check did not finish")};value.items.firstOrNull{it.name.equals(name,true)}?.let{return it};total=value.total;page++}while((page-1)*100<total);return null}
    private fun ensureTargetDirectory(path:String,isCancelled:()->Boolean,cancellation:RequestCancellation?){check(!isCancelled()){ "Transfer cancelled" };cancellation?.throwIfCancelled();val normalized=path.trimEnd('/').ifBlank{"/"};if(normalized=="/")return;when(val existing=target.list(normalized,1,1,true,cancellation)){is ApiResult.Success->return;is ApiResult.Cancelled->throw InterruptedException();is ApiResult.Loading->throw IllegalStateException("Destination folder check did not finish");is ApiResult.Failure->{val parent=normalized.substringBeforeLast('/').ifBlank{"/"};ensureTargetDirectory(parent,isCancelled,cancellation);when(val made=target.createFolder(normalized,cancellation)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("Cannot create destination folder $normalized: ${made.message}");else->throw IllegalStateException("Cannot create destination folder $normalized")}}}}
}
