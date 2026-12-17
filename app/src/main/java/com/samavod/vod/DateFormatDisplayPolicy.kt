package com.samavod.vod

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Prompt 16 date-format consumer.
 *
 * [DateFormatPreference] was stored, backed up and restored, but had no
 * consumer: every screen formatted dates with the system default, so choosing
 * ISO or relative changed nothing. This pure formatter is the single decision
 * display code consults; it performs no I/O and takes `nowMillis`/locale/
 * time-zone explicitly so it is deterministic in tests.
 */
internal object DateFormatDisplayPolicy {

    /**
     * Format [millis] per [preference]. Non-positive timestamps are the
     * codebase's "unavailable" sentinel and return null so callers keep their
     * existing localized fallback instead of showing 1970.
     */
    fun format(
        preference: DateFormatPreference,
        millis: Long,
        nowMillis: Long,
        rtl: Boolean,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (millis <= 0L) return null
        return when (preference) {
            DateFormatPreference.SYSTEM ->
                DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.SHORT, locale)
                    .apply { this.timeZone = timeZone }
                    .format(Date(millis))
            DateFormatPreference.ISO ->
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
                    .apply { this.timeZone = timeZone }
                    .format(Date(millis))
            DateFormatPreference.RELATIVE -> relative(millis, nowMillis, rtl, locale, timeZone)
        }
    }

    private fun relative(millis: Long, nowMillis: Long, rtl: Boolean, locale: Locale, timeZone: TimeZone): String {
        val diff = nowMillis - millis
        // Future timestamps (clock skew / server time) fall back to the
        // absolute system format rather than "in -3 minutes".
        if (diff < 0L) return format(DateFormatPreference.SYSTEM, millis, nowMillis, rtl, locale, timeZone)!!
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            minutes < 1L -> if (rtl) "الآن" else "Just now"
            minutes < 60L -> if (rtl) "قبل $minutes دقيقة" else "$minutes min ago"
            hours < 24L -> if (rtl) "قبل $hours ساعة" else "$hours h ago"
            days < 30L -> if (rtl) "قبل $days يوم" else "$days d ago"
            // Older than a month: an exact date is more useful than "before 214 days".
            else -> format(DateFormatPreference.ISO, millis, nowMillis, rtl, locale, timeZone)!!
        }
    }
}
