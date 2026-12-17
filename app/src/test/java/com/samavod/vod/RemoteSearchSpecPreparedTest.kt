package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteSearchSpecPreparedTest {
    private fun file(name: String, size: Long = 1L, modified: String = "", path: String = "/v/$name") =
        RemoteEntry(name, path, false, size, modified)

    @Test fun allOperatorsParseTogetherAndRepeatedly() {
        val query = "movie extension:.MKV size:>=2GB type:video folder:/Movies date:2023"
        repeat(3) {
            val spec = RemoteSearchSpec.parse(query)
            assertEquals("movie", spec.terms)
            assertEquals("mkv", spec.extension)
            assertEquals(">=", spec.sizeOperator)
            assertEquals(2L shl 30, spec.sizeBytes)
            assertEquals("video", spec.type)
            assertEquals("/Movies", spec.folder)
            assertEquals("2023", spec.year)
        }
    }

    @Test fun extensionAndTypeShareOneExtensionCheck() {
        val spec = RemoteSearchSpec.parse("extension:mkv type:video")
        assertTrue(spec.matches(file("a.MKV")))
        assertFalse(spec.matches(file("a.mp4")))
        assertFalse(spec.matches(file("a.srt")))
        assertFalse(spec.matches(file("noextension")))
        // Folders pass the extension filter, as before, but not type:video.
        assertTrue(RemoteSearchSpec.parse("extension:mkv").matches(RemoteEntry("D", "/D", true, 0L, "")))
        assertFalse(spec.matches(RemoteEntry("D", "/D", true, 0L, "")))
    }

    @Test fun whitespaceCollapseAndOperatorRemovalUnchanged() {
        val spec = RemoteSearchSpec.parse("  hello   world  type:audio ")
        assertEquals("hello world", spec.terms)
        assertEquals("audio", spec.type)
        assertTrue(spec.matches(file("hello world.mp3")))
        assertFalse(spec.matches(file("hello world.mp4")))
    }
}
