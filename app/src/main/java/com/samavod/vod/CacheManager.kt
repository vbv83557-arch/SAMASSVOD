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
    fun invalidatePrefix(prefix:String):Boolean=invalidatePrefixes(listOf(prefix))
    /**
     * Removes every key starting with any of [prefixes] in one pass: a
     * single prefs.all snapshot, a single editor and a single commit,
     * however many prefixes the caller has. Bulk copy/move/delete used
     * to call invalidatePrefix twice per affected path, and each call
     * copied the whole cache map (cached directory listings included)
     * and scanned every key, so deleting 100 names paid ~200 full-map
     * copies and scans. The removed key set is exactly the union the
     * sequential calls removed, including the RAW_URL_CLEANUP_KEY
     * exclusion invalidatePrefix already applied: the one-time cleanup
     * marker must survive any batch, even an empty-prefix one.
     * commit() and the Boolean result match the current durable-
     * invalidation semantics above. An empty batch is a no-op success.
     */
    fun invalidatePrefixes(prefixes:Collection<String>):Boolean{
        if(prefixes.isEmpty())return true
        val editor=prefs.edit()
        prefs.all.keys.filter{key->key!=RAW_URL_CLEANUP_KEY&&prefixes.any{key.startsWith(it)}}.forEach(editor::remove)
        return editor.commit()
    }
    fun cacheSizeBytes():Long{
        var total=0L
        for(entry in prefs.all.entries){
            if(entry.key==RAW_URL_CLEANUP_KEY)continue
            total+=utf8ByteLength(entry.key)
            val value=entry.value
            if(value!=null)total+=utf8ByteLength(value.toString())
        }
        return total
    }
    fun clear():Boolean=prefs.edit().clear().putBoolean(RAW_URL_CLEANUP_KEY,true).commit()
    companion object{
        const val RAW_URL_CLEANUP_KEY="raw_url_cleanup_v1"

        // Same count as String.toByteArray(Charsets.UTF_8).size, including
        // the one-byte '?' replacement for an unpaired surrogate, but
        // without copying every key and cached value into a fresh
        // ByteArray.
        internal fun utf8ByteLength(text:String):Long{
            var total=0L
            var index=0
            while(index<text.length){
                val c=text[index]
                when{
                    c.code<0x80->total+=1
                    c.code<0x800->total+=2
                    c.isHighSurrogate()&&index+1<text.length&&text[index+1].isLowSurrogate()->{total+=4;index++}
                    c.isSurrogate()->total+=1
                    else->total+=3
                }
                index++
            }
            return total
        }
    }
}
