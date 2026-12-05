package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardScanSummaryTest {
    @Test
    fun parsesStartedAtSeparatelyFromItemCount() {
        val summary = DashboardScanSummary.parse("FULL|1735689600000|42|Completed|")

        assertEquals(1735689600000L, summary?.startedAt)
        assertEquals(42, summary?.itemCount)
        assertEquals("Completed", summary?.status)
    }

    @Test
    fun missingOrInvalidStartedAtDoesNotProduceAScanDate() {
        assertNull(DashboardScanSummary.parse(null))
        assertNull(DashboardScanSummary.parse("FULL|not-a-timestamp|42|Completed|"))
        assertNull(DashboardScanSummary.parse("FULL|0|42|Completed|"))
    }

    @Test
    fun malformedItemCountDefaultsToZeroWithoutChangingTheTimestamp() {
        val summary = DashboardScanSummary.parse("FULL|1735689600000|unknown|Completed|")

        assertEquals(1735689600000L, summary?.startedAt)
        assertEquals(0, summary?.itemCount)
    }
}
