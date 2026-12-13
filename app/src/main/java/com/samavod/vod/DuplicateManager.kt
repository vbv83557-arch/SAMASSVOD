package com.samavod.vod

data class CloudDuplicateItem(val account:AccountProfile,val file:FileItem)
data class RemoteDuplicateGroup(val signature:String,val confidence:String,val items:List<CloudDuplicateItem>,val folder:Boolean)

class DuplicateManager{
    fun remoteGroups(items:List<Pair<AccountProfile,FileItem>>):List<RemoteDuplicateGroup>{
        val distinct=items.distinctBy{it.first.baseUrl+"\u0000"+it.second.path}
        val filePairs=distinct.filterNot{it.second.isDirectory}
        val byPath=filePairs.associateBy{it.second.path}
        val files=DuplicateDetectionEngine().scan(filePairs.map{it.second})
            .groups.mapNotNull{group->
                val cloudItems=group.items.mapNotNull{file->byPath[file.path]?.let{CloudDuplicateItem(it.first,file)}}
                if(cloudItems.size<2)null else RemoteDuplicateGroup(
                    group.confidenceLabel,
                    when(group.level){
                        DuplicateMatchLevel.HASH->"hash match"
                        DuplicateMatchLevel.NAME_AND_SIZE->"normalized name + size"
                        DuplicateMatchLevel.SIZE_ONLY->"size only"
                    },
                    cloudItems,
                    false,
                )
            }
        val folders=distinct.filter{it.second.isDirectory}.groupBy{canonicalName(it.second.name)}.filterKeys{it.isNotBlank()}.values.filter{it.size>1}.map{group->
            RemoteDuplicateGroup(group.first().second.name,"folder name match • review contents",group.map{CloudDuplicateItem(it.first,it.second)},true)
        }
        return (files+folders).sortedWith(compareByDescending<RemoteDuplicateGroup>{it.folder}.thenBy{it.signature.lowercase()})
    }
    private fun canonicalName(name:String):String=name.substringBeforeLast('.',name).lowercase().replace(Regex("\\s*(?:\\(\\d+\\)|\\[?copy(?:\\s*\\d+)?\\]?|[-_]copy(?:[-_ ]?\\d+)?)\\s*$"),"").replace(Regex("\\s+")," ").trim()
}
