package com.samavod.vod

import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject

/** Cross-server bytes are streamed through a bounded pipe; same-server copies use OpenList endpoints. */
class CrossAccountTransfer(private val source:OpenListRepository,private val sourceApi:OpenListApi,private val target:OpenListRepository,private val targetApi:OpenListApi){
    data class PathEntry(val item:FileItem,val sourceParent:String,val targetParent:String,val targetName:String=item.name)
    enum class ItemStatus { COMPLETED, SKIPPED, PARTIAL, FAILED, CANCELLED, NOT_ATTEMPTED }
    private enum class CopyOutcome { COPIED, SKIPPED, PARTIAL }
    private class PartialTransferException(message:String,cause:Throwable):IllegalStateException(message,cause)
    private class IncompleteDestinationException(message:String,cause:Throwable,val cancelled:Boolean):IllegalStateException(message,cause)

    fun transfer(items:List<FileItem>,sourceParent:String,targetParent:String,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?=null,onItemStatus:((FileItem,ItemStatus,String?)->Unit)?=null)=
        transferPaths(items.map{PathEntry(it,sourceParent,targetParent)},move,isCancelled,progress,onItemResult,sourceCancellation,targetCancellation,conflictResolver,onItemStatus)

    fun transferPaths(entries:List<PathEntry>,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?=null,onItemStatus:((FileItem,ItemStatus,String?)->Unit)?=null){
        entries.forEachIndexed{index,entry->
            try{
                check(!isCancelled()){ "Transfer cancelled between items" }
                val outcome=copyEntry(entry.item,entry.sourceParent,entry.targetParent,entry.targetName,isCancelled,sourceCancellation,targetCancellation,conflictResolver)
                val status=when(outcome){
                    CopyOutcome.COPIED->{if(move){check(!isCancelled()){ "Transfer cancelled before source deletion; source item was retained" };sourceCancellation?.throwIfCancelled();deleteSourceAfterVerifiedCopy(entry,sourceCancellation)};ItemStatus.COMPLETED}
                    CopyOutcome.SKIPPED->ItemStatus.SKIPPED
                    CopyOutcome.PARTIAL->ItemStatus.PARTIAL
                }
                val detail=when(status){ItemStatus.SKIPPED->"Skipped by conflict policy; source item was retained";ItemStatus.PARTIAL->"Some descendants were skipped; source folder was retained";else->null}
                progress(index+1);onItemStatus?.invoke(entry.item,status,detail);onItemResult?.invoke(entry.item,status==ItemStatus.COMPLETED,detail)
            }catch(error:Throwable){
                val incomplete=error as? IncompleteDestinationException
                val cancelled=incomplete?.cancelled==true||error is InterruptedException||isCancelled()||sourceCancellation?.isCancelled==true||targetCancellation?.isCancelled==true
                val status=when{cancelled->ItemStatus.CANCELLED;error is PartialTransferException||incomplete!=null->ItemStatus.PARTIAL;else->ItemStatus.FAILED}
                val message=error.message?:error.javaClass.simpleName
                onItemStatus?.invoke(entry.item,status,message);onItemResult?.invoke(entry.item,false,message)
                entries.drop(index+1).forEach{remaining->val note="Not attempted: an earlier item failed or the operation was cancelled";onItemStatus?.invoke(remaining.item,ItemStatus.NOT_ATTEMPTED,note);onItemResult?.invoke(remaining.item,false,note)}
                throw error
            }
        }
    }

