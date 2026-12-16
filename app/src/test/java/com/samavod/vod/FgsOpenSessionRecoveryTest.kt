package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 8 task 1: the open FGS quota session survives a process kill.
 * RemoteScanService persists FgsOpenSession.encode(start, lastSeen) with
 * commit() when a session opens and clears it in the commit that records the
 * finished session, so a value found at a later start is a killed session.
 * These tests pin the pure recovery logic; the service wiring (commit on
 * open/end, heartbeat from publish) is in RemoteScanService. Device
 * verification NOT_RUN.
 */
class FgsOpenSessionRecoveryTest {
    private val hour = 60L * 60 * 1000
    private val now = 100L * 24 * hour

    @Test fun encodeDecodeRoundTrip() {
        val encoded = FgsOpenSession.encode(now - 2 * hour, now - hour)
        assertEquals("${now - 2 * hour}:${now - hour}", encoded)
        val decoded = FgsOpenSession.decode(encoded)!!
        assertEquals(now - 2 * hour, decoded[0])
        assertEquals(now - hour, decoded[1])
        // A heartbeat before the start (clock skew) is clamped, never stored reversed.
        assertEquals("$now:$now", FgsOpenSession.encode(now, now - hour))
    }

    @Test fun decodeRejectsShapesEncodeCannotWrite() {
        assertNull(FgsOpenSession.decode(null))
        assertNull(FgsOpenSession.decode(""))
        assertNull(FgsOpenSession.decode("garbage"))
        assertNull(FgsOpenSession.decode("${now - hour}")) // missing lastSeen
        assertNull(FgsOpenSession.decode("${now - hour}:$now:extra")) // extra field
        assertNull(FgsOpenSession.decode("-$hour:$now")) // negative start
        // Zero start is corruption too (batch 11 task 101): the service only
        // persists a positive start, and recovering "0:<future>" would
        // fabricate a full window of quota usage.
        assertNull(FgsOpenSession.decode("0:$now"))
        assertNull(FgsOpenSession.decode("0:0"))
        assertNull(FgsOpenSession.decode("$now:${now - hour}")) // lastSeen before start
        assertNull(FgsOpenSession.decode("99999999999999999999:$now")) // overflow
    }

    @Test fun killedSessionIsRecoveredClosedAtLastHeartbeatNotAtRecovery() {
        // Session opened 3h ago, last heartbeat 2h ago, process killed after
        // that; the next start is now. Only [start, heartbeat] was foreground:
        // the 2h dead gap must not be fabricated into quota usage.
        val counter = FgsQuotaCounter()
        val encoded = FgsOpenSession.encode(now - 3 * hour, now - 2 * hour)
        assertTrue(FgsOpenSession.recover(counter, encoded, now))
        assertEquals(hour, counter.usedMs(now))
        assertEquals("${now - 3 * hour}:${now - 2 * hour}", counter.encode())
    }

    @Test fun recoveryDaysLaterDoesNotFabricateAFullQuota() {
        // The failure mode of closing at recovery time: a start long after the
        // kill would read as hours of usage. Closed at the heartbeat and then
        // outside the trailing window, it counts nothing and records nothing.
        val counter = FgsQuotaCounter()
        val encoded = FgsOpenSession.encode(now - 72 * hour, now - 71 * hour)
        assertFalse(FgsOpenSession.recover(counter, encoded, now))
        assertEquals(0L, counter.usedMs(now))
        assertEquals("", counter.encode())
    }

    @Test fun recoveringTheSameValueTwiceDoesNotDoubleCount() {
        // The service clears/replaces the persisted value in the same commit
        // that stores the recovered sessions, but even if the same value were
        // recovered again (e.g. that commit was lost to another kill), the
        // duplicate slice merges in usedMs instead of counting twice.
        val counter = FgsQuotaCounter()
        val encoded = FgsOpenSession.encode(now - 3 * hour, now - 2 * hour)
        assertTrue(FgsOpenSession.recover(counter, encoded, now))
        assertTrue(FgsOpenSession.recover(counter, encoded, now))
        assertEquals(hour, counter.usedMs(now))
    }

