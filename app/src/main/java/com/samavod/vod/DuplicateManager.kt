package com.samavod.vod

data class CloudDuplicateItem(val account:AccountProfile,val file:FileItem)
data class RemoteDuplicateGroup(val signature:String,val confidence:String,val items:List<CloudDuplicateItem>,val folder:Boolean)

class DuplicateManager{
    fun remoteGroups(items:List<Pair<AccountProfile,FileItem>>):List<RemoteDuplicateGroup>{
        val distinct=items.distinctBy{it.first.baseUrl+"\u0000"+it.second.path}
        val files=distinct.filterNot{it.second.isDirectory}.groupBy{(_,file)->
            val hash=canonicalHash(file.hash)
            if(hash!=null)"hash:$hash" else "file:${canonicalFileName(file.name)}|${file.size}"
        }.values.filter{it.size>1}.map{group->
            val strong=canonicalHash(group.first().second.hash)!=null
            RemoteDuplicateGroup(if(strong)"content hash" else "${group.first().second.name} • ${group.first().second.size}",if(strong)"hash match" else "normalized name + size",group.map{CloudDuplicateItem(it.first,it.second)},false)
        }
        val folders=distinct.filter{it.second.isDirectory}.groupBy{canonicalName(it.second.name)}.filterKeys{it.isNotBlank()}.values.filter{it.size>1}.map{group->
            RemoteDuplicateGroup(group.first().second.name,"folder name match • review contents",group.map{CloudDuplicateItem(it.first,it.second)},true)
        }
        return (files+folders).sortedWith(compareByDescending<RemoteDuplicateGroup>{it.folder}.thenBy{it.signature.lowercase()})
    }
    private fun canonicalFileName(name:String):String{val extension=name.substringAfterLast('.',"").lowercase();return "${canonicalName(name)}.$extension"}
    private fun canonicalHash(raw:String?):String?{
        if(raw.isNullOrBlank()||raw=="null"||raw=="{}")return null
        val text=raw.trim()
        val structured=Regex("\"(sha256|sha1|md5|hash)\"\\s*:\\s*\"([a-fA-F0-9]{32,128})\"",RegexOption.IGNORE_CASE).find(text)
        if(structured!=null)return "${structured.groupValues[1].lowercase()}:${structured.groupValues[2].lowercase()}"
        return text.lowercase().takeIf{it.matches(Regex("[a-f0-9]{32,128}"))}
    }
    private fun canonicalName(name:String):String=name.substringBeforeLast('.',name).lowercase().replace(Regex("\\s*(?:\\(\\d+\\)|\\[?copy(?:\\s*\\d+)?\\]?|[-_]copy(?:[-_ ]?\\d+)?)\\s*$"),"").replace(Regex("\\s+")," ").trim()
}
