package com.samavod.vod

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Item 15 gap 7 (extension beyond the six gaps named in map 262):
 * persisted cache-entry integrity. A corrupted or expired entry must be
 * purged and treated as a miss so the network fallback runs, never as a
 * crash or as a blank payload. Live provider behaviour stays NOT_RUN.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CacheEntryPolicyTest {

    private fun entry(value: String?, expires: Long?): String {
        val json = JSONObject()
        if (value != null) json.put("value", value)
        if (expires != null) json.put("expires", expires)
        return json.toString()
    }

    @Test
    fun absentEntryIsPlainMissWithNothingToPurge() {
        assertEquals(
            CacheEntryPolicy.Result.Miss,
            CacheEntryPolicy.decode(null, nowMillis = 1_000L, allowStale = false)
        )
        assertEquals(
            CacheEntryPolicy.Result.Miss,
            CacheEntryPolicy.decode(null, nowMillis = 1_000L, allowStale = true)
        )
    }

    @Test
    fun corruptedEntryIsPurgedInsteadOfCrashingOrBlockingFallback() {
        for (raw in listOf("", "not json", "[]", "{\"value\":", "null")) {
            assertEquals(
                "corrupt raw must purge: $raw",
                CacheEntryPolicy.Result.Purge,
                CacheEntryPolicy.decode(raw, nowMillis = 1_000L, allowStale = false)
            )
            assertEquals(
                "stale reads must not resurrect corrupt raw: $raw",
                CacheEntryPolicy.Result.Purge,
                CacheEntryPolicy.decode(raw, nowMillis = 1_000L, allowStale = true)
            )
        }
    }

    @Test
    fun blankOrMissingValueIsPurgedEvenWhenUnexpired() {
        assertEquals(
            CacheEntryPolicy.Result.Purge,
            CacheEntryPolicy.decode(entry("   ", 9_999L), nowMillis = 1_000L, allowStale = false)
        )
        assertEquals(
            CacheEntryPolicy.Result.Purge,
            CacheEntryPolicy.decode(entry(null, 9_999L), nowMillis = 1_000L, allowStale = true)
        )
    }

    @Test
    fun freshEntryHitsAndExpiryBoundaryPurges() {
        assertEquals(
            CacheEntryPolicy.Result.Hit("listing"),
            CacheEntryPolicy.decode(entry("listing", 1_001L), nowMillis = 1_000L, allowStale = false)
        )
        // Expiry at exactly now is already expired for a fresh read.
        assertEquals(
            CacheEntryPolicy.Result.Purge,
            CacheEntryPolicy.decode(entry("listing", 1_000L), nowMillis = 1_000L, allowStale = false)
        )
        assertEquals(
            CacheEntryPolicy.Result.Purge,
            CacheEntryPolicy.decode(entry("listing", 999L), nowMillis = 1_000L, allowStale = false)
        )
        // A missing expiry defaults to 0, so a fresh read purges it.
        assertEquals(
            CacheEntryPolicy.Result.Purge,
            CacheEntryPolicy.decode(entry("listing", null), nowMillis = 1_000L, allowStale = false)
        )
    }

    @Test
    fun staleReadServesExpiredEntryButNeverCorruptOrBlank() {
        assertEquals(
            CacheEntryPolicy.Result.Hit("listing"),
            CacheEntryPolicy.decode(entry("listing", 999L), nowMillis = 1_000L, allowStale = true)
        )
        assertEquals(
            CacheEntryPolicy.Result.Hit("listing"),
            CacheEntryPolicy.decode(entry("listing", null), nowMillis = 1_000L, allowStale = true)
        )
    }

    @Test
    fun onlyNonBlankKeyAndValueAreStorable() {
        assertTrue(CacheEntryPolicy.isStorable("account:test:/", "listing"))
        assertFalse(CacheEntryPolicy.isStorable("", "listing"))
        assertFalse(CacheEntryPolicy.isStorable("   ", "listing"))
        assertFalse(CacheEntryPolicy.isStorable("account:test:/", ""))
        assertFalse(CacheEntryPolicy.isStorable("account:test:/", "  "))
    }
}
