package com.samavod.vod

import org.json.JSONObject

/**
 * Decodes one persisted cache entry. A corrupted entry must behave as a
 * cache miss (and be purged), never as a crash or as an empty payload that
 * blocks the network fallback: a blank value returned to the repository
 * would fail JSON parsing instead of refetching.
 */
internal object CacheEntryPolicy {
    sealed interface Result {
        data class Hit(val value: String) : Result
        /** Absent entry: plain miss, nothing to purge. */
        object Miss : Result
        /** Present but unusable (corrupt, blank, or expired for a fresh read): purge it. */
        object Purge : Result
    }

    fun decode(raw: String?, nowMillis: Long, allowStale: Boolean): Result {
        if (raw == null) return Result.Miss
        val entry = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return Result.Purge
        }
        val value = entry.optString("value")
        if (value.isBlank()) return Result.Purge
        if (!allowStale) {
            val expires = entry.optLong("expires", 0L)
            if (expires <= nowMillis) return Result.Purge
        }
        return Result.Hit(value)
    }

    fun isStorable(key: String, value: String): Boolean = key.isNotBlank() && value.isNotBlank()
}
