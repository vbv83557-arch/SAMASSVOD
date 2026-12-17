package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanRunPolicyTest {

    @Test
    fun restoredActiveScanBecomesFailedNotPhantomActive() {
        val run = ScanRunPolicy.canonical(
            " https://list.example/ ", " full ", 1_000L, 0L, 12,
            " paused ", "", 0, 0, 0,
            now = 2_000L, restored = true
        )!!
        assertEquals("https://list.example", run.account)
        assertEquals("FULL", run.mode)
        assertEquals("Failed", run.status)
        assertEquals(1_000L, run.finished)
        assertFalse(run.isActive)
        assertTrue(run.error.isNotBlank())
        // The same row read back live stays active.
        val live = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 1_000L, 0L, 12,
            "Paused", "", 0, 0, 0, now = 2_000L
        )!!
        assertTrue(live.isActive)
    }

    @Test
    fun spellingsCountForSuccessfulIndexedScan() {
        val done = ScanRunPolicy.canonical(
            "https://list.example", " full ", 1_000L, 1_500L, 12,
            " completed ", "", 1, 2, 3, now = 2_000L, restored = true
        )!!
        assertTrue(done.isSuccessfulIndexed)
        val temp = ScanRunPolicy.canonical(
            "https://list.example", " temp ", 1_000L, 1_500L, 12,
            "Completed", "", 0, 0, 0, now = 2_000L, restored = true
        )!!
        assertFalse(temp.isSuccessfulIndexed)
        val unknown = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 1_000L, 1_500L, 12,
            "done-ish", "", 0, 0, 0, now = 2_000L, restored = true
        )!!
        assertEquals("Unknown", unknown.status)
        assertFalse(unknown.isSuccessfulIndexed)
    }

    @Test
    fun timesCountsAndErrorAreSanitised() {
        val run = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 9_999L, 500L, -3,
            "Failed", "token=<redacted> | boom", -1, -2, -3,
            requestsMade = -4, retries = 5,
            now = 2_000L, restored = true
        )!!
        assertEquals(2_000L, run.started)
        // Finished never precedes the (clamped) start.
        assertEquals(2_000L, run.finished)
        assertEquals(0, run.items)
        assertEquals(0, run.added)
        assertEquals(0, run.requestsMade)
        assertEquals(5, run.retries)
        assertFalse(run.error.contains("hunter2"))
        assertFalse(run.error.contains("|"))
        assertNull(
            ScanRunPolicy.canonical(
                " ", "FULL", 1L, 2L, 0, "Completed", "", 0, 0, 0, now = 2_000L
            )
        )
        assertNull(
            ScanRunPolicy.canonical(
                "https://list.example", " ", 1L, 2L, 0,
                "Completed", "", 0, 0, 0, now = 2_000L
            )
        )
    }

    @Test
    fun terminalWithoutFinishAndActiveWithFinishAreHonest() {
        val done = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 1_000L, 0L, 3,
            "Completed", "", 0, 0, 0, now = 2_000L, restored = true
        )!!
        assertEquals(1_000L, done.finished)
        val ended = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 1_000L, 1_500L, 3,
            "Running", "", 0, 0, 0, now = 2_000L
        )!!
        assertEquals("Interrupted", ended.status)
        assertFalse(ended.isActive)
    }

    @Test
    fun accountIdentityMatchesInventoryAndFavorites() {
        assertEquals(
            "https://list.example",
            ScanRunPolicy.canonicalAccount(" HTTPS://List.Example:443/ ")
        )
        assertEquals(
            "https://list.example:8443",
            ScanRunPolicy.canonicalAccount("https://list.example:8443/")
        )
    }
}
