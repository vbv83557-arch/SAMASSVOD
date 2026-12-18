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
 * with the trailing 24-hour window ending at `nowMs`. Overlapping or touching sessions
 * are merged before summing (batch 7 task 3, defect 4): the same wall-clock slice can be
 * recorded twice (e.g. a session re-recorded after a restart, or an open session covering
 * an already-recorded slice), and it must still count once.
 */
internal class FgsQuotaCounter(
    private val sessions: MutableList<LongArray> = mutableListOf(),
) {
    enum class Warning { NONE, WARN, CRITICAL }

    /** Record a finished foreground session. Zero/negative spans are ignored. */
    fun record(startMs: Long, endMs: Long) {
        // Ignored spans must not prune either (batch 10 task 6): pruning at a
        // bogus future endMs would drop real history for a span that was
        // never recorded.
        if (endMs <= startMs) return
        sessions.add(longArrayOf(startMs, endMs))
        prune(endMs)
    }

    /**
     * Milliseconds of quota used in the trailing 24h window, including an open session.
     *
     * Pure read, deliberately without prune-on-read (batch 7 task 3, defect 5): pruning
     * here would mutate [sessions] on every warning check, so a later read followed by an
     * earlier one (wall clock moved backwards, or a historical query) would lose sessions
     * that still count for the earlier instant, and concurrent readers would race the
     * mutation. It would also buy nothing: [record] already prunes before [encode] is
     * persisted, so the stored list only ever holds sessions from the last day, and stale
     * decoded sessions contribute 0 here until the next [record] drops them.
     */
    fun usedMs(nowMs: Long, openSessionStartMs: Long? = null): Long {
        val windowStart = nowMs - WINDOW_MS
        val clipped = ArrayList<LongArray>(sessions.size + 1)
        for ((start, end) in sessions) {
            clipToWindow(start, end, windowStart, nowMs)?.let(clipped::add)
        }
        if (openSessionStartMs != null) {
            clipToWindow(openSessionStartMs, nowMs, windowStart, nowMs)?.let(clipped::add)
        }
        if (clipped.isEmpty()) return 0L
        clipped.sortWith(compareBy({ it[0] }, { it[1] }))
        var total = 0L
        var mergedStart = clipped[0][0]
        var mergedEnd = clipped[0][1]
        for (i in 1 until clipped.size) {
            val (start, end) = clipped[i]
            if (start <= mergedEnd) {
                // Overlap or exact touch: extend the merged slice, never double-count.
                if (end > mergedEnd) mergedEnd = end
            } else {
                total += mergedEnd - mergedStart
                mergedStart = start
                mergedEnd = end
            }
        }
        total += mergedEnd - mergedStart
        return total.coerceAtMost(LIMIT_MS)
    }

    fun remainingMs(nowMs: Long, openSessionStartMs: Long? = null): Long =
        (LIMIT_MS - usedMs(nowMs, openSessionStartMs)).coerceAtLeast(0L)

    /** WARN under 1h remaining, CRITICAL under 30min, so the UI/notification can warn early. */
    fun warning(nowMs: Long, openSessionStartMs: Long? = null): Warning =
        warningForRemaining(remainingMs(nowMs, openSessionStartMs))

    /**
     * [warning] for a remaining value the caller already computed, so a
     * notification that shows both the minutes left and the warning level
     * clips and merges the sessions once instead of twice per publish.
     */
    fun warningForRemaining(remainingMs: Long): Warning = when {
        remainingMs <= CRITICAL_REMAINING_MS -> Warning.CRITICAL
        remainingMs <= WARN_REMAINING_MS -> Warning.WARN
        else -> Warning.NONE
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

        /**
         * Inverse of [encode]. Tightened in batch 7 task 3 (defect 6) where tightening
         * cannot break stored data: a part must be exactly "start:end" (extra colon
         * fields used to be silently ignored, hiding corruption) and the start must not
         * be negative (real sessions are wall-clock millis recorded from a positive
         * start, so [encode] never writes one). The remaining leniency is deliberate
         * and pinned by tests: empty/garbage parts are skipped so one corrupt entry
         * cannot erase the whole history, and unsorted, duplicate or overlapping
         * sessions are kept because [usedMs] merges them; numeric spellings that
         * [String.toLongOrNull] accepts (leading zeros, a leading '+') denote the same
         * instant, so rejecting them would only lose otherwise-valid history.
         */
        fun decode(encoded: String?): FgsQuotaCounter {
            val parsed = mutableListOf<LongArray>()
            encoded?.split(",")?.forEach { part ->
                val bits = part.split(":")
                if (bits.size != 2) return@forEach
                val start = bits[0].toLongOrNull()
                val end = bits[1].toLongOrNull()
                if (start != null && end != null && start >= 0 && end > start) {
                    parsed.add(longArrayOf(start, end))
                }
            }
            return FgsQuotaCounter(parsed)
        }

        /** The part of [start, end] inside [windowStart, nowMs], or null if none. */
        private fun clipToWindow(start: Long, end: Long, windowStart: Long, nowMs: Long): LongArray? {
            val from = maxOf(start, windowStart)
            val to = minOf(end, nowMs)
            return if (to > from) longArrayOf(from, to) else null
        }
    }
}

