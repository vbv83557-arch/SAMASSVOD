package com.samavod.vod

import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDateFormatterTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    // 2026-12-16T10:30:00Z
    private val moment = 1_797_417_000_000L
    private val hour = 3_600_000L
    private val day = 24 * hour

    @Test fun isoIsNumericWithLatinDigitsInBothLanguages() {
        assertEquals(
            "2026-12-16 10:30",
            AppDateFormatter.format(moment, DateFormatPreference.ISO, true, moment, Locale("ar"), utc)
        )
        assertEquals(
            "2026-12-16 10:30",
            AppDateFormatter.format(moment, DateFormatPreference.ISO, false, moment, Locale.US, utc)
        )
    }

    @Test fun relativeArabicUsesCountedNounForms() {
        fun ar(agoMillis: Long) = AppDateFormatter.format(
            moment - agoMillis, DateFormatPreference.RELATIVE, true, moment, Locale("ar"), utc
        )
        assertEquals("الآن", ar(30_000L))
        assertEquals("قبل دقيقة", ar(60_000L))
        assertEquals("قبل دقيقتين", ar(2 * 60_000L))
        assertEquals("قبل 5 دقائق", ar(5 * 60_000L))
        assertEquals("قبل ساعة", ar(hour))
        assertEquals("قبل ساعتين", ar(2 * hour))
        assertEquals("قبل 3 ساعات", ar(3 * hour))
        assertEquals("قبل 15 ساعة", ar(15 * hour))
        assertEquals("قبل يوم", ar(day))
        assertEquals("قبل يومين", ar(2 * day))
        assertEquals("قبل 4 أيام", ar(4 * day))
        assertEquals("قبل 20 يومًا", ar(20 * day))
    }

    @Test fun relativeEnglishAndFutureAndOldFallback() {
        fun en(atMillis: Long) = AppDateFormatter.format(
            atMillis, DateFormatPreference.RELATIVE, false, moment, Locale.US, utc
        )
        assertEquals("just now", en(moment - 5_000L))
        assertEquals("1 minute ago", en(moment - 60_000L))
        assertEquals("2 hours ago", en(moment - 2 * hour))
        assertEquals("in 1 hour", en(moment + hour))
        assertEquals(
            "بعد ساعة",
            AppDateFormatter.format(
                moment + hour, DateFormatPreference.RELATIVE, true, moment, Locale("ar"), utc
            )
        )
        // 30+ days away falls back to the ISO date instead of a huge count.
        assertEquals("2026-10-17", en(moment - 60 * day))
    }

    @Test fun systemKeepsLocaleFormatAndInvalidMillisStayEmpty() {
        val system = AppDateFormatter.format(
            moment, DateFormatPreference.SYSTEM, false, moment, Locale.US, utc
        )
        assertTrue(system.contains("2026"))
        assertEquals(
            "",
            AppDateFormatter.format(0L, DateFormatPreference.ISO, true, moment, Locale("ar"), utc)
        )
        assertEquals(
            "",
            AppDateFormatter.format(-1L, DateFormatPreference.RELATIVE, false, moment, Locale.US, utc)
        )
    }
}
