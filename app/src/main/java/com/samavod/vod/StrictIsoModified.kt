package com.samavod.vod

/**
 * Fast epoch-millis parse for the common OpenList modified shape
 * `yyyy-MM-ddTHH:mm:ss[.fraction](Z|±HH:mm)`, computed arithmetically
 * instead of Instant/OffsetDateTime parsing for every listed item.
 *
 * This accepts a strict subset of what Instant.parse/OffsetDateTime.parse
 * accept (real calendar date, hour 00-23, minute/second 00-59, 1-9 fraction
 * digits truncated to millis exactly as toEpochMilli does, offset within
 * ±18:00). Anything outside that subset returns null so callers fall
 * through to their original parse attempts, keeping results identical
 * for every input, including unusual-but-valid shapes.
 */
internal object StrictIsoModified {

    fun parseMillisOrNull(raw: String): Long? {
        if (raw.length < 20) return null
        if (raw[4] != '-' || raw[7] != '-' || raw[10] != 'T' ||
            raw[13] != ':' || raw[16] != ':'
        ) return null
        val year = digits(raw, 0, 4) ?: return null
        val month = digits(raw, 5, 2) ?: return null
        val day = digits(raw, 8, 2) ?: return null
        val hour = digits(raw, 11, 2) ?: return null
        val minute = digits(raw, 14, 2) ?: return null
        val second = digits(raw, 17, 2) ?: return null
        if (month !in 1..12 || hour > 23 || minute > 59 || second > 59) return null
        if (day !in 1..daysInMonth(year, month)) return null

        var index = 19
        var fractionMillis = 0
        if (index < raw.length && raw[index] == '.') {
            index++
            val start = index
            var scale = 100
            while (index < raw.length && raw[index] in '0'..'9') {
                if (scale > 0) {
                    fractionMillis += (raw[index] - '0') * scale
                    scale /= 10
                }
                index++
            }
            if (index - start !in 1..9) return null
        }

        if (index >= raw.length) return null
        val offsetMinutes = when (raw[index]) {
            'Z' -> {
                if (index != raw.length - 1) return null
                0
            }
            '+', '-' -> {
                if (index + 6 != raw.length || raw[index + 3] != ':') return null
                val offsetHour = digits(raw, index + 1, 2) ?: return null
                val offsetMinute = digits(raw, index + 4, 2) ?: return null
                if (offsetHour > 18 || offsetMinute > 59) return null
                if (offsetHour == 18 && offsetMinute != 0) return null
                val total = offsetHour * 60 + offsetMinute
                if (raw[index] == '-') -total else total
            }
            else -> return null
        }

        val epochSeconds = daysFromCivil(year, month, day) * 86_400L +
            hour * 3_600L + minute * 60L + second - offsetMinutes * 60L
        return epochSeconds * 1_000L + fractionMillis
    }

    private fun digits(raw: String, start: Int, count: Int): Int? {
        var value = 0
        for (i in start until start + count) {
            val ch = raw[i]
            if (ch !in '0'..'9') return null
            value = value * 10 + (ch - '0')
        }
        return value
    }

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    /** Days since 1970-01-01 for a proleptic Gregorian date (Hinnant's algorithm). */
    private fun daysFromCivil(yearIn: Int, month: Int, day: Int): Long {
        val year = if (month <= 2) yearIn - 1 else yearIn
        val era = Math.floorDiv(year, 400)
        val yearOfEra = year - era * 400
        val monthPrime = if (month > 2) month - 3 else month + 9
        val dayOfYear = (153 * monthPrime + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * 146_097L + dayOfEra - 719_468L
    }
}
