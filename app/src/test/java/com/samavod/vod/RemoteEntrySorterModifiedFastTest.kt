package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteEntrySorterModifiedFastTest {

    @Test
    fun modifiedMillisKeepsEpochAsIsAndParsesIsoFast() {
        // Sorter semantics differ from analytics: numeric values are millis as-is.
        assertEquals(1_700_000_000L, RemoteEntrySorter.modifiedMillis("1700000000"))
        assertEquals(1_700_000_000_000L, RemoteEntrySorter.modifiedMillis("2023-11-14T22:13:20Z"))
        assertEquals(
            1_699_989_200_123L,
            RemoteEntrySorter.modifiedMillis("2023-11-14T22:13:20.123456789+03:00")
        )
    }

    @Test
    fun modifiedMillisKeepsFallbackSemantics() {
        // Offset-with-seconds is outside the fast subset and still parses.
        assertEquals(1_672_520_370_000L, RemoteEntrySorter.modifiedMillis("2023-01-01T00:00:00+03:00:30"))
        // Date-only fallback is UTC start of day in the sorter.
        assertEquals(1_672_531_200_000L, RemoteEntrySorter.modifiedMillis("2023-01-01"))
        assertNull(RemoteEntrySorter.modifiedMillis("not-a-date"))
    }

    @Test
    fun dateSortOrdersByParsedModified() {
        val entries = listOf(
            RemoteEntry("newer.mkv", "/newer.mkv", false, 1L, "2023-11-14T22:13:20Z"),
            RemoteEntry("older.mkv", "/older.mkv", false, 1L, "2023-11-14T22:13:20+03:00"),
            RemoteEntry("unknown.mkv", "/unknown.mkv", false, 1L, "not-a-date")
        )
        val sorted = RemoteEntrySorter.sort(entries, "date", descending = false)
        assertEquals(listOf("older.mkv", "newer.mkv", "unknown.mkv"), sorted.map { it.name })
    }
}
