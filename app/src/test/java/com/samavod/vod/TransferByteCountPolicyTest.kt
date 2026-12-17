package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferByteCountPolicyTest {
    @Test fun exactCountMatchesAndMayProceed() {
        assertEquals(
            TransferByteCountPolicy.Verdict.MATCH,
            TransferByteCountPolicy.verdict(counted = 1024, expected = 1024)
        )
        assertTrue(TransferByteCountPolicy.mayProceed(counted = 1024, expected = 1024))
        assertFalse(TransferByteCountPolicy.exceeds(counted = 1024, expected = 1024))
    }

    @Test fun truncatedDownloadIsRejected() {
        assertEquals(
            TransferByteCountPolicy.Verdict.TRUNCATED,
            TransferByteCountPolicy.verdict(counted = 512, expected = 1024)
        )
        assertFalse(TransferByteCountPolicy.mayProceed(counted = 512, expected = 1024))
    }

    @Test fun overflowAbortsEarlyAndIsRejected() {
        assertTrue(TransferByteCountPolicy.exceeds(counted = 1025, expected = 1024))
        assertEquals(
            TransferByteCountPolicy.Verdict.OVERFLOW,
            TransferByteCountPolicy.verdict(counted = 2048, expected = 1024)
        )
        assertFalse(TransferByteCountPolicy.mayProceed(counted = 2048, expected = 1024))
    }

    @Test fun emptyFileMatchesZeroExpected() {
        assertEquals(
            TransferByteCountPolicy.Verdict.MATCH,
            TransferByteCountPolicy.verdict(counted = 0, expected = 0)
        )
        assertTrue(TransferByteCountPolicy.exceeds(counted = 1, expected = 0))
    }

    @Test fun unknownListedSizeDefersToLaterSizeVerification() {
        assertEquals(
            TransferByteCountPolicy.Verdict.UNKNOWN_EXPECTED,
            TransferByteCountPolicy.verdict(counted = 512, expected = -1)
        )
        assertTrue(TransferByteCountPolicy.mayProceed(counted = 512, expected = -1))
        assertFalse(TransferByteCountPolicy.exceeds(counted = 512, expected = -1))
    }
}
