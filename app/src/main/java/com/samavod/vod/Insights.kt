package com.samavod.vod

data class LibraryInsights(val totalFiles:Int,val totalBytes:Long,val videos:Int,val audio:Int,val duplicates:Int,val recoverableBytes:Long,val recentOperations:List<String>)
class Insights(private val db:ScanDatabase,private val cleanup:DuplicateCleanupEngine) {
    fun calculate():LibraryInsights {val items=db.items();val groups=cleanup.groups();return LibraryInsights(items.size,items.sumOf{it.size},items.count{it.mime.startsWith("video/")},items.count{it.mime.startsWith("audio/")},groups.sumOf{it.size-1},groups.sumOf{cleanup.reclaimable(it)},db.logs().take(5))}
    fun readable(bytes:Long):String {if(bytes<1024)return "$bytes B";val units=arrayOf("KB","MB","GB","TB");var x=bytes.toDouble()/1024;var i=0;while(x>=1024&&i<units.lastIndex){x/=1024;i++};return "%.1f %s".format(x,units[i])}
}
