package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 31 (extension beyond the six gaps named in map 262):
 * deep edges of ScanRunPolicy.canonical. The base test covers the
 * restored-phantom, spelling, sanitising and terminal/active honesty
 * paths; this pins the remaining branches: restored active rows that
 * already carry a finish time and an error, status whitespace/case
 * collapse, unknown/cancelled finish defaults, count floors at
 * Int.MIN_VALUE, a finish recorded before the start, and the raw
 * Run predicates, which only understand canonical spellings.
 *
 * Documented, not fixed here: a negative `now` makes
 * started.coerceIn(0L, now) throw IllegalArgumentException instead
 * of clamping, the same shape ActivityLogPolicy.canonical had.
 * Live restore on a device stays NOT_RUN.
 */
class ScanRunPolicyDeepTest {

    private fun run(
        status: String,
        started: Long = 1_000L,
        finished: Long = 1_500L,
        error: String = "",
        mode: String = "FULL",
        now: Long = 2_000L,
        restored: Boolean = false
    ) = ScanRunPolicy.canonical(
        "https://list.example", mode, started, finished, 3,
        status, error, 0, 0, 0, now = now, restored = restored
    )!!

    @Test
    fun negativeNowThrowsInsteadOfClamping() {
        // Documented bug, pinned as-is: the clamp range [0, now] is
        // empty for a negative now, so canonical() throws rather
        // than treating the times as unknown.
        assertThrows(IllegalArgumentException::class.java) {
            run("Completed", now = -1L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            run("Completed", now = Long.MIN_VALUE)
        }
        // now = 0 is the smallest working value: everything clamps to 0.
        val atZero = run("Completed", started = 1_000L, finished = 1_500L, now = 0L)
        assertEquals(0L, atZero.started)
        assertEquals(0L, atZero.finished)
    }

    @Test
    fun restoredActiveWithFinishAndErrorKeepsBoth() {
        val restored = run(
            "Running", finished = 1_500L, error = "boom|pipe", restored = true
        )
        assertEquals("Failed", restored.status)
        // A recorded finish time is kept, not overwritten with the start.
        assertEquals(1_500L, restored.finished)
        // A recorded error is kept (pipe neutralised), not replaced
        // by the synthetic restored-from-backup message.
        assertEquals("boom/pipe", restored.error)
        assertFalse(restored.isActive)
    }

    @Test
    fun restoredInterruptedAlsoBecomesFailedButLiveInterruptedStaysActive() {
        val restored = run("Interrupted", finished = 0L, restored = true)
        assertEquals("Failed", restored.status)
        assertEquals(1_000L, restored.finished)
        assertTrue(restored.error.isNotBlank())

        // The same status read back live with no finish is still active.
        val live = run("Interrupted", finished = 0L)
        assertEquals("Interrupted", live.status)
        assertEquals(0L, live.finished)
        assertTrue(live.isActive)
    }

    @Test
    fun statusSpellingsCollapseWhitespaceAndCase() {
        assertEquals("Completed With Errors", ScanRunPolicy.canonicalStatus("completed\t with\n  errors"))
        assertEquals("Completed With Errors", ScanRunPolicy.canonicalStatus("COMPLETED WITH ERRORS"))
        assertEquals("Cancelled", ScanRunPolicy.canonicalStatus(" cancelled "))
        assertEquals("Running", ScanRunPolicy.canonicalStatus("RUNNING"))
        // No separator, blank, and near-misses stay Unknown, never upgraded.
        assertEquals("Unknown", ScanRunPolicy.canonicalStatus("CompletedWithErrors"))
        assertEquals("Unknown", ScanRunPolicy.canonicalStatus(""))
        assertEquals("Unknown", ScanRunPolicy.canonicalStatus("   "))
        assertEquals("Unknown", ScanRunPolicy.canonicalStatus("Complete"))
    }

    @Test
    fun unknownAndCancelledWithoutFinishDefaultToStart() {
        val unknown = run("done-ish", finished = 0L, restored = true)
        assertEquals("Unknown", unknown.status)
        assertEquals(1_000L, unknown.finished)
        assertFalse(unknown.isActive)
        assertFalse(unknown.isSuccessfulIndexed)

        val cancelled = run("Cancelled", finished = 0L, restored = true)
        assertEquals("Cancelled", cancelled.status)
        assertEquals(1_000L, cancelled.finished)
        assertFalse(cancelled.isActive)
    }

    @Test
    fun countsFloorAtZeroIncludingMinValue() {
        val floored = ScanRunPolicy.canonical(
            "https://list.example", "FULL", 1_000L, 1_500L, Int.MIN_VALUE,
            "Failed", "", Int.MIN_VALUE, -1, Int.MIN_VALUE,
            requestsMade = Int.MIN_VALUE, foldersSkipped = -2,
            requestsAvoided = Int.MIN_VALUE, retries = -3,
            now = 2_000L, restored = true
        )!!
        assertEquals(0, floored.items)
        assertEquals(0, floored.added)
        assertEquals(0, floored.modified)
        assertEquals(0, floored.deleted)
        assertEquals(0, floored.requestsMade)
        assertEquals(0, floored.foldersSkipped)
        assertEquals(0, floored.requestsAvoided)
        assertEquals(0, floored.retries)
    }

    @Test
    fun finishBeforeStartIsRaisedAndTurnsLiveActiveIntoInterrupted() {
        // finished (500) precedes started (1000): raised to the start,
        // and a live active status with a finish reads as Interrupted.
        val ended = run("Running", started = 1_000L, finished = 500L)
        assertEquals(1_000L, ended.finished)
        assertEquals("Interrupted", ended.status)
        assertFalse(ended.isActive)

        // finished = 0 stays unknown for a live active row.
        val active = run("Running", started = 1_000L, finished = 0L)
        assertEquals(0L, active.finished)
        assertTrue(active.isActive)

        // Terminal with both times unknown stays 0/0.
        val unknownTimes = run("Completed", started = 0L, finished = 0L)
        assertEquals(0L, unknownTimes.started)
        assertEquals(0L, unknownTimes.finished)
    }

    @Test
    fun blankModeVariantsAreRejectedAndModeUppercases() {
        assertNull(
            ScanRunPolicy.canonical(
                "https://list.example", "\t\n", 1L, 2L, 0,
                "Completed", "", 0, 0, 0, now = 2_000L
            )
        )
        assertEquals("TEMP", ScanRunPolicy.canonicalMode(" temp "))
        assertEquals("FULL", ScanRunPolicy.canonicalMode("full"))
        assertEquals("", ScanRunPolicy.canonicalMode("  "))
    }

    @Test
    fun errorIsRedactedTrimmedAndPipeNeutralised() {
        val error = ScanRunPolicy.canonicalError("token=hunter2|tail")
        assertFalse(error.contains("hunter2"))
        assertFalse(error.contains("|"))
        assertEquals("plain error", ScanRunPolicy.canonicalError("  plain error  "))
        assertEquals("", ScanRunPolicy.canonicalError("   "))
    }

    @Test
    fun rawRunPredicatesOnlyUnderstandCanonicalSpellings() {
        fun raw(mode: String, status: String, finished: Long) = ScanRunPolicy.Run(
            account = "https://list.example", mode = mode,
            started = 1_000L, finished = finished, items = 0,
            status = status, error = "", added = 0, modified = 0, deleted = 0
        )
        assertTrue(raw("FULL", "Completed", 1_500L).isSuccessfulIndexed)
        assertFalse(raw("TEMP", "Completed", 1_500L).isSuccessfulIndexed)
        // Documented: a raw lowercase "temp" is not recognised as
        // temporary, and a raw lowercase "completed" is not a success.
        // canonical() is what guarantees the spellings these read.
        assertTrue(raw("temp", "Completed", 1_500L).isSuccessfulIndexed)
        assertFalse(raw("FULL", "completed", 1_500L).isSuccessfulIndexed)
        assertTrue(raw("FULL", "Running", 0L).isActive)
        assertFalse(raw("FULL", "Running", 1L).isActive)
        assertFalse(raw("FULL", "running", 0L).isActive)
    }
}
