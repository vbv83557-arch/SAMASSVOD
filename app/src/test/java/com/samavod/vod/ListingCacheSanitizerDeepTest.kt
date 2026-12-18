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

/**
 * Item 15 gap 11 (named extension, not from the task-262 map): signed-link
 * stripping in the persisted listing cache at depths and shapes the first
 * sanitizer tests do not reach. A missed nested `raw_url`/`sign` would put a
 * live download link on disk in SharedPreferences beyond its TTL.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListingCacheSanitizerDeepTest {

    @Test
    fun stripsSensitiveKeysAtRootAndInSiblingObjectsOutsideData() {
        val raw = """{"code":200,"sign":"root-secret","raw_url":"https://h/root?sign=a",
            "meta":{"thumb":"https://h/t?sign=b","keep":1},
            "data":{"content":[],"total":0}}"""

        val clean = ListingCacheSanitizer.sanitize(raw)!!

        assertFalse(clean.contains("root-secret"))
        assertFalse(clean.contains("sign=a"))
        assertFalse(clean.contains("sign=b"))
        assertEquals(1, JSONObject(clean).getJSONObject("meta").getInt("keep"))
    }

    @Test
    fun stripsSensitiveKeysNestedInArraysWithinArraysAndObjects() {
        val raw = """{"data":{"content":[
            {"name":"dir","children":[[{"name":"deep.mkv","raw_url":"https://h/d?sign=deep1",
              "extra":{"sign":"deep2","thumb":"https://h/t?sign=deep3"}}]]}
        ],"total":1}}"""

        val clean = ListingCacheSanitizer.sanitize(raw)!!

        assertFalse(clean.contains("deep1"))
        assertFalse(clean.contains("deep2"))
        assertFalse(clean.contains("deep3"))
        val deep = JSONObject(clean).getJSONObject("data").getJSONArray("content")
            .getJSONObject(0).getJSONArray("children").getJSONArray(0).getJSONObject(0)
        assertEquals("deep.mkv", deep.getString("name"))
        assertEquals(0, deep.getJSONObject("extra").length())
    }

    @Test
    fun removesSensitiveKeysWhateverTheirValueType() {
        val raw = """{"data":{"content":[
            {"name":"a","raw_url":{"href":"https://h/a?sign=obj-secret"},
             "sign":["arr-secret"],"thumb":12345}
        ],"total":1}}"""

        val clean = ListingCacheSanitizer.sanitize(raw)!!

        assertFalse(clean.contains("obj-secret"))
        assertFalse(clean.contains("arr-secret"))
        assertFalse(clean.contains("12345"))
        val entry = JSONObject(clean).getJSONObject("data")
            .getJSONArray("content").getJSONObject(0)
        assertEquals("a", entry.getString("name"))
        assertFalse(entry.has("raw_url"))
        assertFalse(entry.has("sign"))
        assertFalse(entry.has("thumb"))
    }

    @Test
    fun unicodeEscapedSensitiveKeyIsStillStripped() {
        // The JSON parser decodes the escape, so the key on disk would be
        // exactly raw_url; stripping must see through the spelling.
        val escapedKey = "\"" + "\\" + "u0072aw_url\""
        val raw = "{\"data\":{\"content\":[{\"name\":\"a\",$escapedKey:" +
            "\"https://h/a?sign=esc-secret\"}],\"total\":1}}"

        val clean = ListingCacheSanitizer.sanitize(raw)!!

        assertFalse(clean.contains("esc-secret"))
        assertFalse(clean.contains("raw_url"))
    }

    @Test
    fun lookalikeKeysAndOrdinaryValuesSurviveStripping() {
        val raw = """{"data":{"content":[
            {"name":"sign=of-the-times.mkv","raw_url2":"keep1","sign_count":3,
             "thumbnail":"keep2","unsigned":true,"modified":null}
        ],"total":1}}"""

        val clean = ListingCacheSanitizer.sanitize(raw)!!
        val entry = JSONObject(clean).getJSONObject("data")
            .getJSONArray("content").getJSONObject(0)

        assertEquals("sign=of-the-times.mkv", entry.getString("name"))
        assertEquals("keep1", entry.getString("raw_url2"))
        assertEquals(3, entry.getInt("sign_count"))
        assertEquals("keep2", entry.getString("thumbnail"))
        assertTrue(entry.getBoolean("unsigned"))
        assertTrue(entry.isNull("modified"))
    }

    @Test
    fun nonObjectDataIsNeverCached() {
        assertNull(ListingCacheSanitizer.sanitize("""{"code":200,"data":null}"""))
        assertNull(ListingCacheSanitizer.sanitize("""{"code":200,"data":[]}"""))
        assertNull(ListingCacheSanitizer.sanitize("""{"code":200,"data":"listing"}"""))
        assertNull(ListingCacheSanitizer.sanitize("""{"code":200,"data":42}"""))
        assertNull(ListingCacheSanitizer.sanitize("""[{"data":{"content":[]}}]"""))
        assertNull(ListingCacheSanitizer.sanitize("   "))
    }

    @Test
    fun emptyDataObjectIsCachedAndStaysEmpty() {
        val clean = ListingCacheSanitizer.sanitize("""{"code":200,"data":{}}""")!!
        assertEquals(0, JSONObject(clean).getJSONObject("data").length())
        assertEquals(200, JSONObject(clean).getInt("code"))
    }
}
