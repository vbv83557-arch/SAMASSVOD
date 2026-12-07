package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsRequestGateTest {
    @Test
    fun newerRequestMakesOlderResultStale() {
        val gate = AnalyticsRequestGate()

        val first = gate.begin()
        val second = gate.begin()

        assertFalse(gate.isCurrent(first))
        assertTrue(gate.isCurrent(second))
    }

    @Test
    fun invalidationMakesInFlightResultStale() {
        val gate = AnalyticsRequestGate()

        val request = gate.begin()
        gate.invalidate()

        assertFalse(gate.isCurrent(request))
    }

    @Test
    fun onlyLatestOfRapidFilterChangesCanPublish() {
        val gate = AnalyticsRequestGate()
        val requests = (1..50).map { gate.begin() }

        assertTrue(gate.isCurrent(requests.last()))
        assertTrue(requests.dropLast(1).none(gate::isCurrent))
    }
}
