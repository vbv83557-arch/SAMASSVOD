package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gap 30 (named extension after map 262's six): the boundary edges of
 * [ActivityLogPolicy.canonical], the single canonicalisation every
 * activity-log row passes on write, read, export and both restore paths.
 * The existing tests pin redaction of a signed URL, clamping a future /
 * negative / zero time, and dropping a blank row. These tests pin the
 * remaining behaviour, including the corrected negative-`now` edge: it
 * is treated as 0 ("unknown") and clamps the time to 0 instead of
 * making the clamp range empty and throwing (every current caller
 * passes System.currentTimeMillis(), so this needs a clock set before
 * the epoch to reach).
 */
class ActivityLogPolicyDeepTest {

    @Test
    fun timeBoundariesAtAndBeyondNow() {
        assertEquals(
            2_000L,
            ActivityLogPolicy.canonical("A", "d", 2_000L, now = 2_000L)!!.time
        )
        assertEquals(
            2_000L,
            ActivityLogPolicy.canonical("A", "d", 2_001L, now = 2_000L)!!.time
        )
        assertEquals(
            1L,
            ActivityLogPolicy.canonical("A", "d", 1L, now = 2_000L)!!.time
        )
        assertEquals(
            2_000L,
            ActivityLogPolicy.canonical("A", "d", Long.MAX_VALUE, now = 2_000L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", Long.MIN_VALUE, now = 2_000L)!!.time
        )
    }

    @Test
    fun zeroNowClampsEveryTimeToUnknown() {
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", 5_000L, now = 0L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", -5L, now = 0L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", 0L, now = 0L)!!.time
        )
    }

    @Test
    fun negativeNowClampsEveryTimeToUnknown() {
        // A negative `now` is treated as 0 instead of throwing.
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", 1_000L, now = -1L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", -5L, now = -1L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", 0L, now = -1L)!!.time
        )
        assertEquals(
            0L,
            ActivityLogPolicy.canonical("A", "d", Long.MAX_VALUE, now = Long.MIN_VALUE)!!.time
        )
        // The rest of canonicalisation is unchanged under a negative now.
        assertEquals(
            ActivityLogPolicy.Entry("SYNC", "done", 0L),
            ActivityLogPolicy.canonical(" SYNC ", " done ", 1_000L, now = -1L)
        )
    }

    @Test
    fun actionOnlyRowSurvivesAndEndsAreTrimmed() {
        assertEquals(
            ActivityLogPolicy.Entry("SYNC", "", 1_000L),
            ActivityLogPolicy.canonical("\t SYNC \r\n", "  ", 1_000L, now = 2_000L)
        )
        assertEquals(
            ActivityLogPolicy.Entry("", "detail", 1_000L),
            ActivityLogPolicy.canonical("", "\n detail \t", 1_000L, now = 2_000L)
        )
    }

    @Test
    fun internalWhitespaceIsPreservedVerbatim() {
        val entry = ActivityLogPolicy.canonical(
            "  a  b  ",
            " first\nsecond  line ",
            1_000L,
            now = 2_000L
        )!!
        assertEquals("a  b", entry.action)
        assertEquals("first\nsecond  line", entry.detail)
    }

    @Test
    fun secretOnlyDetailSurvivesRedactedInsteadOfDroppingTheRow() {
        // Redaction runs before the blank check, and the redacted form is
        // not blank, so the row is kept with the secret removed.
        val entry = ActivityLogPolicy.canonical(
            "",
            "token=abc123",
            1_000L,
            now = 2_000L
        )
        assertNotNull(entry)
        assertFalse(entry!!.detail.contains("abc123"))
        assertTrue(entry.detail.contains("[redacted]"))
    }

    @Test
    fun canonicalTripleIsTheDeduplicationIdentity() {
        // Restore/export deduplicate on the exact canonical triple, so
        // rows that differ only in padding collapse, while the same text
        // at a different time stays a distinct event.
        val padded = ActivityLogPolicy.canonical(" SYNC ", " done ", 1_000L, now = 2_000L)
        val plain = ActivityLogPolicy.canonical("SYNC", "done", 1_000L, now = 2_000L)
        val later = ActivityLogPolicy.canonical("SYNC", "done", 1_500L, now = 2_000L)
        assertEquals(plain, padded)
        assertNotEquals(plain, later)
    }
}