    private fun copyEntry(item:FileItem,sourceParent:String,targetParent:String,requestedTargetName:String,isCancelled:()->Boolean,sourceCancellation:RequestCancellation?,targetCancellation:RequestCancellation?,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?):CopyOutcome{
        check(!isCancelled()){ "Transfer cancelled" }
        val expectedParent=item.path.substringBeforeLast('/').trimEnd('/').ifBlank{"/"}
        val normalizedSourceParent=sourceParent.trimEnd('/').ifBlank{"/"}
        require(expectedParent==normalizedSourceParent) { "Source parent does not match selected item path: ${item.path}" }
        require(RemoteRenamePolicy.isSafeSegment(requestedTargetName)) { "Destination name is not a safe path segment" }
        val unsafePath=RemoteTransferPathPolicy.validate(
            "source-account",sourceParent,
            listOf(RemoteEntry(item.name,item.path,item.isDirectory,item.size,item.modified)),
            "target-account",targetParent
        )
        require(unsafePath==null) { unsafePath.orEmpty() }
        ensureTargetDirectory(targetParent,isCancelled,targetCancellation)
        var targetName=requestedTargetName
        val existing=findTargetItem(targetParent,targetName,isCancelled,targetCancellation)
        var backupName:String?=null
        if(existing!=null){
            val decision=conflictResolver?.invoke(item,existing)?:throw IllegalStateException("Destination already contains $targetName; nothing was overwritten")
            when(val resolution=TransferConflictPolicy.resolve(existing.name,decision,setOf(existing.name))){
                TransferConflictResolution.Skip->return CopyOutcome.SKIPPED
                TransferConflictResolution.Cancel->throw InterruptedException("Transfer cancelled at destination conflict")
                is TransferConflictResolution.Reject->throw IllegalArgumentException(resolution.reason)
                is TransferConflictResolution.Proceed->{
                    targetName=resolution.targetName
                    if(!resolution.replaceExisting){
                        if(findTargetItem(targetParent,targetName,isCancelled,targetCancellation)!=null)throw IllegalStateException("Destination already contains $targetName; choose another name")
                    }else{
                        val backup=".samavod-backup-${UUID.randomUUID()}"
                        if(findTargetItem(targetParent,backup,isCancelled,targetCancellation)!=null)throw IllegalStateException("Could not reserve a safe replacement backup name")
                        when(val renamed=target.rename(existing.path,backup,targetCancellation)){
                            is ApiResult.Success->backupName=backup
                            is ApiResult.Failure->throw IllegalStateException("Could not preserve the existing destination before replacement: ${renamed.message}")
                            else->throw IllegalStateException("Could not preserve the existing destination before replacement")
                        }
                    }
                }
            }
        }
        val targetPath=targetParent.trimEnd('/')+"/"+targetName
        try{
            val outcome=copyEntryContents(item,targetPath,isCancelled,sourceCancellation,targetCancellation,conflictResolver)
            if(outcome==CopyOutcome.PARTIAL&&backupName!=null){
                restoreBackup(targetParent,targetName,backupName!!)
                backupName=null
                return CopyOutcome.PARTIAL
            }
            backupName?.let{backup->when(val removed=target.deleteIfPresent(targetParent,backup)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("New item copied, but previous destination remains preserved as $backup: ${removed.message}");else->throw IllegalStateException("New item copied, but previous destination remains preserved as $backup")}}
            return outcome
        }catch(error:Throwable){
            val backup=backupName
            if(backup!=null){
                try{restoreBackup(targetParent,targetName,backup)}
                catch(rollback:Throwable){throw IllegalStateException("${error.message}; rollback failed and the previous destination may remain at $backup: ${rollback.message}",error).also{it.addSuppressed(rollback)}}
            }else{
                val partial=runCatching{findTargetItem(targetParent,targetName,{false},null)}.getOrNull()
                if(partial!=null){
                    val cancelled=error is InterruptedException||isCancelled()||sourceCancellation?.isCancelled==true||targetCancellation?.isCancelled==true
                    throw IncompleteDestinationException("An incomplete or unverified destination may remain at $targetPath; the source item was retained",error,cancelled)
                }
            }
            throw error
        }
    }

    private fun restoreBackup(parent:String,targetName:String,backupName:String){
        val partial=findTargetItem(parent,targetName,{false},null)
        if(partial!=null)when(val removed=target.delete(parent,listOf(targetName))){
            is ApiResult.Success->Unit
            is ApiResult.Failure->throw IllegalStateException("Could not remove incomplete replacement: ${removed.message}")
            else->throw IllegalStateException("Could not remove incomplete replacement")
        }
        when(val restored=target.rename(parent.trimEnd('/')+"/"+backupName,targetName)){
            is ApiResult.Success->Unit
            is ApiResult.Failure->throw IllegalStateException("Could not restore previous destination: ${restored.message}")
            else->throw IllegalStateException("Could not restore previous destination")
        }
    }

