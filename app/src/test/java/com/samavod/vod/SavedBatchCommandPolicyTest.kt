package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedBatchCommandPolicyTest {

    private fun command(
        name: String = "Movies",
        mode: Int = 0,
        first: String = "2026 - ",
        second: String = ""
    ) = SavedBatchCommand(1L, name, mode, first, second)

    @Test
    fun editorFormsSurviveAndStaleSecondClears() {
        val prefix = SavedBatchCommandPolicy.canonical(
            command(name = "  Movies ", second = "stale")
        )
        assertEquals("Movies", prefix.name)
        // A prefix may legitimately end with a space.
        assertEquals("2026 - ", prefix.first)
        assertEquals("", prefix.second)
        val replace = SavedBatchCommandPolicy.canonical(
            command(mode = 2, first = "S01", second = "Season 1")
        )
        assertEquals(2, replace.mode)
        assertEquals("Season 1", replace.second)
    }

    @Test
    fun unknownModeOrBlankPatternFailsInertNotNumberingOrInserting() {
        // Mode 99 used to fall into the numbering else-branch; a blank
        // find text would insert the replacement between characters.
        for (bad in listOf(
            command(mode = 99, first = "S01E", second = "1"),
            command(mode = -1, first = "S01E", second = "1"),
            command(mode = 2, first = "  ", second = "X"),
            command(mode = 3, first = "", second = "1")
        )) {
            val c = SavedBatchCommandPolicy.canonical(bad)
            assertEquals(0, c.mode)
            assertEquals("", c.first)
            assertEquals("", c.second)
        }
    }

    @Test
    fun numberingStartParsesAndClamps() {
        fun start(raw: String) = SavedBatchCommandPolicy.canonical(
            command(mode = 3, first = "S01E", second = raw)
        ).second
        assertEquals("7", start(" 007 "))
        assertEquals("1", start("abc"))
        assertEquals("1", start(""))
        assertEquals("0", start("-5"))
        assertEquals(
            SavedBatchCommandPolicy.MAX_NUMBERING_START.toString(),
            start(Int.MAX_VALUE.toString())
        )
    }

    @Test
    fun uniqueRestoredNameSuffixesFoldedCollisionsAndBlankFallback() {
        val taken = mutableSetOf<String>()
        assertEquals(
            "أفلام",
            SavedBatchCommandPolicy.uniqueRestoredName("  أفلام ", taken, arabic = true)
        )
        assertEquals(
            "افلام 2",
            SavedBatchCommandPolicy.uniqueRestoredName("افلام", taken, arabic = true)
        )
        assertEquals(
            "أمر مستعاد",
            SavedBatchCommandPolicy.uniqueRestoredName("  ", taken, arabic = true)
        )
        assertEquals(
            "أمر مستعاد 2",
            SavedBatchCommandPolicy.uniqueRestoredName("", taken, arabic = true)
        )
        val english = mutableSetOf<String>()
        assertEquals(
            "Restored command",
            SavedBatchCommandPolicy.uniqueRestoredName("", english)
        )
    }
}
