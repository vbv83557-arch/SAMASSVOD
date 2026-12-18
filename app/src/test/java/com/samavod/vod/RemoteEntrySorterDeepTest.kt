package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Item 15 gap 36: deep edges of [RemoteEntrySorter] beyond the common
 * shapes in RemoteEntrySorterTest — the exact modified-value parse
 * boundary, extension corners in type order, unknown sort keys,
 * direction-proof tie-breaks, and folder grouping under descending.
 * Behaviour is documented as-is.
 */
class RemoteEntrySorterDeepTest {
    private fun entry(
        name: String,
        dir: Boolean = false,
        size: Long = 0,
        modified: String = "",
        path: String = "/$name"
    ) = RemoteEntry(name, path, dir, size, modified)

    @Test fun modifiedMillisAcceptsEpochOffsetAndDateOnlyShapes() {
        // Bare numbers are epoch millis as-is, sign included; a seconds
        // value is not rescaled, it lands in January 1970.
        assertEquals(1_764_934_800_000L, RemoteEntrySorter.modifiedMillis("1764934800000"))
        assertEquals(1_764_934_800L, RemoteEntrySorter.modifiedMillis("1764934800"))
        assertEquals(-1L, RemoteEntrySorter.modifiedMillis("-1"))
        assertEquals(123L, RemoteEntrySorter.modifiedMillis("+123"))
        // Offset forms resolve to the same instant as their Z spelling.
        assertEquals(
            RemoteEntrySorter.modifiedMillis("2026-12-05T07:00:00Z"),
            RemoteEntrySorter.modifiedMillis("2026-12-05T10:00:00+03:00")
        )
        // A bare date is midnight UTC that day.
        assertEquals(1_796_428_800_000L, RemoteEntrySorter.modifiedMillis("2026-12-05"))
    }

    @Test fun modifiedMillisRejectsDecimalsAndImpossibleDates() {
        assertNull(RemoteEntrySorter.modifiedMillis(""))
        assertNull(RemoteEntrySorter.modifiedMillis("   "))
        assertNull(RemoteEntrySorter.modifiedMillis("1764934800000.5"))
        assertNull(RemoteEntrySorter.modifiedMillis("2026-13-05T10:00:00Z"))
        assertNull(RemoteEntrySorter.modifiedMillis("2026-02-30"))
        assertNull(RemoteEntrySorter.modifiedMillis("05/12/2026"))
        // Documented as-is: trailing junk after a valid date prefix is
        // ignored by the date-only fallback, which reads ten characters.
        assertEquals(
            1_796_428_800_000L,
            RemoteEntrySorter.modifiedMillis("2026-12-05garbage")
        )
    }

    @Test fun typeOrderHandlesExtensionCorners() {
        val input = listOf(
            entry("b.MKV"),
            entry("noext"),
            entry("a.tar.gz"),
            entry(".hidden"),
            entry("trailing."),
            entry("c.mkv")
        )
        // Empty type (no dot, or a trailing dot) sorts first, then the
        // last-dot extension case-insensitively: gz, hidden, mkv.
        // Equal types fall back to name order in both directions.
        assertEquals(
            listOf("noext", "trailing.", "a.tar.gz", ".hidden", "b.MKV", "c.mkv"),
            RemoteEntrySorter.sort(input, "type", false).map { it.name }
        )
        assertEquals(
            listOf("b.MKV", "c.mkv", ".hidden", "a.tar.gz", "noext", "trailing."),
            RemoteEntrySorter.sort(input, "type", true).map { it.name }
        )
    }

    @Test fun unknownSortKeysFallBackToNameOrder() {
        val input = listOf(entry("b.mp4", size = 1), entry("a.mp4", size = 99))
        // Only the exact lowercase keys select a mode; anything else,
        // including an upper-case spelling, is name order.
        for (key in listOf("", "name", "DATE", "Size", "modified")) {
            assertEquals(
                listOf("a.mp4", "b.mp4"),
                RemoteEntrySorter.sort(input, key, false).map { it.name }
            )
        }
        assertEquals(
            listOf("b.mp4", "a.mp4"),
            RemoteEntrySorter.sort(input, "unknown", true).map { it.name }
        )
    }

    @Test fun tieBreaksAndFolderGroupingSurviveDescending() {
        // Same name and size: the path tie-break stays ascending even
        // when the primary direction is descending.
        val tied = listOf(
            entry("same.mp4", size = 5, path = "/z/same.mp4"),
            entry("same.mp4", size = 5, path = "/a/same.mp4")
        )
        assertEquals(
            listOf("/a/same.mp4", "/z/same.mp4"),
            RemoteEntrySorter.sort(tied, "size", true).map { it.path }
        )
        // Folders stay grouped first under descending size too; only
        // the order inside each group flips.
        val mixed = listOf(
            entry("small-dir", dir = true, size = 1),
            entry("big-file", size = 100),
            entry("big-dir", dir = true, size = 50),
            entry("small-file", size = 2)
        )
        assertEquals(
            listOf("big-dir", "small-dir", "big-file", "small-file"),
            RemoteEntrySorter.sort(mixed, "size", true).map { it.name }
        )
        // Empty and single-entry listings pass through untouched.
        assertEquals(emptyList<RemoteEntry>(), RemoteEntrySorter.sort(emptyList(), "date", true))
        assertEquals(
            listOf("only"),
            RemoteEntrySorter.sort(listOf(entry("only")), "type", true).map { it.name }
        )
    }
}
