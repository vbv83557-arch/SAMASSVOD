package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StrictIsoModifiedTest {

    @Test
    fun parsesCommonOpenListShapesArithmetically() {
        assertEquals(1_700_000_000_000L, StrictIsoModified.parseMillisOrNull("2023-11-14T22:13:20Z"))
        // Fraction truncated to millis, offset subtracted.
        assertEquals(
            1_699_989_200_123L,
            StrictIsoModified.parseMillisOrNull("2023-11-14T22:13:20.123456789+03:00")
        )
        assertEquals(-1L, StrictIsoModified.parseMillisOrNull("1969-12-31T23:59:59.999Z"))
        assertEquals(1_709_164_800_000L, StrictIsoModified.parseMillisOrNull("2024-02-29T00:00:00Z"))
        assertEquals(-62_135_596_800_000L, StrictIsoModified.parseMillisOrNull("0001-01-01T00:00:00Z"))
    }

    @Test
    fun rejectsAnythingOutsideTheStrictSubsetForFallback() {
        // Invalid values the original parsers also reject.
        assertNull(StrictIsoModified.parseMillisOrNull("2023-02-29T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-13-01T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T24:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:60Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00+18:01"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.1234567890Z"))
        // Valid-but-unusual shapes stay with the original parsers.
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00+03:00:30"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01"))
        assertNull(StrictIsoModified.parseMillisOrNull("not-a-date"))
    }

    @Test
    fun analyticsParseModifiedKeepsEpochAndFallbackSemantics() {
        assertEquals(1_700_000_000_000L, AnalyticsDashboardBuilder.parseModified("1700000000"))
        assertEquals(1_700_000_000_000L, AnalyticsDashboardBuilder.parseModified("2023-11-14T22:13:20Z"))
        // Offset-with-seconds is outside the fast subset and still parses.
        assertEquals(
            1_672_520_370_000L,
            AnalyticsDashboardBuilder.parseModified("2023-01-01T00:00:00+03:00:30")
        )
        assertNull(AnalyticsDashboardBuilder.parseModified("2023-02-29T00:00:00Z"))
        assertNull(AnalyticsDashboardBuilder.parseModified(null))
        assertNull(AnalyticsDashboardBuilder.parseModified("  "))
    }
}
