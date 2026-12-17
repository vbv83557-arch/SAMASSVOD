package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferSourceExistencePolicyTest {
    @Test fun exactNameStillPresent() {
        assertTrue(TransferSourceExistencePolicy.stillPresent(listOf("other.mkv", "Movie.mkv"), "Movie.mkv"))
    }

    @Test fun caseVariantSiblingIsNotTheDeletedItem() {
        assertFalse(TransferSourceExistencePolicy.stillPresent(listOf("movie.mkv"), "Movie.mkv"))
        assertFalse(TransferSourceExistencePolicy.stillPresent(listOf("MOVIE.MKV"), "Movie.mkv"))
    }

    @Test fun absentOrEmptyListingProvesNothingPresent() {
        assertFalse(TransferSourceExistencePolicy.stillPresent(emptyList(), "Movie.mkv"))
        assertFalse(TransferSourceExistencePolicy.stillPresent(listOf("Movie.mkv.bak"), "Movie.mkv"))
    }

    @Test fun arabicAndSpacedNamesMatchExactlyOnly() {
        assertTrue(TransferSourceExistencePolicy.stillPresent(listOf("فيلم ١.mkv"), "فيلم ١.mkv"))
        assertFalse(TransferSourceExistencePolicy.stillPresent(listOf("فيلم ١ .mkv"), "فيلم ١.mkv"))
    }
}
