package com.samavod.vod

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Applies the Prompt 16 date-format setting ([DateFormatPreference]).
 *
 * The preference was stored and labelled ([SettingsTexts.dateFormatLabel])
 * but nothing formatted a date through it: every screen called
 * [DateFormat.getDateTimeInstance] directly, so choosing ISO or relative
 * changed nothing. This is the single formatter callers should use; it is
 * pure (clock, locale and time zone are parameters) so it is unit-testable
 * without Android.
 *
 * - [DateFormatPreference.SYSTEM] keeps the device locale's default
 *   date-time format, exactly what the existing call sites show today.
 * - [DateFormatPreference.ISO] is numeric `yyyy-MM-dd HH:mm` with Latin
 *   digits regardless of UI language, matching its settings label.
 * - [DateFormatPreference.RELATIVE] is "an hour ago" / "قبل ساعة" style,
 *   in the app language, falling back to the ISO date once the moment is
 *   30+ days away (a bare "قبل 214 يومًا" helps nobody).
 *
 * A non-positive [millis] returns "" so the caller keeps showing its own
 * "unavailable" wording instead of a fabricated 1970 date.
 */
internal object AppDateFormatter {

    private const val MINUTE_MILLIS = 60_000L
    private const val HOUR_MILLIS = 60 * MINUTE_MILLIS
    private const val DAY_MILLIS = 24 * HOUR_MILLIS
    private const val RELATIVE_LIMIT_MILLIS = 30 * DAY_MILLIS

    fun format(
        millis: Long,
        preference: DateFormatPreference,
        arabic: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (millis <= 0L) return ""
        return when (preference) {
            DateFormatPreference.SYSTEM ->
                DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, locale)
                    .apply { this.timeZone = timeZone }
                    .format(Date(millis))
            DateFormatPreference.ISO -> iso(millis, timeZone, withTime = true)
            DateFormatPreference.RELATIVE -> relative(millis, arabic, nowMillis, timeZone)
        }
    }

    private fun iso(millis: Long, timeZone: TimeZone, withTime: Boolean): String =
        SimpleDateFormat(if (withTime) "yyyy-MM-dd HH:mm" else "yyyy-MM-dd", Locale.ROOT)
            .apply { this.timeZone = timeZone }
            .format(Date(millis))

    private fun relative(
        millis: Long,
        arabic: Boolean,
        nowMillis: Long,
        timeZone: TimeZone
    ): String {
        val diff = nowMillis - millis
        val abs = kotlin.math.abs(diff)
        if (abs >= RELATIVE_LIMIT_MILLIS) return iso(millis, timeZone, withTime = false)
        if (abs < MINUTE_MILLIS) return if (arabic) "الآن" else "just now"
        val future = diff < 0
        val (count, unitAr, unitEn) = when {
            abs < HOUR_MILLIS -> Triple(
                (abs / MINUTE_MILLIS).toInt(),
                arabicCount((abs / MINUTE_MILLIS).toInt(), "دقيقة", "دقيقتين", "دقائق", "دقيقة"),
                englishCount((abs / MINUTE_MILLIS).toInt(), "minute")
            )
            abs < DAY_MILLIS -> Triple(
                (abs / HOUR_MILLIS).toInt(),
                arabicCount((abs / HOUR_MILLIS).toInt(), "ساعة", "ساعتين", "ساعات", "ساعة"),
                englishCount((abs / HOUR_MILLIS).toInt(), "hour")
            )
            else -> Triple(
                (abs / DAY_MILLIS).toInt(),
                arabicCount((abs / DAY_MILLIS).toInt(), "يوم", "يومين", "أيام", "يومًا"),
                englishCount((abs / DAY_MILLIS).toInt(), "day")
            )
        }
        return if (arabic) {
            // 1 and 2 read as the bare noun / genitive dual after قبل/بعد
            // ("قبل ساعة", "قبل ساعتين"); 3+ keep the number.
            val counted = if (count <= 2) unitAr else "$count $unitAr"
            if (future) "بعد $counted" else "قبل $counted"
        } else {
            if (future) "in $unitEn" else "$unitEn ago"
        }
    }

    /** Arabic counted-noun forms: singular, dual, 3–10 plural, 11+ accusative. */
    private fun arabicCount(
        count: Int,
        singular: String,
        dual: String,
        plural: String,
        accusative: String
    ): String = when {
        count == 1 -> singular
        count == 2 -> dual
        count in 3..10 -> plural
        else -> accusative
    }

    private fun englishCount(count: Int, unit: String): String =
        if (count == 1) "1 $unit" else "$count ${unit}s"
}
