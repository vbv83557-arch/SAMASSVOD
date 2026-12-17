package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenListRepositoryDeleteRetryTest {
    @Test fun missingItemAfterDeleteFailureIsAcceptedAsCompleted() {
        val result=resolveDeleteAfterPresenceCheck(
            ApiResult.Failure("item does not exist"),
            ApiResult.Success(false)
        )
        assertEquals(ApiResult.Success(Unit),result)
    }

    @Test fun existingItemKeepsOriginalDeleteFailure() {
        val failure=ApiResult.Failure("permission denied")
        val result=resolveDeleteAfterPresenceCheck(failure,ApiResult.Success(true))
        assertTrue(result is ApiResult.Failure)
        assertEquals("permission denied",(result as ApiResult.Failure).message)
    }

    @Test fun failedPresenceCheckDoesNotHideOriginalDeleteFailure() {
        val failure=ApiResult.Failure("delete failed")
        val result=resolveDeleteAfterPresenceCheck(failure,ApiResult.Failure("listing unavailable"))
        assertTrue(result is ApiResult.Failure)
        assertEquals("delete failed",(result as ApiResult.Failure).message)
    }

    @Test fun presenceCheckSeesTwinNameSpellings() {
        // Padded / case-folded spellings of the same entry are present,
        // so a failed delete is never accepted as completed.
        assertTrue(listingContainsName(listOf(" movie.mkv "), "movie.mkv"))
        assertTrue(listingContainsName(listOf("Movie.MKV"), " movie.mkv"))
        assertTrue(listingContainsName(listOf("other.mkv", "movie.mkv"), "movie.mkv"))
        // A genuinely different or blank name is absent.
        assertFalse(listingContainsName(listOf("other.mkv"), "movie.mkv"))
        assertFalse(listingContainsName(listOf("movie.mkv"), "  "))
        assertFalse(listingContainsName(emptyList(), "movie.mkv"))
    }
}
