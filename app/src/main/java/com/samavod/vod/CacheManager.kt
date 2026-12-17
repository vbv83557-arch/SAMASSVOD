package com.samavod.vod

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

class CacheManager(context:Context,private val db:ScanDatabase){
    private val settings=SettingsRepository(context)
    private val prefs=context.getSharedPreferences("samavod_cache",0)
    init{
        // One-time cleanup (#244): listings cached before raw_url stripping
        // may hold signed URLs on disk. Reads already sanitize legacy
        // entries, but the stored bytes should not outlive the upgrade.
        if(!prefs.contains(RAW_URL_CLEANUP_KEY)){
            prefs.edit{clear();putBoolean(RAW_URL_CLEANUP_KEY,true)}
        }
    }
    // Read through `all` with an explicit type check: a corrupted/restored
    // value of the wrong SharedPreferences type must be a purged miss, not a
    // ClassCastException from getString on the listing path.
    private fun read(key:String,allowStale:Boolean):String?{
        if(!settings.cacheEnabled())return null
        val stored=prefs.all[key]?:return null
        val raw=stored as? String
        if(raw==null){prefs.edit{remove(key)};return null}
        val now=System.currentTimeMillis()
        if(!allowStale){
            val entry=try{JSONObject(raw)}catch(_:Exception){null}
            val storedAt=entry?.optLong("stored",0L)?:0L
            if(storedAt>0L&&storedAt+settings.cacheTtlMillis()<now){prefs.edit{remove(key)};return null}
        }
        return when(val decoded=CacheEntryPolicy.decode(raw,now,allowStale)){
            is CacheEntryPolicy.Result.Hit->decoded.value
            CacheEntryPolicy.Result.Miss->null
            CacheEntryPolicy.Result.Purge->{prefs.edit{remove(key)};null}
        }
    }
    fun get(key:String):String?=read(key,allowStale=false)
    fun getStale(key:String):String?=read(key,allowStale=true)
    fun put(key:String,value:String,ttlMillis:Long?=null){
        if(!settings.cacheEnabled()||!CacheEntryPolicy.isStorable(key,value))return
        val ttl=SettingsPolicy.cacheTtlMillis(ttlMillis?:settings.cacheTtlMillis())
        val now=System.currentTimeMillis();prefs.edit{putString(key,JSONObject().put("value",value).put("stored",now).put("expires",now+ttl).toString())}
    }
    // Removals commit() synchronously and report success: with apply() a
    // process kill right after the user clears the cache (or after a remote
    // mutation invalidates a listing) could resurrect the old entries on
    // next launch — cached paths the user was told were cleared, or a stale
    // listing hiding the mutation. put() stays apply(): losing a write is
    // only a cache miss. Callers that announce success must check the
    // returned value instead of assuming the clear persisted.
    fun invalidate(key:String):Boolean=prefs.edit().remove(key).commit()
    fun invalidatePrefix(prefix:String):Boolean{val editor=prefs.edit();prefs.all.keys.filter{it.startsWith(prefix)&&it!=RAW_URL_CLEANUP_KEY}.forEach(editor::remove);return editor.commit()}
    fun cacheSizeBytes():Long = prefs.all.entries.filter{it.key!=RAW_URL_CLEANUP_KEY}.sumOf{entry->entry.key.toByteArray(Charsets.UTF_8).size.toLong()+(entry.value?.toString()?.toByteArray(Charsets.UTF_8)?.size?.toLong()?:0L)}
    fun clear():Boolean=prefs.edit().clear().putBoolean(RAW_URL_CLEANUP_KEY,true).commit()
    companion object{const val RAW_URL_CLEANUP_KEY="raw_url_cleanup_v1"}
}
