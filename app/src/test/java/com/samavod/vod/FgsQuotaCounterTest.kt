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
        // Batch 7 task 3: added slices touch rather than overlap the earlier ones;
        // overlapping slices now merge instead of double-counting (see below).
        counter.record(now - 5 * hour, now - 3 * hour) // +2h = 5h used, 1h left
        assertEquals(5 * hour, counter.usedMs(now))
        assertEquals(FgsQuotaCounter.Warning.WARN, counter.warning(now))
        counter.record(now - 11 * hour / 2, now - 5 * hour) // 5.5h used, 30min left
        assertEquals(11 * hour / 2, counter.usedMs(now))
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

    // Batch 6 task 7: gap coverage only. Exact WARN/CRITICAL equality is already
    // pinned above (5h used -> WARN, 5.5h used -> CRITICAL); these pin the
    // just-above side so an off-by-one in the thresholds cannot slip through.
    @Test fun warningJustAboveBoundariesDoesNotEscalate() {
        val justAboveWarn = FgsQuotaCounter()
        justAboveWarn.record(now - (5 * hour - 1), now) // remaining = 1h + 1ms
        assertEquals(FgsQuotaCounter.WARN_REMAINING_MS + 1, justAboveWarn.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.NONE, justAboveWarn.warning(now))

        val justAboveCritical = FgsQuotaCounter()
        justAboveCritical.record(now - (11 * hour / 2 - 1), now) // remaining = 30min + 1ms
        assertEquals(FgsQuotaCounter.CRITICAL_REMAINING_MS + 1, justAboveCritical.remainingMs(now))
        assertEquals(FgsQuotaCounter.Warning.WARN, justAboveCritical.warning(now))
    }

    @Test fun zeroAndNegativeSpansAreIgnored() {
        val counter = FgsQuotaCounter()
        counter.record(now, now)
        counter.record(now, now - hour)
        assertEquals(0L, counter.usedMs(now))
        assertEquals("", counter.encode())
    }

    @Test fun recordPrunesSessionsThatEndedBeforeWindow() {
        val counter = FgsQuotaCounter.decode("${now - 30 * hour}:${now - 25 * hour}")
        counter.record(now - hour, now)
        // The stale decoded session is dropped by record's prune, not kept forever.
        assertEquals("${now - hour}:$now", counter.encode())
    }

    @Test fun windowEdgesAreExact() {
        val counter = FgsQuotaCounter()
        counter.record(now - 25 * hour, now - 24 * hour) // ends exactly at window start
        assertEquals(0L, counter.usedMs(now))
        counter.record(now - 24 * hour, now - 23 * hour) // starts exactly at window start
        assertEquals(hour, counter.usedMs(now))
    }

    @Test fun futureSessionsAreClippedToNow() {
        val counter = FgsQuotaCounter()
        counter.record(now + hour, now + 2 * hour) // entirely in the future (clock skew)
        assertEquals(0L, counter.usedMs(now))
        counter.record(now - hour, now + hour) // end clipped at now
        assertEquals(hour, counter.usedMs(now))
    }

    @Test fun openSessionIsClippedCappedAndDrivesWarning() {
        val counter = FgsQuotaCounter()
        // Open longer than the window: clipped to 24h, then capped at the 6h limit.
        assertEquals(FgsQuotaCounter.LIMIT_MS, counter.usedMs(now, openSessionStartMs = now - 30 * hour))
        assertEquals(0L, counter.usedMs(now, openSessionStartMs = now + hour)) // future open start
        counter.record(now - 11 * hour / 2, now - 3 * hour / 2) // 4h recorded
        // +1.5h open touching it = 5.5h used, 30min left -> CRITICAL via the open session.
        assertEquals(
            FgsQuotaCounter.Warning.CRITICAL,
            counter.warning(now, openSessionStartMs = now - 3 * hour / 2),
        )
    }

    @Test fun decodeToleratesMalformedVariantsAndKeepsValidSessions() {
        assertEquals(0L, FgsQuotaCounter.decode("").usedMs(now))
        assertEquals(0L, FgsQuotaCounter.decode("$now:${now - hour}").usedMs(now)) // reversed
        assertEquals(0L, FgsQuotaCounter.decode("99999999999999999999:$now").usedMs(now)) // overflow
        assertEquals(0L, FgsQuotaCounter.decode(" ${now - hour} : $now ").usedMs(now)) // whitespace
        val mixed = FgsQuotaCounter.decode("garbage,${now - hour}:$now,1:x")
        assertEquals(hour, mixed.usedMs(now))
        assertEquals("${now - hour}:$now", mixed.encode())
    }

    @Test fun encodeDecodeRoundTripPreservesMultipleSessions() {
        val counter = FgsQuotaCounter()
        counter.record(now - 3 * hour, now - 2 * hour)
        counter.record(now - hour, now)
        val restored = FgsQuotaCounter.decode(counter.encode())
        assertEquals(counter.encode(), restored.encode())
        assertEquals(2 * hour, restored.usedMs(now))
    }

    // Batch 7 task 3 (defect 4): overlapping slices count once, not per recording.
    @Test fun overlappingRecordedSessionsAreMergedNotDoubleCounted() {
        val counter = FgsQuotaCounter()
        counter.record(now - 2 * hour, now) // recorded out of order on purpose
        counter.record(now - 3 * hour, now - hour)
        // Union is [now-3h, now] = 3h; the old sum double-counted [now-2h, now-1h].
        assertEquals(3 * hour, counter.usedMs(now))
        assertEquals(3 * hour, counter.remainingMs(now))
    }

    @Test fun recordedAndOpenSessionOverlapIsMerged() {
        val counter = FgsQuotaCounter()
        counter.record(now - 3 * hour, now - hour) // 2h recorded
        // Open since now-2h overlaps the recorded hour [now-2h, now-1h]:
        // union is [now-3h, now] = 3h, not 2h + 2h.
        assertEquals(3 * hour, counter.usedMs(now, openSessionStartMs = now - 2 * hour))
    }

    @Test fun fullyContainedSessionsAddNothing() {
        val counter = FgsQuotaCounter()
        counter.record(now - 4 * hour, now)
        counter.record(now - 3 * hour, now - hour) // entirely inside the first
        counter.record(now - 4 * hour, now) // exact duplicate
        assertEquals(4 * hour, counter.usedMs(now, openSessionStartMs = now - 2 * hour))
    }

    @Test fun touchingSessionsMergeWithoutGapOrDoubleCount() {
        val counter = FgsQuotaCounter()
        counter.record(now - 3 * hour, now - 2 * hour)
        counter.record(now - 2 * hour, now - hour) // touches the first exactly
        // Open session touches the second exactly: one unbroken [now-3h, now] slice.
        assertEquals(3 * hour, counter.usedMs(now, openSessionStartMs = now - hour))
    }

    @Test fun overlappingSessionsAreClippedToWindowBeforeMerging() {
        val counter = FgsQuotaCounter()
        counter.record(now - 26 * hour, now - 22 * hour)
        counter.record(now - 25 * hour, now - 23 * hour) // overlaps, both cross window start
        // Clipped union is [now-24h, now-22h] = 2h; clipped-then-summed would give 3h.
        assertEquals(2 * hour, counter.usedMs(now))
    }

    // Batch 7 task 3 (defect 6): decode rejects shapes encode can never write.
    @Test fun decodeRejectsExtraFieldsAndNegativeStartsButKeepsValidSessions() {
        // Extra colon fields used to be silently ignored, accepting "start:end:..." as valid.
        assertEquals(0L, FgsQuotaCounter.decode("${now - hour}:$now:extra").usedMs(now))
        assertEquals("", FgsQuotaCounter.decode("${now - hour}:$now:$now").encode())
        // A negative start is not a wall-clock session encode could have written.
        assertEquals(0L, FgsQuotaCounter.decode("-$hour:$now").usedMs(now))
        assertEquals("", FgsQuotaCounter.decode("-$hour:-1").encode())
        // Rejecting the malformed parts must not lose the valid one beside them.
        val mixed = FgsQuotaCounter.decode("${now - hour}:$now:extra,${now - hour}:$now,-$hour:$now")
        assertEquals(hour, mixed.usedMs(now))
        assertEquals("${now - hour}:$now", mixed.encode())
    }

    @Test fun decodeLeniencyThatRemainsIsHarmless() {
        // Unsorted, duplicate and overlapping stored sessions are kept and merged.
        val overlapping = FgsQuotaCounter.decode(
            "${now - 2 * hour}:$now,${now - 3 * hour}:${now - hour},${now - 2 * hour}:$now",
        )
        assertEquals(3 * hour, overlapping.usedMs(now))
        // Numeric spellings of the same instant stay accepted rather than losing history.
        assertEquals(hour, FgsQuotaCounter.decode("+${now - hour}:$now").usedMs(now))
        assertEquals(hour, FgsQuotaCounter.decode("0${now - hour}:$now").usedMs(now))
    }

    // Batch 7 task 3 (defect 5): reads stay pure; record remains the pruning point
    // (pinned by recordPrunesSessionsThatEndedBeforeWindow above). Prune-on-read would
    // break the earlier-instant query below and mutate state on every warning check,
    // while buying nothing because record already prunes before encode is persisted.
    @Test fun readsDoNotPruneOrMutateSessions() {
        val counter = FgsQuotaCounter.decode("${now - 30 * hour}:${now - 25 * hour},${now - 2 * hour}:${now - hour}")
        val before = counter.encode()
        assertEquals(hour, counter.usedMs(now)) // stale session contributes 0, kept for now
        assertEquals(0L, counter.usedMs(now + 25 * hour)) // everything expired by then
        assertEquals(FgsQuotaCounter.LIMIT_MS, counter.remainingMs(now + 25 * hour))
        assertEquals(before, counter.encode()) // reads changed nothing
        // An earlier-instant query after a later one still sees its session: this is
        // exactly what prune-on-read would have destroyed.
        assertEquals(hour, counter.usedMs(now))
    }
}
