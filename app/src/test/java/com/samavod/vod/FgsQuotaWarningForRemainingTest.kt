package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/** P0-04: warning level from an already-computed remaining value. */
class FgsQuotaWarningForRemainingTest {
    private val minute = 60_000L

    @Test fun thresholdsMatchWarningBoundaries() {
        val counter = FgsQuotaCounter()
        assertEquals(FgsQuotaCounter.Warning.NONE, counter.warningForRemaining(61 * minute))
        assertEquals(FgsQuotaCounter.Warning.WARN, counter.warningForRemaining(60 * minute))
        assertEquals(FgsQuotaCounter.Warning.WARN, counter.warningForRemaining(31 * minute))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warningForRemaining(30 * minute))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warningForRemaining(0L))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warningForRemaining(-1L))
    }

    @Test fun agreesWithWarningForSameInstant() {
        val hour = 60L * minute
        val now = 100L * 24 * hour
        val counter = FgsQuotaCounter()
        counter.record(now - 5 * hour, now)
        assertEquals(
            counter.warning(now),
            counter.warningForRemaining(counter.remainingMs(now))
        )
        assertEquals(FgsQuotaCounter.Warning.WARN, counter.warningForRemaining(counter.remainingMs(now)))
    }
}
