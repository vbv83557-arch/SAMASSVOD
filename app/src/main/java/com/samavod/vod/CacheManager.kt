package com.samavod.vod

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

class CacheManager(context:Context,private val db:ScanDatabase){
    private val settings=SettingsRepository(context)
    private val prefs=context.getSharedPreferences("samavod_cache",0)
    fun get(key:String):String?{if(!settings.cacheEnabled())return null;val raw=prefs.getString(key,null)?:return null;return try{val o=JSONObject(raw);val now=System.currentTimeMillis();val stored=o.optLong("stored",0L);val expires=o.optLong("expires");val effectiveExpires=if(stored>0L)minOf(expires,stored+settings.cacheTtlMillis())else expires;if(effectiveExpires<now){prefs.edit{remove(key)};null}else o.optString("value")}catch(_:Exception){prefs.edit{remove(key)};null}}
    fun getStale(key:String):String?{if(!settings.cacheEnabled())return null;val raw=prefs.getString(key,null)?:return null;return try{JSONObject(raw).optString("value").takeIf{it.isNotBlank()}}catch(_:Exception){prefs.edit{remove(key)};null}}
    fun put(key:String,value:String,ttlMillis:Long?=null){
        if(!settings.cacheEnabled())return
        val ttl=SettingsPolicy.cacheTtlMillis(ttlMillis?:settings.cacheTtlMillis())
        val now=System.currentTimeMillis();prefs.edit{putString(key,JSONObject().put("value",value).put("stored",now).put("expires",now+ttl).toString())}
    }
    fun invalidate(key:String){prefs.edit{remove(key)}}
    fun invalidatePrefix(prefix:String){prefs.edit{prefs.all.keys.filter{it.startsWith(prefix)}.forEach{remove(it)}}}
    fun cacheSizeBytes():Long = prefs.all.entries.sumOf{entry->entry.key.toByteArray(Charsets.UTF_8).size.toLong()+(entry.value?.toString()?.toByteArray(Charsets.UTF_8)?.size?.toLong()?:0L)}
    fun clear(){prefs.edit{clear()}}
}
