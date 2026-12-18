package com.samavod.vod

import java.time.Instant
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Item 15 gap 33: deep edges of [StrictIsoModified] beyond the common
 * shapes in StrictIsoModifiedTest — leap-century rules, fraction
 * truncation at every width, offset extremes, epoch crossing in both
 * directions, and the exact rejection boundary that hands unusual
 * shapes back to the original parsers.
 */
class StrictIsoModifiedDeepTest {

    @Test
    fun agreesWithOriginalParsersOnAcceptedShapes() {
        val accepted = listOf(
            "1970-01-01T00:00:00Z",
            "1969-12-31T23:59:59.999Z",
            "2024-02-29T12:34:56.789+03:00",
            "2023-06-15T08:00:00-05:30",
            "0001-01-01T00:00:00Z",
            "9999-12-31T23:59:59.999Z",
            "2023-01-01T00:00:00+18:00",
            "2023-01-01T00:00:00-18:00",
            "2023-01-01T00:00:00.1Z",
            "2023-01-01T00:00:00.123456789Z"
        )
        for (raw in accepted) {
            val expected = try {
                Instant.parse(raw).toEpochMilli()
            } catch (e: Exception) {
                OffsetDateTime.parse(raw).toInstant().toEpochMilli()
            }
            assertEquals(raw, expected, StrictIsoModified.parseMillisOrNull(raw))
        }
    }

    @Test
    fun leapYearCenturyRulesAndMonthLengths() {
        // Divisible by 400 leaps; divisible by 100 alone does not.
        assertEquals(951_782_400_000L, StrictIsoModified.parseMillisOrNull("2000-02-29T00:00:00Z"))
        assertEquals(13_574_563_200_000L, StrictIsoModified.parseMillisOrNull("2400-02-29T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("1900-02-29T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2100-02-29T00:00:00Z"))
        // Year 0000 is a proleptic leap year, 366 days before year 0001.
        assertEquals(-62_167_219_200_000L, StrictIsoModified.parseMillisOrNull("0000-01-01T00:00:00Z"))
        assertEquals(
            -62_167_219_200_000L + 59L * 86_400_000L,
            StrictIsoModified.parseMillisOrNull("0000-02-29T00:00:00Z")
        )
        // 30-day months reject the 31st; 31-day months accept it.
        for (month in listOf("04", "06", "09", "11")) {
            assertNull(StrictIsoModified.parseMillisOrNull("2023-$month-31T00:00:00Z"))
        }
        for (month in listOf("01", "03", "05", "07", "08", "10", "12")) {
            assertEquals(
                "2023-$month-31",
                Instant.parse("2023-$month-31T00:00:00Z").toEpochMilli(),
                StrictIsoModified.parseMillisOrNull("2023-$month-31T00:00:00Z")
            )
        }
        assertNull(StrictIsoModified.parseMillisOrNull("2023-00-10T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-00T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-32T00:00:00Z"))
    }

    @Test
    fun fractionTruncatesToMillisAtEveryWidth() {
        val base = 1_672_531_200_000L // 2023-01-01T00:00:00Z
        assertEquals(base + 100L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.1Z"))
        assertEquals(base + 120L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.12Z"))
        assertEquals(base + 123L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.1239Z"))
        assertEquals(base, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.000000001Z"))
        assertEquals(base + 999L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.999999999Z"))
        assertEquals(base, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.000Z"))
        // Truncation, never rounding up into the next second.
        assertEquals(base + 999L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00.9999+00:00"))
    }

    @Test
    fun offsetExtremesAndEpochCrossing() {
        assertEquals(1_672_466_400_000L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00+18:00"))
        assertEquals(1_672_596_000_000L, StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00-18:00"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00+19:00"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00-18:01"))
        assertNull(StrictIsoModified.parseMillisOrNull("2023-01-01T00:00:00+03:60"))
        // Offsets carry the instant across the epoch in both directions.
        assertEquals(-1_800_000L, StrictIsoModified.parseMillisOrNull("1970-01-01T00:30:00+01:00"))
        assertEquals(1_800_000L, StrictIsoModified.parseMillisOrNull("1969-12-31T23:30:00-01:00"))
        assertEquals(0L, StrictIsoModified.parseMillisOrNull("1970-01-01T03:00:00+03:00"))
        assertEquals(-1_000L, StrictIsoModified.parseMillisOrNull("1969-12-31T23:59:59.000Z"))
        assertEquals(
            253_402_300_799_999L,
            StrictIsoModified.parseMillisOrNull("9999-12-31T23:59:59.999Z")
        )
    }

    @Test
    fun rejectionBoundaryHandsBackToFallback() {
        val rejected = listOf(
            "2023-01-01t00:00:00Z", // lowercase separator
            "2023-01-01T00:00:00z", // lowercase zone
            "2023-01-01 00:00:00Z", // space separator
            "2023/01/01T00:00:00Z",
            "2023-01-01T00:00:00+03", // hour-only offset
            "2023-01-01T00:00:00+0300", // offset without colon
            "2023-01-01T00:00:00+03:0",
            "2023-01-01T00:00:00,5Z", // comma fraction
            "2023-01-01T00:00:00.Z", // empty fraction
            "2023-01-01T00:00:00Zz", // trailing junk
            "2023-01-01T00:00:00+03:00 ", // trailing space
            " 2023-01-01T00:00:00Z", // leading space
            "10000-01-01T00:00:00Z", // five-digit year
            "+2023-01-01T00:00:00Z", // signed year
            "2023-01-01T00:60:00Z",
            "2023-01-01T23:59:60Z", // leap second stays with fallback
            "٢٠٢٣-01-01T00:00:00Z", // non-ASCII digits
            "2023-01-01T00:00:00", // no zone
            "2023-01-01T00:00Z", // no seconds
            ""
        )
        for (raw in rejected) {
            assertNull(raw, StrictIsoModified.parseMillisOrNull(raw))
        }
    }
}
