package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject

class OpenListRepository(private val api:OpenListApi,private val cache:CacheManager,accountKey:String){
    // Cache identity is canonical on both sides: another spelling of the same
    // account (host case/default port) or folder (repeated/trailing slashes)
    // must hit and invalidate the same listing, not a twin entry.
    private val accountKey=AccountTokenKey.normalize(accountKey)
    private fun cachePath(path:String)=RemoteInventoryPolicy.canonicalPath(path).ifBlank{"/"}
    fun list(path:String="/",page:Int=1,limit:Int=100,refresh:Boolean=false,cancellation:RequestCancellation?=null):ApiResult<DirectoryPage> = result {
        val key="$accountKey|${cachePath(path)}|$page|$limit";var stale=false
        cancellation?.throwIfCancelled()
        // Fresh listings reuse the envelope OpenListApi already parsed to
        // validate the response code, so a page is parsed once, not twice;
        // the raw body is still cached unchanged. Cached/stale bodies have
        // no live parse, so they are parsed here exactly as before.
        fun fresh(refreshFlag:Boolean):JSONObject{
            val (raw,envelope)=api.listDirectoryEnvelope(path,page,limit,refreshFlag,cancellation)
            ListingCacheSanitizer.sanitize(raw)?.let{clean->cache.put(key,clean)}
            return envelope
        }
        fun staleOrThrow(error:Exception):JSONObject{
            if(cancellation?.isCancelled==true)throw InterruptedException("Scan cancelled")
            val raw=cache.getStale(key)?.let{ListingCacheSanitizer.sanitize(it)}?:throw error
            stale=true
            return JSONObject(raw)
        }
        val root=if(refresh){
            try{fresh(true)}catch(error:Exception){staleOrThrow(error)}
        }else{
            cache.get(key)?.let{ListingCacheSanitizer.sanitize(it)}?.let{JSONObject(it)}
                ?:try{fresh(false)}catch(error:Exception){staleOrThrow(error)}
        }
        val data=root.optJSONObject("data")?:throw IllegalStateException(root.optString("message","Invalid directory response"));val array=data.optJSONArray("content")?:JSONArray()
        // The child-path prefix is built once instead of trimEnd per
        // entry, and sorting computes each name's lowercase key once
        // (see sortedDirectoryItems) instead of once per comparison.
        val childPrefix=path.trimEnd('/')+"/"
        val parsed=(0 until array.length()).mapNotNull{i->array.optJSONObject(i)?.let{f->val name=f.optString("name");FileItem(name,childPrefix+name,f.optBoolean("is_dir"),f.optLong("size"),f.optString("modified"),f.optInt("type"),f.optJSONObject("hash_info")?.toString(),f.optString("raw_url").takeIf{it.isNotBlank()},f.optString("thumb").takeIf{it.isNotBlank()})}}
        val items=sortedDirectoryItems(parsed)
        DirectoryPage(path,items,data.optInt("total",items.size),data.optBoolean("write",false),stale)
    }
    fun accountsAndStorages():ApiResult<List<FileItem>> = result{api.listAccountsAndStorages()}
    fun details(path:String,cancellation:RequestCancellation?=null):ApiResult<FileDetails> = result{api.getFileInfo(path,cancellation)}
    fun createFolder(path:String,cancellation:RequestCancellation?=null):ApiResult<Unit> = result{api.createDirectory(path,cancellation);invalidatePaths(listOf(parent(path),path))}
    fun rename(path:String,name:String,cancellation:RequestCancellation?=null):ApiResult<Unit> = result{api.rename(path,name,cancellation);val parent=parent(path);invalidatePaths(listOf(parent,path,parent.trimEnd('/')+"/"+name))}
    fun copy(src:String,dst:String,names:List<String>,cancellation:RequestCancellation?=null):ApiResult<Unit> = result{api.copy(src,dst,names,cancellation);invalidatePaths(listOf(src,dst)+names.map{dst.trimEnd('/')+"/"+it})}
    fun move(src:String,dst:String,names:List<String>,cancellation:RequestCancellation?=null):ApiResult<Unit> = result{api.move(src,dst,names,cancellation);invalidatePaths(listOf(src,dst)+names.flatMap{name->listOf(src.trimEnd('/')+"/"+name,dst.trimEnd('/')+"/"+name)})}
    fun delete(dir:String,names:List<String>,cancellation:RequestCancellation?=null):ApiResult<Unit> = result{api.delete(dir,names,cancellation);invalidatePaths(listOf(dir)+names.map{dir.trimEnd('/')+"/"+it})}
    /**
     * A retried delete is idempotent: if OpenList reports a delete failure, refresh the parent
     * listing and accept the operation only when that exact name is already absent.
     */
    fun deleteIfPresent(dir:String,name:String):ApiResult<Unit>{
        val deletion=delete(dir,listOf(name))
        if(deletion !is ApiResult.Failure)return deletion
        return resolveDeleteAfterPresenceCheck(deletion,containsEntry(dir,name))
    }
    private fun containsEntry(dir:String,name:String):ApiResult<Boolean> = result{
        var page=1
        var total=Int.MAX_VALUE
        while((page-1)*200<total){
            val listing=when(val loaded=list(dir,page,200,true)){
                is ApiResult.Success->loaded.value
                is ApiResult.Failure->throw IllegalStateException(loaded.message,loaded.cause)
                ApiResult.Cancelled->throw InterruptedException("Delete verification cancelled")
                ApiResult.Loading->throw IllegalStateException("Directory listing did not finish")
            }
            if(listing.fromStaleCache)throw IllegalStateException("Delete verification requires a fresh directory listing")
            if(listingContainsName(listing.items.map{it.name},name))return@result true
            total=listing.total
            page++
            if(page>1000)throw IllegalStateException("Directory is too large to verify a retried delete safely")
        }
        false
    }
    fun search(parent:String,query:String,page:Int=1,limit:Int=100,cancellation:RequestCancellation?=null):ApiResult<String> = result{api.search(parent,query,page,limit,cancellation=cancellation)}
    fun invalidate(path:String){invalidatePaths(listOf(path))}
    private fun invalidatePaths(paths:List<String>){
        cache.invalidatePrefixes(cacheInvalidationPrefixes(accountKey,paths))
    }
    private fun parent(path:String)=path.substringBeforeLast('/').ifBlank{"/"}
    private inline fun <T> result(block:()->T):ApiResult<T> = try{ApiResult.Success(block())}catch(e:InterruptedException){ApiResult.Cancelled}catch(e:Exception){ApiResult.Failure(e.message?:"OpenList request failed",e)}
}