    private fun copyEntryContents(item:FileItem,targetPath:String,isCancelled:()->Boolean,sourceCancellation:RequestCancellation?,targetCancellation:RequestCancellation?,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?):CopyOutcome{
        if(item.isDirectory){
            when(val created=target.createFolder(targetPath,targetCancellation)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("Cannot create $targetPath: ${created.message}");else->throw IllegalStateException("Cannot create $targetPath")}
            var page=1;var total:Int;var partial=false
            do{
                check(!isCancelled()){ "Transfer cancelled" }
                val listing=source.list(item.path,page,100,true,sourceCancellation)
                val children=when(listing){is ApiResult.Success->{total=listing.value.total;listing.value.items};is ApiResult.Failure->throw IllegalStateException(listing.message);else->throw IllegalStateException("Could not list ${item.path}")}
                children.forEach{child->
                    try{
                        val outcome=copyEntry(child,item.path,targetPath,child.name,isCancelled,sourceCancellation,targetCancellation,conflictResolver)
                        if(outcome!=CopyOutcome.COPIED)partial=true
                    }catch(error:Throwable){
                        if(error is InterruptedException)throw error
                        if(partial)throw PartialTransferException("Some descendants were already processed; the source folder was retained",error)
                        throw error
                    }
                }
                page++
                if(page>1000&&(page-1)*100<total)throw IllegalStateException("Source directory is too large to copy safely: ${item.path}")
            }while((page-1)*100<total)
            return if(partial)CopyOutcome.PARTIAL else CopyOutcome.COPIED
        }
        val pipeIn=PipedInputStream(64*1024);val pipeOut=PipedOutputStream(pipeIn);val failure=AtomicReference<Throwable?>()
        val checked=object:OutputStream(){override fun write(value:Int){if(isCancelled())throw InterruptedException("Transfer cancelled");pipeOut.write(value)};override fun write(bytes:ByteArray,offset:Int,length:Int){if(isCancelled())throw InterruptedException("Transfer cancelled");pipeOut.write(bytes,offset,length)};override fun flush()=pipeOut.flush();override fun close()=pipeOut.close()}
        val producer=Thread{try{sourceApi.download(item.path,checked,sourceCancellation)}catch(error:Throwable){failure.set(error);try{pipeOut.close()}catch(_:Exception){}}finally{try{pipeOut.close()}catch(_:Exception){}}}
        producer.start()
        try{
            targetApi.upload(targetPath,pipeIn,item.size,"application/octet-stream",targetCancellation);producer.join()
            failure.get()?.let{throw IllegalStateException("Download failed for ${item.name}",it)}
            check(!isCancelled()){ "Transfer cancelled" }
            val verify=target.details(targetPath,targetCancellation)
            if(verify !is ApiResult.Success||verify.value.item.size!=item.size)throw IllegalStateException("Transfer verification failed for ${item.name}: size mismatch")
            when(hashesMatchWhenComparable(item.hash,verify.value.item.hash)){
                false->throw IllegalStateException("Transfer verification failed for ${item.name}: common hash mismatch")
                true,null->Unit
            }
        }finally{try{pipeIn.close()}catch(_:Exception){};producer.interrupt()}
        return CopyOutcome.COPIED
    }

    /**
     * Returns true/false only when both sides expose at least one comparable
     * hash algorithm. A null result means size is the only available check.
     */
    private fun hashesMatchWhenComparable(sourceHash:String?,destinationHash:String?):Boolean?{
        val source=normalizedHashMap(sourceHash)
        val destination=normalizedHashMap(destinationHash)
        if(source.isEmpty()||destination.isEmpty())return null
        val common=source.keys.intersect(destination.keys)
        if(common.isEmpty())return null
        return common.all{algorithm->source[algorithm]==destination[algorithm]}
    }

    // One hash identity across servers: the same digest arrives as
    // {"sha256":"ABC..."} from one driver, {"algorithm":"SHA-256",
    // "digest":"abc..."} or {"sha-256":"sha256:abc..."} from
    // another, and as a bare/prefixed hex string from an older
    // index row. Literal keys found no common algorithm between
    // those spellings, so verification silently fell back to size
    // only -- and a move then deleted the source after a copy that
    // was never hash-checked. Algorithm names fold (-/_/case),
    // digest prefixes strip, and a bare hex digest takes its
    // standard algorithm by length; anything else stays "raw" and
    // only ever compares against the same raw spelling.
    private fun normalizedHashMap(value:String?):Map<String,String>{
        val raw=value?.trim()?.takeIf{it.isNotEmpty()&&it!="null"&&it!="{}"}?:return emptyMap()
        return runCatching{
            val json=JSONObject(raw)
            val declaredAlgorithm=foldHashAlgorithm(json.optString("algorithm"))
            val declaredDigest=json.optString("digest").ifBlank{json.optString("value")}
            if(declaredAlgorithm.isNotEmpty()&&declaredDigest.isNotBlank()){
                return@runCatching mapOf(declaredAlgorithm to foldHashDigest(declaredAlgorithm,declaredDigest))
            }
            val out=linkedMapOf<String,String>()
            json.keys().asSequence().forEach{key->
                // A lone "algorithm" label is not a digest entry.
                if(foldHashAlgorithm(key)=="algorithm")return@forEach
                val nested=json.optJSONObject(key)
                val rawValue=nested?.let{it.optString("digest").ifBlank{it.optString("value")}}
                    ?:json.optString(key)
                if(rawValue.isBlank())return@forEach
                var algorithm=foldHashAlgorithm(key)
                val digest=foldHashDigest(algorithm,rawValue)
                if(algorithm.isEmpty()||algorithm=="hash"||algorithm=="digest"){
                    algorithm=inferHashAlgorithm(digest)?:return@forEach
                }
                if(algorithm !in out)out[algorithm]=digest
            }
            out
        }.getOrElse{
            val prefixed=Regex("(?i)^(md5|sha-?1|sha-?256|sha-?512)\\s*[:=]\\s*(.+)$").find(raw)
            if(prefixed!=null){
                val algorithm=foldHashAlgorithm(prefixed.groupValues[1])
                mapOf(algorithm to foldHashDigest(algorithm,prefixed.groupValues[2]))
            }else{
                val digest=raw.lowercase(java.util.Locale.ROOT)
                inferHashAlgorithm(digest)?.let{mapOf(it to digest)}
                    ?:mapOf("raw" to digest)
            }
        }
    }

