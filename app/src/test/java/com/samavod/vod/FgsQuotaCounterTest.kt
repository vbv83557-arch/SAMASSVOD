package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/** Batch 3 task 6 (risk 8-3): dataSync quota counter, 6h per trailing 24h. */
class FgsQuotaCounterTest {
    private val hour = 60L * 60 * 1000
    private val now = 100L * 24 * hour

    @Test fun emptyCounterHasFullQuota() {
        val counter = FgsQuotaCounter()
        assertEquals(0L, counter.usedMs(now))
        assertEquals(FgsQuotaCounter.LIMIT_MS, counter.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.NONE, counter.warning(now))
    }

    @Test fun sessionsAccumulateAndWarn() {
        val counter = FgsQuotaCounter()
        counter.record(now - 3 * hour, now - hour) // 2h
        counter.record(now - hour, now) // 1h
        assertEquals(3 * hour, counter.usedMs(now))
        assertEquals(FgsQuotaCounter.Warning.NONE, counter.warning(now))
        counter.record(now - 2 * hour, now) // +2h = 5h used, 1h left
        assertEquals(FgsQuotaCounter.Warning.WARN, counter.warning(now))
        counter.record(now - hour / 2, now) // 5.5h used, 30min left
        assertEquals(FgsQuotaCounter.Warning.CRITICAL, counter.warning(now))
    }

    @Test fun openSessionCountsTowardsUsage() {
        val counter = FgsQuotaCounter()
        assertEquals(2 * hour, counter.usedMs(now, openSessionStartMs = now - 2 * hour))
    }

    @Test fun sessionsOutsideWindowExpire() {
        val counter = FgsQuotaCounter()
        counter.record(now - 30 * hour, now - 25 * hour) // fully outside 24h window
        assertEquals(0L, counter.usedMs(now))
        counter.record(now - 26 * hour, now - 23 * hour) // 1h inside the window
        assertEquals(hour, counter.usedMs(now))
    }

    @Test fun usageIsCappedAtLimit() {
        val counter = FgsQuotaCounter()
        counter.record(now - 10 * hour, now)
        assertEquals(FgsQuotaCounter.LIMIT_MS, counter.usedMs(now))
        assertEquals(0L, counter.remainingMs(now))
    }

    @Test fun encodeDecodeRoundTripAndGarbageTolerance() {
        val counter = FgsQuotaCounter()
        counter.record(now - 2 * hour, now - hour)
        val restored = FgsQuotaCounter.decode(counter.encode())
        assertEquals(hour, restored.usedMs(now))
        assertEquals(0L, FgsQuotaCounter.decode("garbage,,1:x,:").usedMs(now))
        assertEquals(0L, FgsQuotaCounter.decode(null).usedMs(now))
    }
}
