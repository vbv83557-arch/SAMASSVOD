package com.samavod.vod

/**
 * Approximate local counter for the Android 15+ dataSync foreground-service quota
 * (batch 3 task 6, risk 8-3): at most 6 hours of dataSync FGS in any 24-hour window
 * while the app is in the background. The system timer is authoritative and resets
 * when the user brings the app to the foreground; this counter only exists so the app
 * can warn before the limit instead of surprising the user with a timeout or a refused
 * background start. Pure logic, no Android types, so it is unit-testable as-is.
 *
 * Sessions are [startMs, endMs] wall-clock pairs. Usage is the overlap of all sessions
 * with the trailing 24-hour window ending at `nowMs`.
 */
internal class FgsQuotaCounter(
    private val sessions: MutableList<LongArray> = mutableListOf(),
) {
    enum class Warning { NONE, WARN, CRITICAL }

    /** Record a finished foreground session. Zero/negative spans are ignored. */
    fun record(startMs: Long, endMs: Long) {
        if (endMs > startMs) sessions.add(longArrayOf(startMs, endMs))
        prune(endMs)
    }

    /** Milliseconds of quota used in the trailing 24h window, including an open session. */
    fun usedMs(nowMs: Long, openSessionStartMs: Long? = null): Long {
        val windowStart = nowMs - WINDOW_MS
        var total = 0L
        for ((start, end) in sessions) total += overlapMs(start, end, windowStart, nowMs)
        if (openSessionStartMs != null) total += overlapMs(openSessionStartMs, nowMs, windowStart, nowMs)
        return total.coerceAtMost(LIMIT_MS)
    }

    fun remainingMs(nowMs: Long, openSessionStartMs: Long? = null): Long =
        (LIMIT_MS - usedMs(nowMs, openSessionStartMs)).coerceAtLeast(0L)

    /** WARN under 1h remaining, CRITICAL under 30min, so the UI/notification can warn early. */
    fun warning(nowMs: Long, openSessionStartMs: Long? = null): Warning {
        val remaining = remainingMs(nowMs, openSessionStartMs)
        return when {
            remaining <= CRITICAL_REMAINING_MS -> Warning.CRITICAL
            remaining <= WARN_REMAINING_MS -> Warning.WARN
            else -> Warning.NONE
        }
    }

    /** Drop sessions that ended before the trailing window; they can never count again. */
    fun prune(nowMs: Long) {
        val windowStart = nowMs - WINDOW_MS
        sessions.removeAll { it[1] <= windowStart }
    }

    /** Compact persistence form: "start:end,start:end". */
    fun encode(): String = sessions.joinToString(",") { "${it[0]}:${it[1]}" }

    companion object {
        const val LIMIT_MS: Long = 6L * 60 * 60 * 1000
        const val WINDOW_MS: Long = 24L * 60 * 60 * 1000
        const val WARN_REMAINING_MS: Long = 60L * 60 * 1000
        const val CRITICAL_REMAINING_MS: Long = 30L * 60 * 1000

        fun decode(encoded: String?): FgsQuotaCounter {
            val parsed = mutableListOf<LongArray>()
            encoded?.split(",")?.forEach { part ->
                val bits = part.split(":")
                val start = bits.getOrNull(0)?.toLongOrNull()
                val end = bits.getOrNull(1)?.toLongOrNull()
                if (start != null && end != null && end > start) parsed.add(longArrayOf(start, end))
            }
            return FgsQuotaCounter(parsed)
        }

        private fun overlapMs(start: Long, end: Long, windowStart: Long, nowMs: Long): Long {
            val from = maxOf(start, windowStart)
            val to = minOf(end, nowMs)
            return if (to > from) to - from else 0L
        }
    }
}
