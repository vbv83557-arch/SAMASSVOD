package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

internal class OpenListApiException(val apiCode:Int,message:String):IllegalStateException(message)

class OpenListApi(private val config:ConnectionConfig){
    fun listDirectory(path:String="/",page:Int=1,perPage:Int=100,refresh:Boolean=false,cancellation:RequestCancellation?=null):String=
        listDirectoryEnvelope(path,page,perPage,refresh,cancellation).first

    /**
     * Listing response as (raw body, already-parsed envelope). call() must
     * parse the envelope to validate the OpenList code; returning that same
     * parse lets the repository map items without parsing a 100-200 entry
     * listing a second time, while the raw body is still what gets cached
     * byte-for-byte.
     */
    internal fun listDirectoryEnvelope(path:String="/",page:Int=1,perPage:Int=100,refresh:Boolean=false,cancellation:RequestCancellation?=null):Pair<String,JSONObject> =
        callEnvelope("/api/fs/list","POST",JSONObject().put("path",path).put("password","").put("page",page).put("per_page",perPage).put("refresh",refresh),cancellation)
    fun listAccountsAndStorages():List<FileItem>{val data=listDirectoryEnvelope("/",1,200,true).second.optJSONObject("data")?:return emptyList();val a=data.optJSONArray("content")?:JSONArray();return (0 until a.length()).mapNotNull{a.optJSONObject(it)?.let{v->FileItem(v.optString("name"),"/"+v.optString("name"),v.optBoolean("is_dir"),v.optLong("size"),v.optString("modified"),v.optInt("type"))}}}
    fun getFileInfo(path:String,cancellation:RequestCancellation?=null):FileDetails{val root=callEnvelope("/api/fs/get","POST",JSONObject().put("path",path).put("password",""),cancellation).second;val d=root.optJSONObject("data")?:throw IllegalStateException(root.optString("message","File information is unavailable"));val item=FileItem(d.optString("name"),path,d.optBoolean("is_dir"),d.optLong("size"),d.optString("modified"),d.optInt("type"),d.optJSONObject("hash_info")?.toString(),d.optString("raw_url").takeIf{it.isNotBlank()},d.optString("thumb").takeIf{it.isNotBlank()});val headers=mutableMapOf<String,String>();d.optJSONObject("header")?.let{o->o.keys().forEach{k->headers[k]=o.optString(k)}};return FileDetails(item,d.optString("created"),d.optString("provider"),d.optString("hashinfo").takeIf{it.isNotBlank()&&it!="null"},headers)}
    fun createDirectory(path:String,cancellation:RequestCancellation?=null)=call("/api/fs/mkdir","POST",JSONObject().put("path",path),cancellation)
    fun rename(path:String,newName:String,cancellation:RequestCancellation?=null)=call("/api/fs/rename","POST",JSONObject().put("path",path).put("name",newName),cancellation)
    fun copy(srcDir:String,dstDir:String,names:List<String>,cancellation:RequestCancellation?=null)=call("/api/fs/copy","POST",JSONObject().put("src_dir",srcDir).put("dst_dir",dstDir).put("names",JSONArray(names)),cancellation)
    fun move(srcDir:String,dstDir:String,names:List<String>,cancellation:RequestCancellation?=null)=call("/api/fs/move","POST",JSONObject().put("src_dir",srcDir).put("dst_dir",dstDir).put("names",JSONArray(names)),cancellation)
    fun delete(dir:String,names:List<String>,cancellation:RequestCancellation?=null)=call("/api/fs/remove","POST",JSONObject().put("dir",dir).put("names",JSONArray(names)),cancellation)
    fun search(parent:String,keywords:String,page:Int=1,perPage:Int=100,scope:Int=0,cancellation:RequestCancellation?=null):String=call("/api/fs/search","POST",JSONObject().put("parent",parent).put("keywords",keywords).put("scope",scope).put("page",page).put("per_page",perPage).put("password",""),cancellation)
    fun download(path:String,destination:OutputStream,cancellation:RequestCancellation?=null){val details=getFileInfo(path,cancellation);val url=details.item.rawUrl?:throw IllegalStateException("OpenList did not return a download URL");Connection.download(config,url,destination,cancellation)}
    fun upload(path:String,input:InputStream,length:Long,mime:String="application/octet-stream",cancellation:RequestCancellation?=null):String{AppLog.info("API Request","PUT /api/fs/put");val raw=Connection.upload(config,path,input,length,mime,cancellation);val envelope=JSONObject(raw);val code=envelope.optInt("code",200);if(code !in 200..299)throw OpenListApiException(code,envelope.optString("message","Upload failed ($code)"));AppLog.info("API Response","/api/fs/put code=$code");return raw}
    fun resolveDownload(path:String)=getFileInfo(path).item.rawUrl?:throw IllegalStateException("OpenList did not return a download URL")
    fun call(path:String,method:String="GET",body:JSONObject?=null,cancellation:RequestCancellation?=null):String=
        callEnvelope(path,method,body,cancellation).first

    /** Same request, validation, logging and errors as call(), plus the envelope it already parsed. */
    internal fun callEnvelope(path:String,method:String="GET",body:JSONObject?=null,cancellation:RequestCancellation?=null):Pair<String,JSONObject>{AppLog.info("API Request","$method $path");try{val raw=Connection.request(config,path,method,body?.toString(),cancellation);val envelope=try{JSONObject(raw)}catch(e:Exception){throw IllegalStateException("OpenList returned an invalid response",e)};val code=envelope.optInt("code",200);if(code !in 200..299)throw OpenListApiException(code,envelope.optString("message","OpenList error $code"));AppLog.info("API Response","$path code=$code");return raw to envelope}catch(e:Exception){if(e !is InterruptedException&&cancellation?.isCancelled!=true)AppLog.error("API $path",e);throw e}}
}
