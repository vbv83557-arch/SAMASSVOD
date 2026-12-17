package com.samavod.vod

data class LibraryInsights(val totalFiles:Int,val totalBytes:Long,val videos:Int,val audio:Int,val duplicates:Int,val recoverableBytes:Long,val recentOperations:List<String>)
class Insights(private val db:ScanDatabase,private val cleanup:DuplicateCleanupEngine) {
    fun calculate():LibraryInsights {val items=db.items();val groups=cleanup.groups();return LibraryInsights(items.size,items.sumOf{it.size},items.count{AnalyticsSnapshotBuilder.mimeSpelling(it.mime).startsWith("video/")},items.count{AnalyticsSnapshotBuilder.mimeSpelling(it.mime).startsWith("audio/")},groups.sumOf{it.size-1},groups.sumOf{cleanup.reclaimable(it)},db.logs().take(5))}
    fun readable(bytes:Long):String=readableBytes(bytes)

    companion object {
        // Shared once instead of allocating a fresh units array on every
        // call: readable() runs per row in file/series/duplicate lists, so
        // a single screen render could allocate it dozens of times. The
        // format call itself is untouched, so rounding and locale digits
        // in the output are exactly as before.
        private val UNITS=arrayOf("KB","MB","GB","TB")

        internal fun readableBytes(bytes:Long):String {if(bytes<1024)return "$bytes B";var x=bytes.toDouble()/1024;var i=0;while(x>=1024&&i<UNITS.lastIndex){x/=1024;i++};return "%.1f %s".format(x,UNITS[i])}
    }
}
