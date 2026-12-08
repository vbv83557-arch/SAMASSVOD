package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteRequestEpochTest {
    @Test
    fun newestRequestInvalidatesOlderResponse() {
        val epoch = RemoteRequestEpoch()
        val first = epoch.begin()
        val second = epoch.begin()

        assertFalse(epoch.isCurrent(first))
        assertTrue(epoch.isCurrent(second))
    }

    @Test
    fun invalidationMakesPendingResponseStale() {
        val epoch = RemoteRequestEpoch()
        val pending = epoch.begin()

        epoch.invalidate()

        assertFalse(epoch.isCurrent(pending))
    }

    @Test
    fun aLaterRequestBecomesCurrentAfterInvalidation() {
        val epoch = RemoteRequestEpoch()
        val old = epoch.begin()
        epoch.invalidate()
        val latest = epoch.begin()

        assertFalse(epoch.isCurrent(old))
        assertTrue(epoch.isCurrent(latest))
    }
}
