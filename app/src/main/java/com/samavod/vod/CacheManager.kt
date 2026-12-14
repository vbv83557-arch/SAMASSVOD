package com.samavod.vod

import android.content.Context
import org.json.JSONObject

class CacheManager(context:Context,private val db:ScanDatabase){
    private val settings=SettingsRepository(context)
    private val prefs=context.getSharedPreferences("samavod_cache",0)
    fun get(key:String):String?{if(!settings.cacheEnabled())return null;val raw=prefs.getString(key,null)?:return null;return try{val o=JSONObject(raw);if(o.optLong("expires")<System.currentTimeMillis())null else o.optString("value")}catch(_:Exception){prefs.edit().remove(key).apply();null}}
    fun getStale(key:String):String?{if(!settings.cacheEnabled())return null;val raw=prefs.getString(key,null)?:return null;return try{JSONObject(raw).optString("value").takeIf{it.isNotBlank()}}catch(_:Exception){prefs.edit().remove(key).apply();null}}
    fun put(key:String,value:String,ttlMillis:Long?=null){
        if(!settings.cacheEnabled())return
        val ttl=SettingsPolicy.cacheTtlMillis(ttlMillis?:settings.cacheTtlMillis())
        prefs.edit().putString(key,JSONObject().put("value",value).put("expires",System.currentTimeMillis()+ttl).toString()).apply()
    }
    fun invalidate(key:String){prefs.edit().remove(key).apply()}
    fun invalidatePrefix(prefix:String){val editor=prefs.edit();prefs.all.keys.filter{it.startsWith(prefix)}.forEach(editor::remove);editor.apply()}
    fun cacheSizeBytes():Long = prefs.all.entries.sumOf{entry->entry.key.toByteArray(Charsets.UTF_8).size.toLong()+(entry.value?.toString()?.toByteArray(Charsets.UTF_8)?.size?.toLong()?:0L)}
    fun clear(){prefs.edit().clear().apply()}
}