/**
 * Durable form of the still-open foreground session (batch 8 task 1).
 *
 * Before this, the open session start lived only in service memory, so a process
 * kill without onDestroy lost the whole foreground slice from the quota counter.
 * The service now persists "startMs:lastSeenMs" synchronously (commit) when a
 * session opens, refreshes lastSeenMs as a throttled heartbeat while it runs, and
 * clears the value in the same commit that records the finished session. A value
 * still present at a later start therefore means the previous process died with
 * the session open.
 *
 * Recovery closes the slice at lastSeenMs, never at recovery time: the gap
 * between the kill and the next start was not foreground time, and counting it
 * would fabricate usage (a start days later would read as a full quota). The
 * only loss is the slice after the last heartbeat. Recovering the same value
 * twice cannot double-count, because [FgsQuotaCounter.usedMs] merges overlapping
 * recorded slices; the service also clears/replaces the persisted value in the
 * same commit that stores the recovered sessions, so a second recovery normally
 * never sees it.
 */
internal object FgsOpenSession {
    fun encode(startMs: Long, lastSeenMs: Long): String =
        "$startMs:${maxOf(startMs, lastSeenMs)}"

    /**
     * [startMs, lastSeenMs], or null for anything the service could not have
     * written. The start must be positive (batch 11 task 101): the service
     * only persists a session whose start it set from currentTimeMillis()
     * under a `> 0` guard, so a zero start is corruption — and recovering
     * "0:<future>" would fabricate a full window of quota usage.
     */
    fun decode(encoded: String?): LongArray? {
        val bits = encoded?.split(":") ?: return null
        if (bits.size != 2) return null
        val start = bits[0].toLongOrNull() ?: return null
        val lastSeen = bits[1].toLongOrNull() ?: return null
        if (start <= 0 || lastSeen < start) return null
        return longArrayOf(start, lastSeen)
    }

    /**
     * Whether the persisted heartbeat is due for a refresh. A backwards clock
     * (now before the last heartbeat) is never due: writing then would move
     * lastSeen backwards and shrink the slice a later kill recovers.
     */
    fun heartbeatDue(lastSeenMs: Long, nowMs: Long, intervalMs: Long): Boolean =
        intervalMs > 0 && nowMs - lastSeenMs >= intervalMs

    /**
     * Record a killed process's open session into [counter], closed at its last
     * heartbeat (clamped to [nowMs] against clock skew). Returns false, recording
     * nothing, for a missing/corrupt value, a zero-length slice, or a slice that
     * already ended before the trailing window and can never count again.
     */
    fun recover(counter: FgsQuotaCounter, encoded: String?, nowMs: Long): Boolean {
        val open = decode(encoded) ?: return false
        val endMs = minOf(open[1], nowMs)
        if (endMs <= open[0]) return false
        if (endMs <= nowMs - FgsQuotaCounter.WINDOW_MS) return false
        counter.record(open[0], endMs)
        return true
    }
}
