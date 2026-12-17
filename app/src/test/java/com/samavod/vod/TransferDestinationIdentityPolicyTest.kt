package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferDestinationIdentityPolicyTest {
    @Test fun matchingFileAtExpectedSizeVerifies() {
        assertEquals(
            TransferDestinationIdentity.VERIFIED,
            TransferDestinationIdentityPolicy.decide("movie.mkv", 3L, "movie.mkv", false, 3L)
        )
    }

    @Test fun directoryDoesNotVerifyAsEmptyFile() {
        // Both report size 0; kind is the only distinguishing evidence.
        assertEquals(
            TransferDestinationIdentity.WRONG_KIND,
            TransferDestinationIdentityPolicy.decide("empty.txt", 0L, "empty.txt", true, 0L)
        )
    }

    @Test fun blankOrDifferentNameDoesNotVerify() {
        // Malformed OpenList payloads parse to name="" with size 0.
        assertEquals(
            TransferDestinationIdentity.WRONG_NAME,
            TransferDestinationIdentityPolicy.decide("empty.txt", 0L, "", false, 0L)
        )
        assertEquals(
            TransferDestinationIdentity.WRONG_NAME,
            TransferDestinationIdentityPolicy.decide("movie.mkv", 3L, "other.mkv", false, 3L)
        )
    }

    @Test fun caseVariantNameVerifiesLikeDestinationLookup() {
        assertEquals(
            TransferDestinationIdentity.VERIFIED,
            TransferDestinationIdentityPolicy.decide("Movie.mkv", 3L, "movie.mkv", false, 3L)
        )
    }

    @Test fun sizeMismatchStillRejected() {
        assertEquals(
            TransferDestinationIdentity.SIZE_MISMATCH,
            TransferDestinationIdentityPolicy.decide("movie.mkv", 3L, "movie.mkv", false, 2L)
        )
    }

    @Test fun folderMustBeListableToVerify() {
        assertTrue(TransferDestinationIdentityPolicy.folderVerified(true))
        assertFalse(TransferDestinationIdentityPolicy.folderVerified(false))
    }
}
