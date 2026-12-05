package com.samavod.vod

/** App-local copy/cut state persisted in SQLite, separate from the system text clipboard. */
class FileClipboard(private val db:ScanDatabase){
    fun current():ClipboardSnapshot?=db.clipboard()
    fun put(account:String,path:String,items:List<RemoteEntry>,cut:Boolean){require(items.isNotEmpty()){"Select at least one file or folder"};db.saveClipboard(account,path,if(cut)"MOVE" else "COPY",items)}
    fun clear()=db.clearClipboard()
    fun removePaths(paths:Set<String>){val snapshot=db.clipboard()?:return;val remaining=snapshot.items.filter{it.path !in paths};if(remaining.isEmpty())db.clearClipboard()else db.saveClipboard(snapshot.sourceAccount,snapshot.sourcePath,snapshot.operation,remaining)}
    fun validateTarget(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String):String?{
        val normalized=targetPath.trimEnd('/').ifBlank{"/"}
        if(snapshot.sourceAccount==targetAccount&&normalized==snapshot.sourcePath.trimEnd('/').ifBlank{"/"})return "Source and destination are the same folder"
        if(snapshot.sourceAccount==targetAccount){snapshot.items.firstOrNull{it.isDir&& (normalized==it.path.trimEnd('/')||normalized.startsWith(it.path.trimEnd('/')+"/"))}?.let{return "A folder cannot be pasted inside itself"}}
        return null
    }
}
