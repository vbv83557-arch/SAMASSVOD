package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferListingPaginationPolicyTest {
    private fun decide(page: Int, returned: Int, total: Int) =
        TransferListingPaginationPolicy.decide(page, 100, returned, total)

    @Test fun fullPageProbesFurtherEvenWhenTotalClaimsDone() {
        // A lying/stale total must not hide entries beyond a full page.
        assertEquals(TransferListingPaginationPolicy.Decision.MORE, decide(1, 100, 100))
        assertEquals(TransferListingPaginationPolicy.Decision.MORE, decide(2, 100, 150))
    }

    @Test fun shortPageCompletesWhenTotalCovered() {
        assertEquals(TransferListingPaginationPolicy.Decision.COMPLETE, decide(1, 3, 3))
        assertEquals(TransferListingPaginationPolicy.Decision.COMPLETE, decide(2, 0, 100))
        // Total understating what already arrived still ends on a short page.
        assertEquals(TransferListingPaginationPolicy.Decision.COMPLETE, decide(1, 3, 1))
    }

    @Test fun shortPageBeforeClaimedTotalIsInconsistent() {
        assertEquals(TransferListingPaginationPolicy.Decision.INCONSISTENT, decide(1, 3, 250))
        assertEquals(TransferListingPaginationPolicy.Decision.INCONSISTENT, decide(2, 0, 250))
    }

    @Test fun oversizedPageOnlyCompletesWhenTotalCovered() {
        assertEquals(TransferListingPaginationPolicy.Decision.COMPLETE, decide(1, 250, 250))
        assertEquals(TransferListingPaginationPolicy.Decision.INCONSISTENT, decide(1, 250, 900))
    }

    @Test fun fullPageAtCapIsTooLargeNotComplete() {
        assertEquals(
            TransferListingPaginationPolicy.Decision.TOO_LARGE,
            decide(TransferListingPaginationPolicy.MAX_PAGES, 100, 100_000)
        )
    }
}
