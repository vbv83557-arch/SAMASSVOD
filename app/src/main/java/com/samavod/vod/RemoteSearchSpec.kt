package com.samavod.vod

/** Parses lightweight search operators without changing the OpenList request contract. */
data class RemoteSearchSpec(
    val terms:String,
    val extension:String?=null,
    val sizeOperator:String?=null,
    val sizeBytes:Long?=null,
    val type:String?=null,
    val folder:String?=null,
    val year:String?=null,
) {
    fun matches(item:RemoteEntry):Boolean {
        if(terms.isNotBlank()&&!item.name.contains(terms,ignoreCase=true)&&!item.path.contains(terms,ignoreCase=true))return false
        // The lowercased extension is derived once per entry and only when a
        // filter actually needs it, instead of once per extension/type check.
        val ext=if((extension!=null&&!item.isDir)||type!=null)item.name.substringAfterLast('.',"").lowercase() else ""
        if(extension!=null&&!item.isDir&&!ext.equals(extension,true))return false
        if(type!=null){val video=ext in VIDEO;val image=ext in IMAGE;val audio=ext in AUDIO;val subtitle=ext in SUBTITLE
            if(when(type){"video"->!video;"image"->!image;"audio"->!audio;"subtitle"->!subtitle;"folder"->!item.isDir;"file"->item.isDir;else->false})return false
        }
        if(folder!=null&&!item.path.contains(folder,ignoreCase=true))return false
        if(year!=null&&!item.modified.contains(year)&&!item.path.contains(year,ignoreCase=true))return false
        val expected=sizeBytes
        if(expected!=null&&!item.isDir){if(sizeOperator==">"&&item.size<=expected)return false;if(sizeOperator==">="&&item.size<expected)return false;if(sizeOperator=="<"&&item.size>=expected)return false;if(sizeOperator=="<="&&item.size>expected)return false;if(sizeOperator=="="&&item.size!=expected)return false}
        return true
    }
    companion object {
        private val VIDEO=setOf("mp4","mkv","avi","mov","wmv","flv","webm","m4v","ts","mpg","mpeg")
        private val IMAGE=setOf("jpg","jpeg","png","webp","gif","bmp")
        private val AUDIO=setOf("mp3","aac","flac","wav","m4a","ogg")
        private val SUBTITLE=setOf("srt","ass","ssa","vtt","sub")
        private val SIZE=Regex("size:([<>]=?)([0-9]+(?:\\.[0-9]+)?)(B|KB|MB|GB|TB)?",RegexOption.IGNORE_CASE)
        // Operator patterns are compiled once for the process instead of on
        // every parse() call (search re-parses on each keystroke).
        private val EXTENSION=Regex("(?:^|\\s)extension:([^\\s]+)",RegexOption.IGNORE_CASE)
        private val TYPE=Regex("(?:^|\\s)type:([^\\s]+)",RegexOption.IGNORE_CASE)
        private val FOLDER=Regex("(?:^|\\s)folder:([^\\s]+)",RegexOption.IGNORE_CASE)
        private val DATE=Regex("(?:^|\\s)date:(\\d{4})",RegexOption.IGNORE_CASE)
        private val WHITESPACE=Regex("\\s+")
        fun parse(query:String):RemoteSearchSpec {
            var terms=query
            var ext:String?=null;var op:String?=null;var bytes:Long?=null;var type:String?=null;var folder:String?=null;var year:String?=null
            EXTENSION.find(query)?.let{ext=it.groupValues[1].removePrefix(".");terms=terms.replace(it.value," ")}
            SIZE.find(query)?.let{m->op=m.groupValues[1];val value=m.groupValues[2].toDoubleOrNull()?:0.0;val factor=when(m.groupValues[3].uppercase()){"TB"->1L shl 40;"GB"->1L shl 30;"MB"->1L shl 20;"KB"->1L shl 10;else->1L};bytes=(value*factor).toLong();terms=terms.replace(m.value," ")}
            TYPE.find(query)?.let{type=it.groupValues[1].lowercase();terms=terms.replace(it.value," ")}
            FOLDER.find(query)?.let{folder=it.groupValues[1];terms=terms.replace(it.value," ")}
            DATE.find(query)?.let{year=it.groupValues[1];terms=terms.replace(it.value," ")}
            return RemoteSearchSpec(terms.trim().replace(WHITESPACE," "),ext,op,bytes,type,folder,year)
        }
    }
}
