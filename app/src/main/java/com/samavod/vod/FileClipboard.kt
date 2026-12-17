package com.samavod.vod

/** App-local copy/cut state persisted in SQLite, separate from the system text clipboard. */
class FileClipboard(private val db:ScanDatabase){
    fun current():ClipboardSnapshot?=db.clipboard()
    fun put(account:String,path:String,items:List<RemoteEntry>,cut:Boolean){require(items.isNotEmpty()){"Select at least one file or folder"};db.saveClipboard(account,path,if(cut)"MOVE" else "COPY",items)}
    fun clear()=db.clearClipboard()
    fun removePaths(paths:Set<String>){val snapshot=db.clipboard()?:return;val done=paths.map{ClipboardPolicy.normalizePath(it)}.toSet();val remaining=snapshot.items.filter{it.path !in done};if(remaining.isEmpty())db.clearClipboard()else db.saveClipboard(snapshot.sourceAccount,snapshot.sourcePath,snapshot.operation,remaining)}
    fun validateTarget(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String,arabic:Boolean=false):String?=
        validateTargetSnapshot(snapshot,targetAccount,targetPath,arabic)
    companion object{
    internal fun validateTargetSnapshot(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String,arabic:Boolean=false):String?=
        validateTarget(snapshot,targetAccount,targetPath,arabic)
    fun validateTarget(snapshot:ClipboardSnapshot,targetAccount:String,targetPath:String,arabic:Boolean=false):String?{
        val normalized=ClipboardPolicy.normalizePath(targetPath).ifBlank{"/"}
        // Same account in another URL spelling is still the same
        // account for the same-folder / inside-itself guards.
        val sameAccount=AccountTokenKey.normalize(snapshot.sourceAccount)==AccountTokenKey.normalize(targetAccount)
        if(sameAccount&&normalized==ClipboardPolicy.normalizePath(snapshot.sourcePath).ifBlank{"/"})return if(arabic)"المصدر والوجهة هما المجلد نفسه؛ اختر مجلدًا آخر." else "Source and destination are the same folder"
        if(sameAccount){snapshot.items.firstOrNull{it.isDir&& run{val itemPath=ClipboardPolicy.normalizePath(it.path);val prefix=if(itemPath=="/")"/" else itemPath+"/";normalized==itemPath||normalized.startsWith(prefix)}}?.let{return if(arabic)"لا يمكن لصق مجلد داخل نفسه؛ اختر وجهة خارج هذا المجلد." else "A folder cannot be pasted inside itself"}}
        return null
    }
    }
}