    private fun foldHashAlgorithm(value:String):String=
        value.trim().lowercase(java.util.Locale.ROOT).replace("-","").replace("_","").replace(" ","")

    private fun foldHashDigest(algorithm:String,value:String):String{
        var digest=value.trim().lowercase(java.util.Locale.ROOT)
        val separator=digest.indexOfFirst{it==':'||it=='='}
        if(separator>0){
            val prefix=foldHashAlgorithm(digest.substring(0,separator))
            if(prefix==algorithm||prefix in setOf("md5","sha1","sha256","sha512")){
                digest=digest.substring(separator+1).trim()
            }
        }
        return digest
    }

    private fun inferHashAlgorithm(digest:String):String?{
        if(digest.isEmpty()||digest.any{it !in '0'..'9'&&it !in 'a'..'f'})return null
        return when(digest.length){
            32->"md5";40->"sha1";64->"sha256";128->"sha512";else->null
        }
    }

    private fun deleteSourceAfterVerifiedCopy(entry:PathEntry,cancellation:RequestCancellation?){
        when(val deleted=source.delete(entry.sourceParent,listOf(entry.item.name),cancellation)){
            is ApiResult.Success->return
            else->{
                val stillExists=sourceItemExists(entry.sourceParent,entry.item.name)
                if(stillExists==false)return
                if(stillExists==true){val reason=(deleted as? ApiResult.Failure)?.message?:"Source deletion was cancelled";throw IllegalStateException("Destination was verified, but source was retained because deletion failed: $reason")}
                throw IllegalStateException("Destination was verified, but source deletion could not be verified; inspect both locations before retrying")
            }
        }
    }

    private fun sourceItemExists(parent:String,name:String):Boolean?{
        var page=1;var total:Int
        do{
            when(val listing=source.list(parent,page,200,true,null)){
                is ApiResult.Success->{if(listing.value.items.any{it.name.equals(name,true)})return true;total=listing.value.total}
                else->return null
            }
            page++;if(page>1000&&(page-1)*200<total)return null
        }while((page-1)*200<total)
        return false
    }

    private fun findTargetItem(parent:String,name:String,isCancelled:()->Boolean,cancellation:RequestCancellation?):FileItem?{
        var page=1;var total:Int
        do{
            check(!isCancelled()){ "Transfer cancelled" }
            val listing=target.list(parent,page,100,true,cancellation)
            val value=when(listing){is ApiResult.Success->listing.value;is ApiResult.Failure->throw IllegalStateException("Cannot inspect destination: ${listing.message}");else->throw IllegalStateException("Destination check did not finish")}
            value.items.firstOrNull{it.name.equals(name,true)}?.let{return it};total=value.total;page++
            if(page>1000&&(page-1)*100<total)throw IllegalStateException("Destination is too large to inspect safely")
        }while((page-1)*100<total)
        return null
    }

    private fun ensureTargetDirectory(path:String,isCancelled:()->Boolean,cancellation:RequestCancellation?){
        check(!isCancelled()){ "Transfer cancelled" };cancellation?.throwIfCancelled()
        val normalized=path.trimEnd('/').ifBlank{"/"};if(normalized=="/")return
        when(val existing=target.list(normalized,1,1,true,cancellation)){
            is ApiResult.Success->return
            is ApiResult.Cancelled->throw InterruptedException()
            is ApiResult.Loading->throw IllegalStateException("Destination folder check did not finish")
            is ApiResult.Failure->{val parent=normalized.substringBeforeLast('/').ifBlank{"/"};ensureTargetDirectory(parent,isCancelled,cancellation);when(val made=target.createFolder(normalized,cancellation)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("Cannot create destination folder $normalized: ${made.message}");else->throw IllegalStateException("Cannot create destination folder $normalized")}}
        }
    }
}
