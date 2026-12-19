package com.samavod.vod

import android.view.View
import android.widget.LinearLayout

// Item 13 slice 1: pure helpers extracted verbatim from MainActivity (no behavior change).

internal fun keepWholeChipsVisible(rail:android.widget.HorizontalScrollView,content:LinearLayout){
    fun update(){if(rail.width<=0)return;val left=rail.scrollX+rail.paddingLeft;val right=rail.scrollX+rail.width-rail.paddingRight;for(i in 0 until content.childCount){val child=content.getChildAt(i);child.visibility=if(child.left>=left&&child.right<=right)View.VISIBLE else View.INVISIBLE}}
    rail.setOnScrollChangeListener{_,_,_,_,_->update()};rail.post{update()}
}

internal fun remoteIcon(item:RemoteEntry):String{if(item.isDir)return "📁";return when(item.name.substringAfterLast('.',"").lowercase()){"mkv","mp4","avi","mov","wmv","flv","webm","m4v","ts"->"🎬";"srt","ass","ssa","vtt","sub"->"CC";"mp3","aac","flac","wav","m4a"->"♫";"jpg","jpeg","png","webp","gif"->"▧";"zip","rar","7z","tar","gz"->"▤";"pdf"->"PDF";else->"📄"}}

internal fun modifiedMillis(value:String):Long?{value.toLongOrNull()?.let{return it};return runCatching{java.time.Instant.parse(value).toEpochMilli()}.getOrNull()?:runCatching{java.time.OffsetDateTime.parse(value).toInstant().toEpochMilli()}.getOrNull()?:runCatching{java.time.LocalDate.parse(value.take(10)).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()}.getOrNull()}

internal fun mimeFor(name:String)=when(name.substringAfterLast('.',"").lowercase()){"mkv","mp4","avi","mov","wmv","flv","webm","m4v","ts"->"video/*";"mp3","aac","flac","wav","m4a"->"audio/*";"srt","ass","ssa","vtt"->"text/plain";"jpg","jpeg","png","webp","gif"->"image/*";"pdf"->"application/pdf";else->"*/*"}

internal fun parseSearchPage(raw:String,spec:RemoteSearchSpec,fallbackParent:String):Pair<List<RemoteEntry>,Int>{val data=org.json.JSONObject(raw).optJSONObject("data")?:throw IllegalStateException("Invalid search response");val arr=data.optJSONArray("content");val found=mutableListOf<RemoteEntry>();if(arr!=null)for(i in 0 until arr.length()){val f=arr.optJSONObject(i)?:continue;val name=f.optString("name");val parent=f.optString("parent",fallbackParent);val path=if(name.startsWith('/'))name else parent.trimEnd('/')+"/"+name;val item=RemoteEntry(name.substringAfterLast('/'),path,f.optBoolean("is_dir"),f.optLong("size"),f.optString("modified"),f.optString("raw_url"),f.optInt("type"),f.optJSONObject("hash_info")?.toString());if(spec.matches(item))found+=item};return found to data.optInt("total",arr?.length()?:found.size)}
