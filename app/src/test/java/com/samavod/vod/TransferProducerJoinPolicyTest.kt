package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferProducerJoinPolicyTest {
    @Test fun finishedProducerIsDoneEvenWhenCancelled() {
        assertEquals(
            TransferProducerJoinPolicy.Decision.DONE,
            TransferProducerJoinPolicy.decide(false, cancelled = true, waitedMillis = 99_999)
        )
    }

    @Test fun liveProducerWaitsWithinGrace() {
        assertEquals(
            TransferProducerJoinPolicy.Decision.WAIT,
            TransferProducerJoinPolicy.decide(true, cancelled = false, waitedMillis = 0)
        )
        assertEquals(
            TransferProducerJoinPolicy.Decision.WAIT,
            TransferProducerJoinPolicy.decide(
                true, cancelled = false,
                waitedMillis = TransferProducerJoinPolicy.GRACE_MILLIS - 1
            )
        )
    }

    @Test fun cancellationStopsWaitingImmediately() {
        assertEquals(
            TransferProducerJoinPolicy.Decision.CANCELLED,
            TransferProducerJoinPolicy.decide(true, cancelled = true, waitedMillis = 0)
        )
    }

    @Test fun stuckProducerTimesOutInsteadOfHangingForever() {
        assertEquals(
            TransferProducerJoinPolicy.Decision.TIMED_OUT,
            TransferProducerJoinPolicy.decide(
                true, cancelled = false,
                waitedMillis = TransferProducerJoinPolicy.GRACE_MILLIS
            )
        )
    }
}
