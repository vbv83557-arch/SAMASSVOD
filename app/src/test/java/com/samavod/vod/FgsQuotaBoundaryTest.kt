package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Batch 10 task 6: boundary tests for the dataSync FGS quota counter.
 *
 * The limit is [FgsQuotaCounter.LIMIT_MS] (6h) of recorded/open foreground
 * time inside the trailing [FgsQuotaCounter.WINDOW_MS] (24h) window.
 * [FgsQuotaCounter.usedMs] clips every session to that window, merges
 * overlapping/touching slices, then caps the total at the limit, so raw
 * usage above the limit saturates instead of overflowing or driving
 * [FgsQuotaCounter.remainingMs] negative. There is no explicit reset in
 * the counter: usage only falls as old slices slide out of the trailing
 * window (the system timer's foreground reset is not modelled locally).
 *
 * These pin the exact millisecond edges that FgsQuotaCounterTest covers
 * only at hour granularity (or, for the warning thresholds, from above).
 */
class FgsQuotaBoundaryTest {
    private val hour = 60L * 60 * 1000
    private val now = 100L * 24 * hour
    private val limit = FgsQuotaCounter.LIMIT_MS

    @Test fun quotaConstantsAreExact() {
        // Pin the literals, not just their relations: most existing tests
        // reference the constants, so a changed value would pass them all.
        assertEquals(21_600_000L, FgsQuotaCounter.LIMIT_MS) // 6h
        assertEquals(86_400_000L, FgsQuotaCounter.WINDOW_MS) // 24h
        assertEquals(3_600_000L, FgsQuotaCounter.WARN_REMAINING_MS) // 1h
        assertEquals(1_800_000L, FgsQuotaCounter.CRITICAL_REMAINING_MS) // 30min
    }

    @Test fun oneMillisecondBeforeAtAndAfterTheLimit() {
        val counter = FgsQuotaCounter()
        counter.record(now - (limit - 1), now) // 1ms short of the limit
        assertEquals(limit - 1, counter.usedMs(now))
        assertEquals(1L, counter.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warning(now))

        // One more touching millisecond reaches the limit exactly:
        // remaining hits 0 at the limit itself, not only past it.
        counter.record(now - limit, now - (limit - 1))
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warning(now))

        // Raw usage now exceeds the limit by 1ms; the cap saturates it.
        counter.record(now - (limit + 1), now - limit)
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
    }

    @Test fun disjointSessionsSumToExactlyTheLimit() {
        val counter = FgsQuotaCounter()
        counter.record(now - 10 * hour, now - 7 * hour) // 3h
        counter.record(now - 5 * hour, now - 2 * hour - 1) // 3h - 1ms, disjoint
        assertEquals(limit - 1, counter.usedMs(now))
        assertEquals(1L, counter.remainingMs(now))
        counter.record(now - hour - 1, now - hour) // disjoint +1ms = exactly 6h
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
    }

    @Test fun openSessionCrossesTheLimitMillisecondByMillisecond() {
        val counter = FgsQuotaCounter()
        val openStart = now - (limit - 1)
        assertEquals(limit - 1, counter.usedMs(now, openSessionStartMs = openStart))
        assertEquals(1L, counter.remainingMs(now, openSessionStartMs = openStart))
        // One millisecond later the open session reaches the limit exactly...
        assertEquals(limit, counter.usedMs(now + 1, openSessionStartMs = openStart))
        assertEquals(0L, counter.remainingMs(now + 1, openSessionStartMs = openStart))
        // ...and past it the cap holds instead of counting beyond 6h.
        assertEquals(limit, counter.usedMs(now + 2, openSessionStartMs = openStart))
        assertEquals(0L, counter.remainingMs(now + 2, openSessionStartMs = openStart))
    }

    @Test fun warningJustBelowThresholdsEscalates() {
        // Equality (remaining == threshold) is pinned in FgsQuotaCounterTest
        // and just-above is pinned there too; this pins just-below, so the
        // <= comparisons in warning() are bounded from both sides.
        val justBelowWarn = FgsQuotaCounter()
        justBelowWarn.record(now - (5 * hour + 1), now) // remaining = 1h - 1ms
        assertEquals(FgsQuotaCounter.WARN_REMAINING_MS - 1, justBelowWarn.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.WARN, justBelowWarn.warning(now))

        val justBelowCritical = FgsQuotaCounter()
        justBelowCritical.record(now - (11 * hour / 2 + 1), now) // remaining = 30min - 1ms
        assertEquals(
            FgsQuotaCounter.CRITICAL_REMAINING_MS - 1,
            justBelowCritical.remainingMs(now),
        )
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, justBelowCritical.warning(now))
    }

    @Test fun fullWindowSaturatesAndDuplicatesAddNothing() {
        val counter = FgsQuotaCounter()
        // The whole trailing 24h recorded as 24 touching hours, each recorded
        // three times: raw slices total 72h, merged union is 24h, and the
        // reported usage saturates at the 6h limit with 0 remaining.
        repeat(3) {
            for (i in 0 until 24) {
                counter.record(now - (24 - i) * hour, now - (23 - i) * hour)
            }
        }
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warning(now))
    }

    @Test fun extremeSessionValuesSaturateWithoutOverflow() {
        // A decoded session spanning [0, Long.MAX_VALUE] is clipped to the
        // window before summing, so no duration arithmetic can overflow.
        val decoded = FgsQuotaCounter.decode("0:${Long.MAX_VALUE}")
        assertEquals("0:${Long.MAX_VALUE}", decoded.encode())
        assertEquals(limit, decoded.usedMs(now))
        assertEquals(0L, decoded.remainingMs(now))
        // Even querying at the largest possible instant stays capped.
        assertEquals(limit, decoded.usedMs(Long.MAX_VALUE))
        assertEquals(0L, decoded.remainingMs(Long.MAX_VALUE))

        // An open session started at the smallest possible instant is
        // likewise clipped to the trailing window, then capped.
        val counter = FgsQuotaCounter()
        assertEquals(limit, counter.usedMs(now, openSessionStartMs = Long.MIN_VALUE))
        assertEquals(0L, counter.remainingMs(now, openSessionStartMs = Long.MIN_VALUE))
    }

    @Test fun usageSlidesOutOfTheWindowGradually() {
        // Exactly 6h, all of it at the old end of the window: the counter
        // has no reset, so the quota returns millisecond by millisecond as
        // the slice leaves the trailing 24h, not all at once.
        val counter = FgsQuotaCounter()
        counter.record(now - 24 * hour, now - 18 * hour)
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
        assertEquals(limit - 1, counter.usedMs(now + 1))
        assertEquals(1L, counter.remainingMs(now + 1))
        assertEquals(1L, counter.usedMs(now + 6 * hour - 1))
        assertEquals(limit - 1, counter.remainingMs(now + 6 * hour - 1))
        // Once the slice has fully left the window the quota is whole again.
        assertEquals(0L, counter.usedMs(now + 6 * hour))
        assertEquals(limit, counter.remainingMs(now + 6 * hour))
        assertEquals(FgsQuotaCounter.Warning.NONE, counter.warning(now + 6 * hour))
    }

    @Test fun sessionStraddlingWindowStartCountsOnlyItsInsidePart() {
        // 12h recorded, but only the 6h inside the window counts: exactly
        // the limit, and 1ms later the inside part is 1ms under it.
        val counter = FgsQuotaCounter()
        counter.record(now - 30 * hour, now - 18 * hour)
        assertEquals(limit, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
        assertEquals(limit - 1, counter.usedMs(now + 1))
        assertEquals(1L, counter.remainingMs(now + 1))
    }

    @Test fun pruneDropsSessionsEndingAtOrBeforeWindowStartOnly() {
        val windowStart = now - FgsQuotaCounter.WINDOW_MS
        val counter = FgsQuotaCounter.decode(
            "${now - 25 * hour}:${windowStart - 1}," + // ended before the window
                "${now - 25 * hour}:$windowStart," + // ended exactly at its start
                "${now - 25 * hour}:${windowStart + 1}", // 1ms still inside
        )
        counter.prune(now)
        // Only the session with 1ms inside survives, and it counts that 1ms.
        assertEquals("${now - 25 * hour}:${windowStart + 1}", counter.encode())
        assertEquals(1L, counter.usedMs(now))
    }

    @Test fun zeroAndNegativeSpansAreIgnoredIncludingTheirPrune() {
        // record() documents zero/negative spans as ignored; that must
        // include the prune it normally runs, or a bogus future-dated span
        // (e.g. after a clock jump) would prune away the real history
        // even though nothing was recorded.
        val counter = FgsQuotaCounter()
        counter.record(now - hour, now)
        counter.record(now + 48 * hour, now + 48 * hour) // zero span, future-dated
        counter.record(now + 48 * hour, now + 47 * hour) // negative span, future-dated
        assertEquals("${now - hour}:$now", counter.encode())
        assertEquals(hour, counter.usedMs(now))
    }
}
