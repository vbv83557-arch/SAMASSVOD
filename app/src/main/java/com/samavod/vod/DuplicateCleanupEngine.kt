package com.samavod.vod

class DuplicateCleanupEngine(private val db:ScanDatabase,private val ops:FileOps) {
    fun groups()=db.dupes()
    fun reclaimable(group:List<MediaItem>)=group.drop(1).sumOf{it.size}
    fun keepNewest(group:List<MediaItem>)=group.maxByOrNull{it.modified}?.uri
    fun remove(uris:Set<String>):Int {var n=0;db.items().filter{it.uri in uris}.forEach{if(ops.delete(it))n++};return n}
    fun autoSelect(group:List<MediaItem>)=group.filter{it.uri!=keepNewest(group)}.map{it.uri}.toSet()
}
