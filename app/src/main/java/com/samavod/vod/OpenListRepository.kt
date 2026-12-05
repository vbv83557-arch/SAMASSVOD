package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject

class OpenListRepository(private val api:OpenListApi,private val cache:CacheManager,private val accountKey:String){
    fun list(path:String="/",page:Int=1,limit:Int=100,refresh:Boolean=false,cancellation:RequestCancellation?=null):ApiResult<DirectoryPage> = result {
        val key="$accountKey|$path|$page|$limit";var stale=false
        cancellation?.throwIfCancelled();val raw=if(refresh)api.listDirectory(path,page,limit,true,cancellation).also{cache.put(key,it)} else cache.get(key)?:try{api.listDirectory(path,page,limit,false,cancellation).also{cache.put(key,it)}}catch(error:Exception){if(cancellation?.isCancelled==true)throw InterruptedException("Scan cancelled");cache.getStale(key)?.also{stale=true}?:throw error}
        val root=JSONObject(raw);val data=root.optJSONObject("data")?:throw IllegalStateException(root.optString("message","Invalid directory response"));val array=data.optJSONArray("content")?:JSONArray()
        val items=(0 until array.length()).mapNotNull{i->array.optJSONObject(i)?.let{f->val name=f.optString("name");FileItem(name,path.trimEnd('/')+"/"+name,f.optBoolean("is_dir"),f.optLong("size"),f.optString("modified"),f.optInt("type"),f.optJSONObject("hash_info")?.toString(),f.optString("raw_url").takeIf{it.isNotBlank()},f.optString("thumb").takeIf{it.isNotBlank()})}}.sortedWith(compareByDescending<FileItem>{it.isDirectory}.thenBy{it.name.lowercase()})
        DirectoryPage(path,items,data.optInt("total",items.size),data.optBoolean("write",false),stale)
    }
    fun accountsAndStorages():ApiResult<List<FileItem>> = result{api.listAccountsAndStorages()}
    fun details(path:String):ApiResult<FileDetails> = result{api.getFileInfo(path)}
    fun createFolder(path:String):ApiResult<Unit> = result{api.createDirectory(path);invalidatePath(parent(path));invalidatePath(path)}
    fun rename(path:String,name:String):ApiResult<Unit> = result{api.rename(path,name);val parent=parent(path);invalidatePath(parent);invalidatePath(path);invalidatePath(parent.trimEnd('/')+"/"+name)}
    fun batchRename(dir:String,renames:List<Pair<String,String>>):ApiResult<Unit> = result{api.batchRename(dir,renames);invalidatePath(dir);renames.forEach{(old,new)->invalidatePath(dir.trimEnd('/')+"/"+old);invalidatePath(dir.trimEnd('/')+"/"+new)}}
    fun copy(src:String,dst:String,names:List<String>):ApiResult<Unit> = result{api.copy(src,dst,names);invalidatePath(src);invalidatePath(dst);names.forEach{invalidatePath(dst.trimEnd('/')+"/"+it)}}
    fun move(src:String,dst:String,names:List<String>):ApiResult<Unit> = result{api.move(src,dst,names);invalidatePath(src);invalidatePath(dst);names.forEach{name->invalidatePath(src.trimEnd('/')+"/"+name);invalidatePath(dst.trimEnd('/')+"/"+name)}}
    fun delete(dir:String,names:List<String>):ApiResult<Unit> = result{api.delete(dir,names);invalidatePath(dir);names.forEach{invalidatePath(dir.trimEnd('/')+"/"+it)}}
    fun search(parent:String,query:String,page:Int=1,limit:Int=100):ApiResult<String> = result{api.search(parent,query,page,limit)}
    fun invalidate(path:String){invalidatePath(path)}
    private fun invalidatePath(path:String){val normalized=path.trimEnd('/').ifBlank{"/"};cache.invalidatePrefix("$accountKey|$normalized|");if(normalized!="/")cache.invalidatePrefix("$accountKey|$normalized/")}
    private fun parent(path:String)=path.substringBeforeLast('/').ifBlank{"/"}
    private inline fun <T> result(block:()->T):ApiResult<T> = try{ApiResult.Success(block())}catch(e:InterruptedException){ApiResult.Cancelled}catch(e:Exception){ApiResult.Failure(e.message?:"OpenList request failed",e)}
}