/**
 * Cache-key prefixes covering [paths] for one account: each path
 * contributes its exact listing prefix ("account|path|") and, except for
 * the root, its descendant prefix ("account|path/") -- exactly the pair
 * the old per-path invalidation issued, deduplicated in first-seen order
 * so a bulk operation invalidates in one cache pass instead of two full
 * scans per path. Paths keep the canonical identity list() caches under
 * (RemoteInventoryPolicy.canonicalPath, blank as root) and [accountKey]
 * is the repository's already-normalized account key, so a twin spelling
 * of a folder invalidates the same listing it would have hit.
 */
internal fun cacheInvalidationPrefixes(accountKey:String,paths:List<String>):List<String>{
    val prefixes=LinkedHashSet<String>()
    for(path in paths){
        val normalized=RemoteInventoryPolicy.canonicalPath(path).ifBlank{"/"}
        prefixes.add("$accountKey|$normalized|")
        if(normalized!="/")prefixes.add("$accountKey|$normalized/")
    }
    return prefixes.toList()
}

/**
 * Directory order: folders first, then name lowercase. The key is
 * computed once per item (decorate-sort-undecorate); the old
 * comparator recomputed name.lowercase() in every comparison.
 * Equal keys keep input order, exactly as the old stable sort did.
 * The key uses the same no-locale lowercase() the comparator used,
 * not the Locale.ROOT fold listingContainsName applies below.
 */
internal fun sortedDirectoryItems(items:List<FileItem>):List<FileItem> =
    items.map{it to it.name.lowercase()}
        .sortedWith(compareByDescending<Pair<FileItem,String>>{it.first.isDirectory}.thenBy{it.second})
        .map{it.first}

/**
 * Presence identity for delete verification (P12): the name asked for
 * and the fresh listing can spell the same entry differently -- padded
 * (" movie.mkv " from a restored selection) or case-folded by a
 * case-insensitive storage -- and a literal comparison then reported
 * the item absent, so a failed delete was accepted as completed while
 * the file remained (and its inventory row was dropped as deleted).
 * Trimmed, case-folded comparison is the conservative direction here:
 * a twin-spelled namesake only keeps the original delete failure
 * visible, it can never declare a present item gone. A blank name
 * identifies nothing and is never present.
 */
internal fun listingContainsName(names: List<String>, name: String): Boolean {
    val wanted = name.trim().lowercase(java.util.Locale.ROOT)
    if (wanted.isEmpty()) return false
    return names.any { it.trim().lowercase(java.util.Locale.ROOT) == wanted }
}

/** Keeps a failed delete failed unless a fresh parent listing confirms the exact item is gone. */
internal fun resolveDeleteAfterPresenceCheck(
    deletion:ApiResult<Unit>,
    presence:ApiResult<Boolean>
):ApiResult<Unit> = when(deletion){
    is ApiResult.Failure->when(presence){
        is ApiResult.Success->if(presence.value)deletion else ApiResult.Success(Unit)
        else->deletion
    }
    else->deletion
}