    @Test fun recoveredSliceMergesWithRecordedAndNewOpenSessions() {
        val counter = FgsQuotaCounter()
        counter.record(now - 4 * hour, now - 3 * hour) // earlier finished session
        // Killed session [now-3h, now-2h] touches it; the new session opened at
        // recovery (now-2h, still open) touches the recovered slice. Union is
        // one [now-4h, now] slice = 4h, with no seam double-counted.
        assertTrue(
            FgsOpenSession.recover(
                counter,
                FgsOpenSession.encode(now - 3 * hour, now - 2 * hour),
                now,
            ),
        )
        assertEquals(4 * hour, counter.usedMs(now, openSessionStartMs = now - 2 * hour))
    }

    @Test fun zeroLengthAndCorruptValuesRecoverNothing() {
        val counter = FgsQuotaCounter()
        // Killed before the first heartbeat: start == lastSeen, nothing proven
        // foreground beyond the opening instant, so nothing is recorded. This
        // is the bounded loss the heartbeat interval controls.
        assertFalse(FgsOpenSession.recover(counter, FgsOpenSession.encode(now - hour, now - hour), now))
        assertFalse(FgsOpenSession.recover(counter, null, now))
        assertFalse(FgsOpenSession.recover(counter, "garbage", now))
        assertEquals(0L, counter.usedMs(now))
        assertEquals("", counter.encode())
    }

    @Test fun heartbeatInTheFutureIsClampedToRecoveryTime() {
        // Clock moved backwards after the kill: lastSeen is ahead of now.
        // Clamp the close to now instead of recording future foreground time.
        val counter = FgsQuotaCounter()
        val encoded = FgsOpenSession.encode(now - hour, now + hour)
        assertTrue(FgsOpenSession.recover(counter, encoded, now))
        assertEquals(hour, counter.usedMs(now))
        assertEquals("${now - hour}:$now", counter.encode())
    }

    @Test fun sliceEndingExactlyAtWindowStartIsNotRecovered() {
        val counter = FgsQuotaCounter()
        val encoded = FgsOpenSession.encode(now - 25 * hour, now - 24 * hour)
        assertFalse(FgsOpenSession.recover(counter, encoded, now))
        assertEquals("", counter.encode())
        // One millisecond inside the window it is recovered (and clipped there).
        val inside = FgsOpenSession.encode(now - 25 * hour, now - 24 * hour + 1)
        assertTrue(FgsOpenSession.recover(counter, inside, now))
        assertEquals(1L, counter.usedMs(now))
    }

    @Test fun heartbeatDueBoundaries() {
        val interval = 60_000L
        // Not due before the interval, due exactly at it and after.
        assertFalse(FgsOpenSession.heartbeatDue(now, now + interval - 1, interval))
        assertTrue(FgsOpenSession.heartbeatDue(now, now + interval, interval))
        assertTrue(FgsOpenSession.heartbeatDue(now, now + 10 * interval, interval))
        // A backwards clock is never due: writing then would move lastSeen
        // backwards and shrink the slice a later kill recovers.
        assertFalse(FgsOpenSession.heartbeatDue(now, now - interval, interval))
        assertFalse(FgsOpenSession.heartbeatDue(now, now, interval))
        // A non-positive interval never fires (timer misconfiguration guard).
        assertFalse(FgsOpenSession.heartbeatDue(now, now + interval, 0L))
        assertFalse(FgsOpenSession.heartbeatDue(now, now + interval, -1L))
    }

    @Test fun zeroStartValueRecoversNothing() {
        val counter = FgsQuotaCounter()
        assertFalse(FgsOpenSession.recover(counter, "0:$now", now))
        assertEquals(0L, counter.usedMs(now))
        assertEquals("", counter.encode())
    }
}
