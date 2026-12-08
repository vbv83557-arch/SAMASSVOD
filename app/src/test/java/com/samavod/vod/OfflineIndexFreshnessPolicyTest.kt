package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineIndexFreshnessPolicyTest {
    @Test
    fun emptyWithoutScanIsEmpty() {
        assertEquals(
            OfflineIndexState.EMPTY,
            OfflineIndexFreshnessPolicy.resolve(0, null, false, true)
        )
    }

    @Test
    fun runningScanIsIndexing() {
        assertEquals(
            OfflineIndexState.INDEXING,
            OfflineIndexFreshnessPolicy.resolve(12, "Running", true, true)
        )
    }

    @Test
    fun completedScanIsUpToDateOnlyWhenConnected() {
        assertEquals(
            OfflineIndexState.UP_TO_DATE,
            OfflineIndexFreshnessPolicy.resolve(12, "Completed", true, true)
        )
        assertEquals(
            OfflineIndexState.OFFLINE,
            OfflineIndexFreshnessPolicy.resolve(12, "Completed", true, false)
        )
    }

    @Test
    fun previouslyIndexedEmptyAccountIsOfflineWhenDisconnected() {
        assertEquals(
            OfflineIndexState.OFFLINE,
            OfflineIndexFreshnessPolicy.resolve(0, "Completed", true, false)
        )
    }

    @Test
    fun completedWithErrorsWithoutPreviousIndexIsSyncFailed() {
        assertEquals(
            OfflineIndexState.SYNC_FAILED,
            OfflineIndexFreshnessPolicy.resolve(0, "Completed With Errors", false, true)
        )
    }

    @Test
    fun unknownConnectionDoesNotAssumeAnInactiveAccountIsOffline() {
        assertEquals(
            OfflineIndexState.UP_TO_DATE,
            OfflineIndexFreshnessPolicy.resolve(12, "Completed", true, null)
        )
    }

    @Test
    fun failedRefreshWithPreviousIndexKeepsIndexAndMarksItOutdated() {
        assertEquals(
            OfflineIndexState.OUTDATED,
            OfflineIndexFreshnessPolicy.resolve(12, "Failed", true, true)
        )
    }

    @Test
    fun failedFirstScanIsSyncFailedRatherThanEmpty() {
        assertEquals(
            OfflineIndexState.SYNC_FAILED,
            OfflineIndexFreshnessPolicy.resolve(0, "Failed", false, true)
        )
    }

    @Test
    fun completedWithErrorsIsOutdatedWhenPreviousIndexExists() {
        assertEquals(
            OfflineIndexState.OUTDATED,
            OfflineIndexFreshnessPolicy.resolve(12, "Completed With Errors", true, true)
        )
    }

    @Test
    fun cancelledFirstScanIsSyncFailed() {
        assertEquals(
            OfflineIndexState.SYNC_FAILED,
            OfflineIndexFreshnessPolicy.resolve(0, "Cancelled", false, true)
        )
    }

    @Test
    fun legacyInventoryWithoutScanHistoryIsOutdated() {
        assertEquals(
            OfflineIndexState.OUTDATED,
            OfflineIndexFreshnessPolicy.resolve(5, null, false, true)
        )
    }

    @Test
    fun negativeInventoryCountIsTreatedAsEmpty() {
        assertEquals(
            OfflineIndexState.EMPTY,
            OfflineIndexFreshnessPolicy.resolve(-1, null, false, true)
        )
    }
}
