package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferDestinationRecheckPolicyTest {
    @Test fun unchangedFileDestinationAllowsSourceDeletion() {
        val recheck = TransferDestinationRecheckPolicy.decide(false, 10, true, false, 10)
        assertEquals(TransferDestinationRecheck.VERIFIED, recheck)
        assertTrue(TransferDestinationRecheckPolicy.mayDeleteSource(recheck))
    }

    @Test fun sizeOnlyCheckPassesWhenNoComparableHash() {
        assertEquals(
            TransferDestinationRecheck.VERIFIED,
            TransferDestinationRecheckPolicy.decide(false, 10, null, false, 10)
        )
    }

    @Test fun missingDestinationRetainsSource() {
        val recheck = TransferDestinationRecheckPolicy.decide(false, 10, null, null, null)
        assertEquals(TransferDestinationRecheck.MISSING, recheck)
        assertFalse(TransferDestinationRecheckPolicy.mayDeleteSource(recheck))
    }

    @Test fun replacedDestinationRetainsSource() {
        assertEquals(
            TransferDestinationRecheck.CHANGED,
            TransferDestinationRecheckPolicy.decide(false, 10, null, false, 4)
        )
        assertEquals(
            TransferDestinationRecheck.CHANGED,
            TransferDestinationRecheckPolicy.decide(false, 10, false, false, 10)
        )
        assertEquals(
            TransferDestinationRecheck.CHANGED,
            TransferDestinationRecheckPolicy.decide(false, 10, null, true, 0)
        )
    }

    @Test fun directoryRecheckOnlyNeedsTheFolderItself() {
        assertEquals(
            TransferDestinationRecheck.VERIFIED,
            TransferDestinationRecheckPolicy.decide(true, 0, null, true, 0)
        )
        assertEquals(
            TransferDestinationRecheck.MISSING,
            TransferDestinationRecheckPolicy.decide(true, 0, null, null, null)
        )
        assertEquals(
            TransferDestinationRecheck.CHANGED,
            TransferDestinationRecheckPolicy.decide(true, 0, null, false, 3)
        )
    }

    @Test fun unverifiableNeverDeletesSource() {
        assertFalse(TransferDestinationRecheckPolicy.mayDeleteSource(TransferDestinationRecheck.UNVERIFIABLE))
    }
}
