package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishPluralTest {
    @Test
    fun singularOnlyForExactlyOne() {
        assertEquals("files", EnglishPlural.files(0))
        assertEquals("file", EnglishPlural.files(1))
        assertEquals("files", EnglishPlural.files(2))
        assertEquals("item", EnglishPlural.items(1))
        assertEquals("items", EnglishPlural.items(0))
        assertEquals("stale entry", EnglishPlural.staleEntries(1))
        assertEquals("stale entries", EnglishPlural.staleEntries(3))
    }

    @Test
    fun scanMessagesUseSingularForOneFileAndOneStaleEntry() {
        val success = LocalScanResultPresenter.present(
            LocalScanResult(count = 1, staleEntriesRemoved = 1),
            arabic = false
        )
        assertEquals("Scan completed successfully: 1 file; removed 1 stale entry", success.message)

        val cancelled = LocalScanResultPresenter.present(
            LocalScanResult(count = 1, cancelled = true),
            arabic = false
        )
        assertEquals("Scan cancelled after 1 file", cancelled.message)

        val partial = LocalScanResultPresenter.present(
            LocalScanResult(count = 1, unreadableCount = 1),
            arabic = false
        )
        assertTrue(partial.message.contains("1 file;"))
        assertTrue(partial.message.contains("for 1 file"))
    }

    @Test
    fun scanMessagesKeepPluralForZeroAndMany() {
        val success = LocalScanResultPresenter.present(
            LocalScanResult(count = 0, staleEntriesRemoved = 0),
            arabic = false
        )
        assertEquals("Scan completed successfully: 0 files; no stale entries to remove", success.message)
    }
}
