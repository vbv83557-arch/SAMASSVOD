package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 3 task 5 (risk 8-2): onTimeout hardening — Paused must win every write race. */
class FgsTimeoutPolicyTest {
    @Test fun pausedWinsOverSuccessFailureAndCancel() {
        assertTrue(FgsTimeoutPolicy.pausedWins("Paused"))
        assertEquals("Paused", FgsTimeoutPolicy.finalStatus("Paused", null, false))
        assertEquals("Paused", FgsTimeoutPolicy.finalStatus("Paused", IllegalStateException("boom"), false))
        assertEquals("Paused", FgsTimeoutPolicy.finalStatus("Paused", InterruptedException(), true))
    }

    @Test fun scanPausedExceptionIsPausedEvenBeforePersistedStatus() {
        // Maher review (channel 77): ScanPausedException extends InterruptedException;
        // it must never be written as Cancelled when Paused is not persisted yet.
        assertEquals("Paused", FgsTimeoutPolicy.finalStatus("Running", ScanPausedException(), false))
        assertEquals("Paused", FgsTimeoutPolicy.finalStatus(null, ScanPausedException(), true))
    }

    @Test fun withoutPausedTerminalStatusIsUnchanged() {
        assertFalse(FgsTimeoutPolicy.pausedWins("Running"))
        assertFalse(FgsTimeoutPolicy.pausedWins(null))
        assertEquals("Completed", FgsTimeoutPolicy.finalStatus("Running", null, false))
        assertEquals("Cancelled", FgsTimeoutPolicy.finalStatus("Running", InterruptedException(), false))
        assertEquals("Cancelled", FgsTimeoutPolicy.finalStatus(null, IllegalStateException("x"), true))
        assertEquals("Failed", FgsTimeoutPolicy.finalStatus("Running", IllegalStateException("boom"), false))
    }

    @Test fun timeoutMarksResumableScanWhenRunNotPublishedYet() {
        assertEquals(7L, FgsTimeoutPolicy.timeoutRunId(7L, 9L))
        assertEquals(9L, FgsTimeoutPolicy.timeoutRunId(0L, 9L))
        assertEquals(0L, FgsTimeoutPolicy.timeoutRunId(0L, null))
    }
}
