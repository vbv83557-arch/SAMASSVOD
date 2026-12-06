package com.samavod.vod

sealed class ApiResult<out T> {
    data object Loading : ApiResult<Nothing>()
    data class Success<T>(val value:T):ApiResult<T>()
    data class Failure(val message:String,val cause:Throwable?=null):ApiResult<Nothing>()
    data object Cancelled:ApiResult<Nothing>()
}

data class FileItem(val name:String,val path:String,val isDirectory:Boolean,val size:Long,val modified:String,val type:Int=0,val hash:String?=null,val rawUrl:String?=null,val thumbnail:String?=null)
data class DirectoryPage(val parent:String,val items:List<FileItem>,val total:Int,val writable:Boolean,val fromStaleCache:Boolean=false)
data class RemoteEntry(val name:String,val path:String,val isDir:Boolean,val size:Long,val modified:String,val url:String="",val type:Int=0,val hash:String?=null)
data class FileDetails(val item:FileItem,val created:String,val provider:String,val hashInfo:String?,val header:Map<String,String>)
data class AccountProfile(val id:Long,val name:String,val baseUrl:String,val tokenKey:String,val tier:String,val protected:Boolean,val active:Boolean)
data class FileOperation(val id:Long,val type:String,val source:String,val target:String,val total:Int,val completed:Int,val status:String,val error:String,val created:Long,val updated:Long,val resumePayload:String="")
data class ClipboardSnapshot(val sourceAccount:String,val sourcePath:String,val operation:String,val created:Long,val items:List<RemoteEntry>)
data class SavedBatchCommand(val id:Long,val name:String,val mode:Int,val first:String,val second:String)
data class AutomationRule(
    val id:Long,
    val name:String,
    val extension:String,
    val containsText:String,
    val targetPath:String,
    val move:Boolean,
    val enabled:Boolean = true,
    val priority:Int = 0,
    val minSizeBytes:Long? = null,
    val maxSizeBytes:Long? = null,
    val modifiedBeforeMillis:Long? = null,
    val modifiedAfterMillis:Long? = null,
    val pathPrefix:String = "",
    val accountUrl:String = "",
    val lastRunAtMillis:Long? = null,
    val lastResult:String = ""
)
data class SavedWorkflow(val id:Long,val name:String,val extension:String,val containsText:String,val renameMode:Int,val first:String,val second:String,val action:String,val targetPath:String)

enum class ConnectionState{CONNECTED,CONNECTING,OFFLINE,ERROR}
