package com.samavod.vod

import java.util.IdentityHashMap

data class CloudDuplicateItem(val account:AccountProfile,val file:FileItem)
data class RemoteDuplicateGroup(val signature:String,val confidence:String,val items:List<CloudDuplicateItem>,val folder:Boolean)

/**
 * A remote entry belongs to exactly one account. The path alone is not an identity: two accounts
 * can hold the same path, and collapsing them would hide the real cross-account duplicate.
 */
// Canonical account/path identity (P12): the same entry re-read under
// another spelling of its account ("HTTPS://A.EXAMPLE:443/") or path
// ("//Movies//Movie.mkv/") is one entry, never a duplicate of itself.
// The profile id stays in the key, so two saved profiles never merge.
internal fun remoteIdentity(account:AccountProfile,file:FileItem):String=account.id.toString()+"\u0000"+AccountTokenKey.normalize(account.baseUrl)+"\u0000"+RemoteInventoryPolicy.canonicalPath(file.path)

class DuplicateManager{
    fun remoteGroups(items:List<Pair<AccountProfile,FileItem>>):List<RemoteDuplicateGroup>{
        // One pass: each remote identity string is built once and then reused for
        // de-duplication and for every engine level (it used to be rebuilt inside
        // the engine's identity lambda on each call).
        val distinctByIdentity=LinkedHashMap<String,Pair<AccountProfile,FileItem>>()
        for(item in items){
            val identity=remoteIdentity(item.first,item.second)
            if(identity !in distinctByIdentity)distinctByIdentity[identity]=item
        }
        val distinct=distinctByIdentity.values.toList()
        // The engine hands back the very instances it was given, so an identity map keeps the
        // account that owns each entry even when two accounts hold identical paths and metadata.
        val owned=IdentityHashMap<FileItem,Pair<AccountProfile,FileItem>>()
        val identities=IdentityHashMap<FileItem,String>()
        for((identity,pair) in distinctByIdentity){
            owned[pair.second]=pair
            identities[pair.second]=identity
        }
        val filePairs=mutableListOf<Pair<AccountProfile,FileItem>>()
        val folderGroups=LinkedHashMap<String,MutableList<Pair<AccountProfile,FileItem>>>()
        for(pair in distinct){
            if(pair.second.isDirectory){
                val key=canonicalName(pair.second.name)
                if(key.isNotBlank())folderGroups.getOrPut(key){mutableListOf()}+=pair
            }else filePairs+=pair
        }
        val files=DuplicateDetectionEngine().scan(
            filePairs.map{it.second},
            identity={file->identities[file]?:file.path},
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
        val folders=folderGroups.values.filter{it.size>1}.map{group->
            RemoteDuplicateGroup(group.first().second.name,"folder name match • review contents",group.map{CloudDuplicateItem(it.first,it.second)},true)
        }
        // Sort key computed once per group, never inside the comparator.
        return (files+folders).map{Triple(it.folder,it.signature.lowercase(),it)}
            .sortedWith(compareByDescending<Triple<Boolean,String,RemoteDuplicateGroup>>{it.first}.thenBy{it.second})
            .map{it.third}
    }
    private fun canonicalName(name:String):String=name.substringBeforeLast('.',name).lowercase().replace(copySuffixPattern,"").replace(whitespacePattern," ").trim()

    private companion object{
        // Compiled once for the process, not once per folder in the inventory.
        val copySuffixPattern=Regex("\\s*(?:\\(\\d+\\)|\\[?copy(?:\\s*\\d+)?\\]?|[-_]copy(?:[-_ ]?\\d+)?)\\s*$")
        val whitespacePattern=Regex("\\s+")
    }
}
