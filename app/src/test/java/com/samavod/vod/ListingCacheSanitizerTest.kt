package com.samavod.vod

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListingCacheSanitizerTest {

    @Test
    fun stripsSignedUrlsAndSignTokensFromCachedEntries() {
        val raw = """{"code":200,"data":{"content":[
            {"name":"movie.mkv","is_dir":false,"size":12,"modified":"2026-01-01","type":2,
             "raw_url":"https://host/d/movie.mkv?sign=secret1",
             "thumb":"https://host/thumb/movie.jpg?sign=secret2","sign":"secret3"},
            {"name":"Series","is_dir":true,"size":0,"raw_url":"","sign":"secret4"}
        ],"total":2,"write":true}}"""

        val clean = ListingCacheSanitizer.sanitize(raw)!!

        assertFalse(clean.contains("secret1"))
        assertFalse(clean.contains("secret2"))
        assertFalse(clean.contains("secret3"))
        assertFalse(clean.contains("secret4"))
        assertFalse(clean.contains("raw_url"))
        val data = JSONObject(clean).getJSONObject("data")
        assertEquals(2, data.getInt("total"))
        assertTrue(data.getBoolean("write"))
        val first = data.getJSONArray("content").getJSONObject(0)
        assertEquals("movie.mkv", first.getString("name"))
        assertEquals(12, first.getInt("size"))
        assertEquals("Series", data.getJSONArray("content").getJSONObject(1).getString("name"))
    }

    @Test
    fun listingWithoutSensitiveKeysIsCachedUnchangedInContent() {
        val raw = """{"code":200,"data":{"content":[{"name":"a.txt","is_dir":false,"size":1}],"total":1,"write":false}}"""
        val clean = ListingCacheSanitizer.sanitize(raw)!!
        val entry = JSONObject(clean).getJSONObject("data").getJSONArray("content").getJSONObject(0)
        assertEquals("a.txt", entry.getString("name"))
        assertEquals(1, JSONObject(clean).getJSONObject("data").getInt("total"))
    }

    @Test
    fun unparseableOrDatalessResponsesAreNotCached() {
        assertNull(ListingCacheSanitizer.sanitize("not json"))
        assertNull(ListingCacheSanitizer.sanitize("""{"code":500,"message":"boom"}"""))
        assertNull(ListingCacheSanitizer.sanitize(""))
    }
}
