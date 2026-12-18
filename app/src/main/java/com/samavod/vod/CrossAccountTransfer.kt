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
    private data class CopyResult(val outcome:CopyOutcome,val targetPath:String)
    private class PartialTransferException(message:String,cause:Throwable):IllegalStateException(message,cause)
    private class IncompleteDestinationException(message:String,cause:Throwable,val cancelled:Boolean):IllegalStateException(message,cause)

    fun transfer(items:List<FileItem>,sourceParent:String,targetParent:String,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?=null,onItemStatus:((FileItem,ItemStatus,String?)->Unit)?=null)=
        transferPaths(items.map{PathEntry(it,sourceParent,targetParent)},move,isCancelled,progress,onItemResult,sourceCancellation,targetCancellation,conflictResolver,onItemStatus)

    fun transferPaths(entries:List<PathEntry>,move:Boolean,isCancelled:()->Boolean,progress:(Int)->Unit,onItemResult:((FileItem,Boolean,String?)->Unit)?=null,sourceCancellation:RequestCancellation?=null,targetCancellation:RequestCancellation?=null,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?=null,onItemStatus:((FileItem,ItemStatus,String?)->Unit)?=null){
        // Validate the whole batch before any server mutation: an invalid
        // later entry must not leave earlier entries already copied/moved.
        TransferEntryPreflightPolicy.firstInvalid(entries)?.let{invalid->
            entries.forEachIndexed{index,entry->
                if(index==invalid.index){TransferCallbackGuard.run{onItemStatus?.invoke(entry.item,ItemStatus.FAILED,invalid.reason)};TransferCallbackGuard.run{onItemResult?.invoke(entry.item,false,invalid.reason)}}
                else{val note="Not attempted: batch preflight failed before any item was transferred";TransferCallbackGuard.run{onItemStatus?.invoke(entry.item,ItemStatus.NOT_ATTEMPTED,note)};TransferCallbackGuard.run{onItemResult?.invoke(entry.item,false,note)}}
            }
            throw IllegalArgumentException(invalid.reason)
        }
        // Drop entries already covered by an earlier selection (folder plus
        // its child, or the same destination twice) before touching either
        // server; processing them again would conflict on copy and, on
        // move, fail after the first pass removed their source.
        val overlapPlan=TransferOverlapPolicy.plan(entries.map{TransferOverlapInput(it.item.path,it.item.isDirectory,it.targetParent,it.targetName)},move)
        overlapPlan.dropped.forEach{drop->
            val covered=entries[drop.coveredByIndex].item
            val detail="Skipped: already covered by selected ${covered.name}; it was not processed twice"
            TransferCallbackGuard.run{onItemStatus?.invoke(entries[drop.index].item,ItemStatus.SKIPPED,detail)}
            TransferCallbackGuard.run{onItemResult?.invoke(entries[drop.index].item,false,detail)}
        }
        val keptEntries=overlapPlan.keptIndices.map{entries[it]}
        keptEntries.forEachIndexed{index,entry->
            try{
                check(!isCancelled()){ "Transfer cancelled between items" }
                val copied=copyEntry(entry.item,entry.sourceParent,entry.targetParent,entry.targetName,isCancelled,sourceCancellation,targetCancellation,conflictResolver,depth=0)
                val status=when(copied.outcome){
                    CopyOutcome.COPIED->{if(move){check(!isCancelled()){ "Transfer cancelled before source deletion; source item was retained" };sourceCancellation?.throwIfCancelled();recheckDestinationBeforeSourceDeletion(entry.item,copied.targetPath,isCancelled,targetCancellation);check(!isCancelled()){ "Transfer cancelled before source deletion; source item was retained" };sourceCancellation?.throwIfCancelled();deleteSourceAfterVerifiedCopy(entry,sourceCancellation)};ItemStatus.COMPLETED}
                    CopyOutcome.SKIPPED->ItemStatus.SKIPPED
                    CopyOutcome.PARTIAL->ItemStatus.PARTIAL
                }
                val detail=when(status){ItemStatus.SKIPPED->"Skipped by conflict policy; source item was retained";ItemStatus.PARTIAL->"Some descendants were skipped or the source changed during copying; source was retained";else->null}
                TransferCallbackGuard.run{progress(index+1)};TransferCallbackGuard.run{onItemStatus?.invoke(entry.item,status,detail)};TransferCallbackGuard.run{onItemResult?.invoke(entry.item,status==ItemStatus.COMPLETED,detail)}
            }catch(error:Throwable){
                val incomplete=error as? IncompleteDestinationException
                val cancelled=incomplete?.cancelled==true||error is InterruptedException||isCancelled()||sourceCancellation?.isCancelled==true||targetCancellation?.isCancelled==true
                val status=when{cancelled->ItemStatus.CANCELLED;error is PartialTransferException||incomplete!=null->ItemStatus.PARTIAL;else->ItemStatus.FAILED}
                val message=error.message?:error.javaClass.simpleName
                TransferCallbackGuard.run{onItemStatus?.invoke(entry.item,status,message)};TransferCallbackGuard.run{onItemResult?.invoke(entry.item,false,message)}
                keptEntries.drop(index+1).forEach{remaining->val note="Not attempted: an earlier item failed or the operation was cancelled";TransferCallbackGuard.run{onItemStatus?.invoke(remaining.item,ItemStatus.NOT_ATTEMPTED,note)};TransferCallbackGuard.run{onItemResult?.invoke(remaining.item,false,note)}}
                throw error
            }
        }
    }

    private fun copyEntry(item:FileItem,sourceParent:String,targetParent:String,requestedTargetName:String,isCancelled:()->Boolean,sourceCancellation:RequestCancellation?,targetCancellation:RequestCancellation?,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?,depth:Int):CopyResult{
        check(!isCancelled()){ "Transfer cancelled" }
        // Name, path and parent must identify the same item: the download
        // reads item.path while a move deletes item.name from sourceParent,
        // so a mismatched listing could delete a never-copied sibling.
        val identityError=TransferSourceIdentityPolicy.validate(item.name,item.path,sourceParent)
        require(identityError==null) { identityError.orEmpty() }
        val invalidReason=TransferEntryPreflightPolicy.invalidReason(PathEntry(item,sourceParent,targetParent,requestedTargetName))
        require(invalidReason==null) { invalidReason.orEmpty() }
        TransferDepthPolicy.requireEntryDepth(depth,item.name)
        ensureTargetDirectory(targetParent,isCancelled,targetCancellation)
        var targetName=requestedTargetName
        val existing=findTargetItem(targetParent,targetName,isCancelled,targetCancellation)
        var backupName:String?=null
        var backupOriginalName:String?=null
        if(existing!=null){
            val decision=conflictResolver?.invoke(item,existing)?:throw IllegalStateException("Destination already contains $targetName; nothing was overwritten")
            // Item 113 kind guard at the engine boundary: a confirmed REPLACE
            // is honoured only file-over-file, whoever supplied the decision.
            // Folder-involved replace is rejected before anything is parked
            // or overwritten; skip/rename/cancel pass through unchanged.
            TransferConflictKindPolicy.guard(TransferConflictKindPolicy.classify(item.isDirectory,existing.isDirectory),decision)?.let{rejected->throw IllegalArgumentException((rejected as TransferConflictResolution.Reject).reason)}
            when(val resolution=TransferConflictPolicy.resolve(existing.name,decision,setOf(existing.name))){
                TransferConflictResolution.Skip->return CopyResult(CopyOutcome.SKIPPED,targetParent.trimEnd('/')+"/"+targetName)
                TransferConflictResolution.Cancel->throw InterruptedException("Transfer cancelled at destination conflict")
                is TransferConflictResolution.Reject->throw IllegalArgumentException(resolution.reason)
                is TransferConflictResolution.Proceed->{
                    targetName=resolution.targetName
                    if(!resolution.replaceExisting){
                        if(findTargetItem(targetParent,targetName,isCancelled,targetCancellation)!=null)throw IllegalStateException("Destination already contains $targetName; choose another name")
                    }else{
                        val backup=".samavod-backup-${UUID.randomUUID()}"
                        if(findTargetItem(targetParent,backup,isCancelled,targetCancellation)!=null)throw IllegalStateException("Could not reserve a safe replacement backup name")
                        // The confirmed REPLACE covered the item the resolver saw.
                        // If another client swapped it since, parking and later
                        // deleting the replacement would destroy unconfirmed data.
                        val freshExisting=findTargetItem(targetParent,existing.name,isCancelled,targetCancellation)
                        if(!TransferReplaceIdentityPolicy.isSameConfirmedItem(existing,freshExisting))throw IllegalStateException("Destination $targetName changed after the replace was confirmed; nothing was overwritten")
                        when(val renamed=target.rename(existing.path,backup,targetCancellation)){
                            is ApiResult.Success->{backupName=backup;backupOriginalName=existing.name}
                            is ApiResult.Failure->throw IllegalStateException("Could not preserve the existing destination before replacement: ${renamed.message}")
                            else->throw IllegalStateException("Could not preserve the existing destination before replacement")
                        }
                    }
                }
            }
        }
        val targetPath=targetParent.trimEnd('/')+"/"+targetName
        try{
            val outcome=copyEntryContents(item,targetPath,isCancelled,sourceCancellation,targetCancellation,conflictResolver,depth)
            if(outcome==CopyOutcome.PARTIAL&&backupName!=null){
                restoreBackup(targetParent,targetName,backupName!!,backupOriginalName)
                backupName=null
                return CopyResult(CopyOutcome.PARTIAL,targetPath)
            }
            // Contents are copied and verified at this point: a backup-cleanup
            // failure must not roll back (delete) the verified new item.
            // Clear backupName first so the catch below reports the preserved
            // backup instead of restoring it over the new item.
            val cleanupBackup=backupName;backupName=null
            cleanupBackup?.let{backup->when(val removed=target.deleteIfPresent(targetParent,backup)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("New item copied and kept, but previous destination remains preserved as $backup: ${removed.message}");else->throw IllegalStateException("New item copied and kept, but previous destination remains preserved as $backup")}}
            return CopyResult(outcome,targetPath)
        }catch(error:Throwable){
            // A depth-cap stop created nothing for this entry; keep its
            // explicit message instead of masking it as an incomplete
            // destination at an ancestor folder.
            if(error is IllegalArgumentException&&error.message.orEmpty().contains("nested deeper"))throw error
            val backup=backupName
            if(backup!=null){
                try{restoreBackup(targetParent,targetName,backup,backupOriginalName)}
                catch(rollback:Throwable){throw IllegalStateException("${error.message}; rollback failed and the previous destination may remain at $backup: ${rollback.message}",error).also{it.addSuppressed(rollback)}}
            }else{
                val partial=runCatching{findTargetItem(targetParent,targetName,{false},null,strictAmbiguity=false)}.getOrNull()
                if(partial!=null){
                    val cancelled=error is InterruptedException||isCancelled()||sourceCancellation?.isCancelled==true||targetCancellation?.isCancelled==true
                    throw IncompleteDestinationException("An incomplete or unverified destination may remain at $targetPath; the source item was retained",error,cancelled)
                }
            }
            throw error
        }
    }

    private fun restoreBackup(parent:String,targetName:String,backupName:String,originalName:String?){
        val partial=findTargetItem(parent,targetName,{false},null,strictAmbiguity=false)
        if(partial!=null)when(val removed=target.delete(parent,listOf(targetName))){
            is ApiResult.Success->Unit
            is ApiResult.Failure->throw IllegalStateException("Could not remove incomplete replacement: ${removed.message}")
            else->throw IllegalStateException("Could not remove incomplete replacement")
        }
        val restoreName=TransferRestoreNamePolicy.restoreName(originalName.orEmpty(),targetName)
        when(val restored=target.rename(parent.trimEnd('/')+"/"+backupName,restoreName)){
            is ApiResult.Success->Unit
            is ApiResult.Failure->throw IllegalStateException("Could not restore previous destination: ${restored.message}")
            else->throw IllegalStateException("Could not restore previous destination")
        }
    }

    private fun copyEntryContents(item:FileItem,targetPath:String,isCancelled:()->Boolean,sourceCancellation:RequestCancellation?,targetCancellation:RequestCancellation?,conflictResolver:((FileItem,FileItem)->TransferConflictDecision)?,depth:Int):CopyOutcome{
        if(item.isDirectory){
            when(val created=target.createFolder(targetPath,targetCancellation)){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException("Cannot create $targetPath: ${created.message}");else->throw IllegalStateException("Cannot create $targetPath")}
            // A create that reported success without leaving a listable
            // directory must not complete (or, on move, delete the source).
            if(!TransferDestinationIdentityPolicy.folderVerified(target.list(targetPath,1,1,true,targetCancellation) is ApiResult.Success))throw IllegalStateException("Transfer verification failed for ${item.name}: destination folder is not listable")
            val (children,beforeStale)=listSourceChildren(item.path,isCancelled,sourceCancellation)
            var partial=false
            val siblings=TransferSiblingNamePolicy()
            children.forEach{child->
                siblings.register(child.name)?.let{earlier->
                    throw PartialTransferException(
                        "Source folder contains both $earlier and ${child.name}, which differ only by case; rename one before transferring so neither overwrites the other, and the source folder was retained",
                        IllegalStateException("Case-variant sibling names in ${item.path}"))
                }
                try{
                    val outcome=copyEntry(child,item.path,targetPath,child.name,isCancelled,sourceCancellation,targetCancellation,conflictResolver,depth+1).outcome
                    if(outcome!=CopyOutcome.COPIED)partial=true
                }catch(error:Throwable){
                    if(error is InterruptedException)throw error
                    if(partial)throw PartialTransferException("Some descendants were already processed; the source folder was retained",error)
                    throw error
                }
            }
            if(partial)return CopyOutcome.PARTIAL
            // The source may have changed while copying; only a fresh,
            // identical re-listing proves the destination mirrors it, which
            // is what allows a move to delete the source folder.
            val (after,afterStale)=listSourceChildren(item.path,isCancelled,sourceCancellation)
            val unchanged=TransferSourceSnapshotPolicy.isProvablyUnchanged(
                children.map(TransferSourceSnapshotPolicy::childOf),beforeStale,
                after.map(TransferSourceSnapshotPolicy::childOf),afterStale)
            return if(unchanged)CopyOutcome.COPIED else CopyOutcome.PARTIAL
        }
        val pipeIn=PipedInputStream(64*1024);val pipeOut=PipedOutputStream(pipeIn);val failure=AtomicReference<Throwable?>()
        val countedBytes=java.util.concurrent.atomic.AtomicLong(0)
        val checked=object:OutputStream(){
            private fun account(length:Int){if(isCancelled())throw InterruptedException("Transfer cancelled");val total=countedBytes.addAndGet(length.toLong());if(TransferByteCountPolicy.exceeds(total,item.size))throw IllegalStateException("Download for ${item.name} produced more bytes than its listed size")}
            override fun write(value:Int){account(1);pipeOut.write(value)}
            override fun write(bytes:ByteArray,offset:Int,length:Int){account(length);pipeOut.write(bytes,offset,length)}
            override fun flush()=pipeOut.flush();override fun close()=pipeOut.close()}
        val producer=Thread{try{sourceApi.download(item.path,checked,sourceCancellation)}catch(error:Throwable){failure.set(error);try{pipeOut.close()}catch(_:Exception){}}finally{try{pipeOut.close()}catch(_:Exception){}}}
        producer.isDaemon=true;producer.start()
        try{
            targetApi.upload(targetPath,pipeIn,item.size,"application/octet-stream",targetCancellation);awaitProducer(producer,pipeIn,isCancelled,targetCancellation)
            failure.get()?.let{throw IllegalStateException("Download failed for ${item.name}",it)}
            if(!TransferByteCountPolicy.mayProceed(countedBytes.get(),item.size))throw IllegalStateException("Transfer verification failed for ${item.name}: downloaded ${countedBytes.get()} of ${item.size} bytes")
            check(!isCancelled()){ "Transfer cancelled" }
            val verify=target.details(targetPath,targetCancellation)
            if(verify !is ApiResult.Success)throw IllegalStateException("Transfer verification failed for ${item.name}: destination could not be observed")
            // Size alone cannot distinguish an empty file from a directory
            // or a malformed/blank-named response; identity must match too.
            when(TransferDestinationIdentityPolicy.decide(targetPath.substringAfterLast('/'),item.size,verify.value.item.name,verify.value.item.isDirectory,verify.value.item.size)){
                TransferDestinationIdentity.VERIFIED->Unit
                TransferDestinationIdentity.WRONG_KIND->throw IllegalStateException("Transfer verification failed for ${item.name}: destination is a directory, not the copied file")
                TransferDestinationIdentity.WRONG_NAME->throw IllegalStateException("Transfer verification failed for ${item.name}: destination name does not match the copied file")
                TransferDestinationIdentity.SIZE_MISMATCH->throw IllegalStateException("Transfer verification failed for ${item.name}: size mismatch")
            }
            if(hashesMatchWhenComparable(item.hash,verify.value.item.hash)==false||
                TransferHashVerificationPolicy.hashesMatchWhenComparable(item.hash,verify.value.item.hash)==false)
                throw IllegalStateException("Transfer verification failed for ${item.name}: common hash mismatch")
        }finally{try{pipeIn.close()}catch(_:Exception){};producer.interrupt()}
        return CopyOutcome.COPIED
    }

    private fun awaitProducer(producer:Thread,pipeIn:PipedInputStream,isCancelled:()->Boolean,targetCancellation:RequestCancellation?){
        var waited=0L
        while(true){
            when(TransferProducerJoinPolicy.decide(producer.isAlive,isCancelled()||targetCancellation?.isCancelled==true,waited)){
                TransferProducerJoinPolicy.Decision.DONE->return
                TransferProducerJoinPolicy.Decision.CANCELLED->{
                    try{pipeIn.close()}catch(_:Exception){}
                    producer.interrupt()
                    throw InterruptedException("Transfer cancelled while finishing download")
                }
                TransferProducerJoinPolicy.Decision.TIMED_OUT->{
                    try{pipeIn.close()}catch(_:Exception){}
                    producer.interrupt()
                    throw IllegalStateException("Download did not finish after upload; destination is unverified and the source item was retained")
                }
                TransferProducerJoinPolicy.Decision.WAIT->{
                    producer.join(TransferProducerJoinPolicy.POLL_MILLIS)
                    waited+=TransferProducerJoinPolicy.POLL_MILLIS
                }
            }
        }
    }

    /** Fresh paged source listing; second value flags a stale-cache fallback. */
    private fun listSourceChildren(path:String,isCancelled:()->Boolean,cancellation:RequestCancellation?):Pair<List<FileItem>,Boolean>{
        val children=mutableListOf<FileItem>();var stale=false;var page=1
        val childListing=TransferChildListingTracker()
        var listingDecision:TransferListingPaginationPolicy.Decision
        do{
            check(!isCancelled()){ "Transfer cancelled" }
            when(val listing=source.list(path,page,100,true,cancellation)){
                is ApiResult.Success->{
                    TransferFreshListingPolicy.requireFresh(listing.value,"Copying a source folder")
                    listingDecision=TransferListingPaginationPolicy.decide(page,100,listing.value.items.size,listing.value.total)
                    // A duplicated child means the listing may have omitted another
                    // child; stop before copying this page so a move can never
                    // delete an uncopied source item with the folder.
                    childListing.checkPage(listing.value.items.map{it.name})?.let{duplicate->
                        throw IllegalStateException("Source listing for $path contains duplicate entry '$duplicate'; transfer stopped and the source folder was retained")
                    }
                    children+=listing.value.items;if(listing.value.fromStaleCache)stale=true
                }
                is ApiResult.Failure->throw IllegalStateException(listing.message)
                else->throw IllegalStateException("Could not list $path")
            }
            when(listingDecision){
                TransferListingPaginationPolicy.Decision.INCONSISTENT->throw IllegalStateException("Source directory listing ended before its reported total; the source folder was retained: $path")
                TransferListingPaginationPolicy.Decision.TOO_LARGE->throw IllegalStateException("Source directory is too large to copy safely: $path")
                else->Unit
            }
            page++
        }while(listingDecision==TransferListingPaginationPolicy.Decision.MORE)
        return children to stale
    }

    /**
     * Last observation of the destination before a move deletes the source:
     * another client may have removed or replaced it after copy verification.
     * Only a fresh verified destination allows source deletion.
     */
    private fun recheckDestinationBeforeSourceDeletion(item:FileItem,targetPath:String,isCancelled:()->Boolean,cancellation:RequestCancellation?){
        val recheck=if(item.isDirectory){
            val parent=targetPath.substringBeforeLast('/').ifBlank{"/"}
            val name=targetPath.substringAfterLast('/')
            val observed=findTargetItem(parent,name,isCancelled,cancellation)
            TransferDestinationRecheckPolicy.decide(true,item.size,null,observed?.isDirectory,observed?.size)
        }else when(val details=target.details(targetPath,cancellation)){
            is ApiResult.Success->TransferDestinationRecheckPolicy.decide(
                false,item.size,hashesMatchWhenComparable(item.hash,details.value.item.hash),
                details.value.item.isDirectory,details.value.item.size)
            is ApiResult.Cancelled->throw InterruptedException("Transfer cancelled while rechecking the destination; source item was retained")
            else->TransferDestinationRecheck.UNVERIFIABLE
        }
        if(!TransferDestinationRecheckPolicy.mayDeleteSource(recheck)){
            val reason=when(recheck){
                TransferDestinationRecheck.MISSING->"the destination no longer exists"
                TransferDestinationRecheck.CHANGED->"the destination changed after the copy was verified"
                else->"the destination could not be rechecked"
            }
            throw IllegalStateException("Move stopped before source deletion because $reason at $targetPath; source item was retained")
        }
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
        if(!entry.item.isDirectory){
            // A same-size replacement during the copy must not be deleted as
            // if it were the copied file: re-read the source identity fresh
            // and retain it on any mismatch or unverifiable result. A source
            // resized after verification is likewise a newer version.
            val fresh=when(val details=source.details(entry.item.path,cancellation)){
                is ApiResult.Success->details.value.item
                is ApiResult.Cancelled->throw InterruptedException("Transfer cancelled before source deletion; source item was retained")
                else->null
            }
            if(fresh==null)throw IllegalStateException("Could not re-verify the source file before deletion; source item was retained")
            check(!TransferSourceSnapshotPolicy.fileChanged(entry.item.size,fresh.size)){
                "Source file changed after copying; the newer source version was retained" }
            if(!TransferSourceRecheckPolicy.isSameCopiedFile(entry.item,fresh)||hashesMatchWhenComparable(entry.item.hash,fresh.hash)==false)
                throw IllegalStateException("Destination was verified, but the source changed during the copy; the current source item was retained")
        }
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
        var page=1;var listingDecision:TransferListingPaginationPolicy.Decision
        do{
            when(val listing=source.list(parent,page,200,true,null)){
                is ApiResult.Success->{
                    if(!TransferFreshListingPolicy.isFresh(listing.value))return null
                    if(TransferSourceExistencePolicy.stillPresent(listing.value.items.map{it.name},name))return true
                    listingDecision=TransferListingPaginationPolicy.decide(page,200,listing.value.items.size,listing.value.total)
                }
                else->return null
            }
            // An inconsistent or capped listing cannot prove absence.
            if(listingDecision==TransferListingPaginationPolicy.Decision.INCONSISTENT||listingDecision==TransferListingPaginationPolicy.Decision.TOO_LARGE)return null
            page++
        }while(listingDecision==TransferListingPaginationPolicy.Decision.MORE)
        return false
    }

    /**
     * Scans the whole destination listing instead of returning the first
     * case-insensitive match: a case-sensitive backend may hold both
     * `Movie.mkv` and `movie.mkv`, and acting on only the first would let
     * REPLACE/verification pass against the wrong item before a move
     * deletes the source. Strict lookups (before any mutation) therefore
     * reject an ambiguous destination via [TransferDestinationMatchPolicy].
     * Cleanup lookups pass [strictAmbiguity]=false: there, any match only
     * proves something may remain, and blocking rollback on ambiguity
     * would strand the preserved backup. Matching is NFC-aware: a
     * destination spelled in decomposed Unicode is the same visible name.
     */
    private fun findTargetItem(parent:String,name:String,isCancelled:()->Boolean,cancellation:RequestCancellation?,strictAmbiguity:Boolean=true):FileItem?{
        var page=1;val matches=mutableListOf<FileItem>()
        var listingDecision:TransferListingPaginationPolicy.Decision
        do{
            check(!isCancelled()){ "Transfer cancelled" }
            val listing=target.list(parent,page,100,true,cancellation)
            val value=when(listing){is ApiResult.Success->TransferFreshListingPolicy.requireFresh(listing.value,"Destination conflict check");is ApiResult.Failure->throw IllegalStateException("Cannot inspect destination: ${listing.message}");else->throw IllegalStateException("Destination check did not finish")}
            matches+=value.items.filter{TransferNameNormalizationPolicy.matches(it.name,name)}
            listingDecision=TransferListingPaginationPolicy.decide(page,100,value.items.size,value.total)
            when(listingDecision){
                TransferListingPaginationPolicy.Decision.INCONSISTENT->throw IllegalStateException("Destination listing ended before its reported total; refusing to overwrite blindly")
                TransferListingPaginationPolicy.Decision.TOO_LARGE->throw IllegalStateException("Destination is too large to inspect safely")
                else->Unit
            }
            page++
        }while(listingDecision==TransferListingPaginationPolicy.Decision.MORE)
        return if(strictAmbiguity)TransferDestinationMatchPolicy.select(name,matches) else matches.firstOrNull()
    }

    private fun probeTargetDirectory(path:String,cancellation:RequestCancellation?):TransferDirectoryEnsurePolicy.Probe =
        when(val probe=target.list(path,1,1,true,cancellation)){
            is ApiResult.Success->{TransferFreshListingPolicy.requireFresh(probe.value,"Destination folder check");TransferDirectoryEnsurePolicy.Probe.EXISTS}
            is ApiResult.Cancelled->TransferDirectoryEnsurePolicy.Probe.CANCELLED
            is ApiResult.Loading->TransferDirectoryEnsurePolicy.Probe.INDETERMINATE
            is ApiResult.Failure->TransferDirectoryEnsurePolicy.Probe.FAILED
        }

    private fun ensureTargetDirectory(path:String,isCancelled:()->Boolean,cancellation:RequestCancellation?,ancestorDepth:Int=0){
        check(!isCancelled()){ "Transfer cancelled" };cancellation?.throwIfCancelled()
        val normalized=path.trimEnd('/').ifBlank{"/"};if(normalized=="/")return
        when(TransferDirectoryEnsurePolicy.afterProbe(probeTargetDirectory(normalized,cancellation))){
            TransferDirectoryEnsurePolicy.Decision.ENSURED->return
            TransferDirectoryEnsurePolicy.Decision.CANCELLED->throw InterruptedException()
            TransferDirectoryEnsurePolicy.Decision.FAIL->throw IllegalStateException("Destination folder check did not finish")
            TransferDirectoryEnsurePolicy.Decision.RECHECK->throw IllegalStateException("Destination folder check did not finish")
            TransferDirectoryEnsurePolicy.Decision.CREATE->{
                TransferDepthPolicy.requireMissingAncestorDepth(ancestorDepth,normalized)
                val parent=normalized.substringBeforeLast('/').ifBlank{"/"}
                ensureTargetDirectory(parent,isCancelled,cancellation,ancestorDepth+1)
                check(!isCancelled()){ "Transfer cancelled" };cancellation?.throwIfCancelled()
                val made=target.createFolder(normalized,cancellation)
                val createProbe=when(made){
                    is ApiResult.Success->TransferDirectoryEnsurePolicy.Probe.EXISTS
                    is ApiResult.Cancelled->TransferDirectoryEnsurePolicy.Probe.CANCELLED
                    is ApiResult.Loading->TransferDirectoryEnsurePolicy.Probe.INDETERMINATE
                    is ApiResult.Failure->TransferDirectoryEnsurePolicy.Probe.FAILED
                }
                when(TransferDirectoryEnsurePolicy.afterCreate(createProbe)){
                    TransferDirectoryEnsurePolicy.Decision.ENSURED->return
                    TransferDirectoryEnsurePolicy.Decision.CANCELLED->throw InterruptedException()
                    TransferDirectoryEnsurePolicy.Decision.RECHECK->{
                        // A failed create can be a harmless race (another
                        // client created it, or the first probe failed
                        // transiently). Only a fresh listable directory
                        // counts; otherwise keep the original create error.
                        check(!isCancelled()){ "Transfer cancelled" }
                        when(TransferDirectoryEnsurePolicy.afterRecheck(probeTargetDirectory(normalized,cancellation))){
                            TransferDirectoryEnsurePolicy.Decision.ENSURED->return
                            TransferDirectoryEnsurePolicy.Decision.CANCELLED->throw InterruptedException()
                            else->throw IllegalStateException(
                                if(made is ApiResult.Failure)"Cannot create destination folder $normalized: ${made.message}"
                                else "Cannot create destination folder $normalized")
                        }
                    }
                    else->throw IllegalStateException("Cannot create destination folder $normalized")
                }
            }
        }
    }
}
