package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class LogEntryFilterTest {
    private val entries = listOf(
        "[API] GET /",
        "[Error] Request failed",
        "[Warning] Slow response",
        "[Operation] Backup completed",
        "[Connection] Offline"
    )

    @Test
    fun allCategoryWithEmptyQueryReturnsEveryEntryInOriginalOrder() {
        assertEquals(entries, LogEntryFilter.filter(entries, "all", ""))
    }

    @Test
    fun categoryAndQueryMatchingAreCaseInsensitiveSubstringChecks() {
        assertEquals(
            listOf("[Error] Request failed"),
            LogEntryFilter.filter(entries, "error", "FAILED")
        )
    }

    @Test
    fun categoryFilterAndQueryMustBothMatch() {
        assertEquals(
            emptyList<String>(),
            LogEntryFilter.filter(entries, "API", "backup")
        )
    }

    @Test
    fun allCategoryStillAppliesTheSearchQuery() {
        assertEquals(
            listOf("[Warning] Slow response"),
            LogEntryFilter.filter(entries, "all", "SLOW")
        )
    }

    @Test
    fun unmatchedCategoryReturnsNoEntries() {
        assertEquals(emptyList<String>(), LogEntryFilter.filter(entries, "missing", ""))
    }
}
