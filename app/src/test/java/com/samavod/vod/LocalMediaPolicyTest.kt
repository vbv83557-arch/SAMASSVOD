package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalMediaPolicyTest {

    @Test
    fun paddedUriAndBlankNameHealFromUri() {
        val entry = LocalMediaPolicy.canonical(
            1L, "", " content://tree/document/Movies%2Fa%20b.mkv ",
            10L, "application/octet-stream", 5L, " hash ",
            scanned = 6L, now = 100L
        )!!
        assertEquals("content://tree/document/Movies%2Fa%20b.mkv", entry.uri)
        assertEquals("a b.mkv", entry.name)
        assertEquals("video/*", entry.mime)
        assertEquals("hash", entry.hash)
    }

    @Test
    fun mimeNormalisesButSpecificMimeSurvives() {
        val padded = LocalMediaPolicy.canonical(
            1L, "a.mkv", "content://a", 1L,
            " VIDEO/X-Matroska ; charset=utf-8", 1L, "", now = 10L
        )!!
        assertEquals("video/x-matroska", padded.mime)
        val specific = LocalMediaPolicy.canonical(
            1L, "a.mkv", "content://a", 1L,
            "application/x-custom", 1L, "", now = 10L
        )!!
        assertEquals("application/x-custom", specific.mime)
        val audio = LocalMediaPolicy.canonical(
            1L, "song.mp3", "content://s", 1L, "", 1L, "", now = 10L
        )!!
        assertEquals("audio/*", audio.mime)
    }

    @Test
    fun blankIdentityDroppedAndFieldsClamped() {
        assertNull(
            LocalMediaPolicy.canonical(
                1L, "a.mkv", " null ", 1L, "", 1L, "", now = 10L
            )
        )
        assertNull(
            LocalMediaPolicy.canonical(
                1L, "a.mkv", "  ", 1L, "", 1L, "", now = 10L
            )
        )
        val entry = LocalMediaPolicy.canonical(
            1L, "a.mkv", "content://a", -5L, "", 999_999L, "   ",
            scanned = 999_999L, now = 10L
        )!!
        assertEquals(0L, entry.size)
        assertEquals(10L, entry.modified)
        assertEquals(10L, entry.scanned)
        assertEquals("", entry.hash)
    }
}
