package com.samavod.vod

/** App-local copy/cut state persisted in SQLite, separate from the system text clipboard. */
class FileClipboard(private val db:ScanDatabase){
    fun current():ClipboardSnapshot?=db.clipboard()
    fun put(account:String,path:String,items:List<RemoteEntry>,cut:Boolean){require(items.isNotEmpty()){"Select at least one file or folder"};db.saveClipboard(account,path,if(cut)"MOVE" else "COPY",items)}
    fun clear()=db.clearClipboard()
    fun removePaths(paths:Set<String>){val snapshot=db.clipboard()?:return;val remaining=snapshot.items.filter{it.path !in paths};if(remaining.isEmpty())db.clearClipboard()else db.saveClipboard(snapshot.sourceAccount,snapshot.sourcePath,snapshot.operation,remaining)}
    fun validateTarget(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String):String?=validateTargetSnapshot(snapshot,targetAccount,targetPath)

    companion object{
        internal fun validateTargetSnapshot(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String):String?{
            if(snapshot.sourceAccount!=targetAccount)return null
            val normalized=targetPath.trimEnd('/').ifBlank{"/"}
            if(normalized==snapshot.sourcePath.trimEnd('/').ifBlank{"/"})return "Source and destination are the same folder"
            for(item in snapshot.items){
                if(!item.isDir)continue
                // Trim once per folder; the old code trimmed twice and built
                // trimmed+"/" for every folder item on every paste check.
                val trimmed=item.path.trimEnd('/')
                if(normalized==trimmed||(normalized.length>trimmed.length&&normalized.startsWith(trimmed)&&normalized[trimmed.length]=='/'))return "A folder cannot be pasted inside itself"
            }
            return null
        }
    }
}
