package com.samavod.vod

import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Item 15 gap 35: deep edges of [AppDateFormatter] beyond the common
 * shapes in AppDateFormatterTest — the exact relative-unit boundaries,
 * the Arabic 10/11 counted-noun switch in every unit, future forms,
 * the 30-day ISO fallback on both sides, and time-zone crossing.
 * Behaviour is documented as-is.
 */
class AppDateFormatterDeepTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    // 2026-12-16T10:30:00Z
    private val moment = 1_797_417_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    private fun ar(atMillis: Long) = AppDateFormatter.format(
        atMillis, DateFormatPreference.RELATIVE, true, moment, Locale("ar"), utc
    )

    private fun en(atMillis: Long) = AppDateFormatter.format(
        atMillis, DateFormatPreference.RELATIVE, false, moment, Locale.US, utc
    )

    @Test fun relativeUnitBoundariesAreExactAndTruncate() {
        // Just under a minute is "now" in both directions; exactly one
        // minute flips to the counted form.
        assertEquals("الآن", ar(moment - (minute - 1)))
        assertEquals("just now", en(moment + (minute - 1)))
        assertEquals("قبل دقيقة", ar(moment - minute))
        // 59m59s truncates to 59 minutes, never rounds up to an hour.
        assertEquals("59 minutes ago", en(moment - (59 * minute + 59_999L)))
        assertEquals("1 hour ago", en(moment - hour))
        // 23h59m stays in hours; exactly 24h flips to days.
        assertEquals("23 hours ago", en(moment - (23 * hour + 59 * minute)))
        assertEquals("1 day ago", en(moment - day))
        // 29d23h is still relative; exactly 30 days falls back to ISO.
        assertEquals("29 days ago", en(moment - (29 * day + 23 * hour)))
        assertEquals("2026-11-16", en(moment - 30 * day))
    }

    @Test fun arabicCountedNounSwitchesAtElevenInEveryUnit() {
        // 3..10 take the plural, 11+ the accusative singular, per unit.
        assertEquals("قبل 10 دقائق", ar(moment - 10 * minute))
        assertEquals("قبل 11 دقيقة", ar(moment - 11 * minute))
        assertEquals("قبل 10 ساعات", ar(moment - 10 * hour))
        assertEquals("قبل 11 ساعة", ar(moment - 11 * hour))
        assertEquals("قبل 10 أيام", ar(moment - 10 * day))
        assertEquals("قبل 11 يومًا", ar(moment - 11 * day))
        // The largest relative day count still uses the accusative.
        assertEquals("قبل 29 يومًا", ar(moment - 29 * day))
    }

    @Test fun futureFormsMirrorPastInBothLanguages() {
        assertEquals("بعد دقيقتين", ar(moment + 2 * minute))
        assertEquals("بعد 5 دقائق", ar(moment + 5 * minute))
        assertEquals("بعد ساعتين", ar(moment + 2 * hour))
        assertEquals("بعد 3 أيام", ar(moment + 3 * day))
        assertEquals("in 1 minute", en(moment + minute))
        assertEquals("in 2 minutes", en(moment + 2 * minute))
        assertEquals("in 1 day", en(moment + day))
        assertEquals("in 29 days", en(moment + 29 * day))
        // The 30-day fallback applies to the future side too.
        assertEquals("2027-01-15", en(moment + 30 * day))
        assertEquals("2027-01-15", ar(moment + 30 * day))
    }

    @Test fun isoAndFallbackRespectTheGivenTimeZone() {
        val plusThree = TimeZone.getTimeZone("GMT+03:00")
        val minusFive = TimeZone.getTimeZone("GMT-05:00")
        assertEquals(
            "2026-12-16 13:30",
            AppDateFormatter.format(moment, DateFormatPreference.ISO, false, moment, Locale.US, plusThree)
        )
        assertEquals(
            "2026-12-16 05:30",
            AppDateFormatter.format(moment, DateFormatPreference.ISO, false, moment, Locale.US, minusFive)
        )
        // 00:30 UTC on the 16th is still the 15th at GMT-05:00, in both
        // the ISO form and the relative fallback date.
        val early = moment - 10 * hour
        assertEquals(
            "2026-12-15 19:30",
            AppDateFormatter.format(early, DateFormatPreference.ISO, false, moment, Locale.US, minusFive)
        )
        assertEquals(
            "2026-11-15",
            AppDateFormatter.format(
                early - 30 * day, DateFormatPreference.RELATIVE, false, moment, Locale.US, minusFive
            )
        )
    }

    @Test fun nonPositiveMillisStayEmptyForEveryPreference() {
        for (preference in DateFormatPreference.values()) {
            assertEquals(
                "",
                AppDateFormatter.format(0L, preference, true, moment, Locale("ar"), utc)
            )
            assertEquals(
                "",
                AppDateFormatter.format(-86_400_000L, preference, false, moment, Locale.US, utc)
            )
        }
        // The smallest positive instant is a real (1970) date, not empty.
        assertEquals(
            "1970-01-01 00:00",
            AppDateFormatter.format(1L, DateFormatPreference.ISO, false, moment, Locale.US, utc)
        )
    }
}
