package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePageLoadGateTest {
    @Test
    fun firstPageMustCompleteBeforeLoadMoreCanStart() {
        val gate = RemotePageLoadGate()
        gate.startNewRequest()

        assertTrue(gate.isLoading())
        assertFalse(gate.tryBeginPage())

        gate.complete()

        assertFalse(gate.isLoading())
        assertTrue(gate.tryBeginPage())
        assertFalse(gate.tryBeginPage())
    }

    @Test
    fun completingPageReenablesTheNextPage() {
        val gate = RemotePageLoadGate()
        assertTrue(gate.tryBeginPage())
        gate.complete()

        assertTrue(gate.tryBeginPage())
        gate.complete()
        assertFalse(gate.isLoading())
    }

    @Test
    fun newerSearchKeepsPaginationBlockedUntilItsFirstPageCompletes() {
        val gate = RemotePageLoadGate()
        assertTrue(gate.tryBeginPage())
        gate.startNewRequest()

        assertTrue(gate.isLoading())
        assertFalse(gate.tryBeginPage())
        gate.complete()
        assertTrue(gate.tryBeginPage())
    }

    @Test
    fun duplicateOnlyPageBlocksFurtherRequestsUntilARefreshStarts() {
        val gate = RemotePageLoadGate()
        assertTrue(gate.tryBeginPage())
        gate.blockPagination()

        assertTrue(gate.isPaginationBlocked())
        assertFalse(gate.tryBeginPage())

        gate.startNewRequest()
        assertFalse(gate.isPaginationBlocked())
        assertFalse(gate.tryBeginPage())
        gate.complete()
        assertTrue(gate.tryBeginPage())
    }
}
