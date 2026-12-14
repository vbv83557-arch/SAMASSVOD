package com.samavod.vod

import java.util.IdentityHashMap

data class CloudDuplicateItem(val account:AccountProfile,val file:FileItem)
data class RemoteDuplicateGroup(val signature:String,val confidence:String,val items:List<CloudDuplicateItem>,val folder:Boolean)

/**
 * A remote entry belongs to exactly one account. The path alone is not an identity: two accounts
 * can hold the same path, and collapsing them would hide the real cross-account duplicate.
 */
internal fun remoteIdentity(account:AccountProfile,file:FileItem):String=account.id.toString()+"\u0000"+account.baseUrl+"\u0000"+file.path

class DuplicateManager{
    fun remoteGroups(items:List<Pair<AccountProfile,FileItem>>):List<RemoteDuplicateGroup>{
        val distinct=items.distinctBy{remoteIdentity(it.first,it.second)}
        // The engine hands back the very instances it was given, so an identity map keeps the
        // account that owns each entry even when two accounts hold identical paths and metadata.
        val owned=IdentityHashMap<FileItem,Pair<AccountProfile,FileItem>>()
        distinct.forEach{owned[it.second]=it}
        val filePairs=distinct.filterNot{it.second.isDirectory}
        val files=DuplicateDetectionEngine().scan(
            filePairs.map{it.second},
            identity={file->owned[file]?.let{remoteIdentity(it.first,it.second)}?:file.path},
        ).groups.mapNotNull{group->
            val cloudItems=group.items.mapNotNull{file->owned[file]?.let{CloudDuplicateItem(it.first,it.second)}}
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
