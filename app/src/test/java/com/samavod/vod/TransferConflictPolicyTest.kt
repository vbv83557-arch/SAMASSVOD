package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferConflictPolicyTest {
    @Test
    fun replacementRequiresExplicitConfirmation() {
        assertEquals(
            TransferConflictResolution.Reject("Replacing an existing destination requires explicit confirmation"),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.REPLACE),
                setOf("movie.mkv")
            )
        )
        assertEquals(
            TransferConflictResolution.Proceed("movie.mkv", replaceExisting = true),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
                setOf("movie.mkv")
            )
        )
    }

    @Test
    fun skipAndCancelAreExplicitNonMutatingOutcomes() {
        assertEquals(
            TransferConflictResolution.Skip,
            TransferConflictPolicy.resolve("movie.mkv", TransferConflictDecision(TransferConflictAction.SKIP), setOf("movie.mkv"))
        )
        assertEquals(
            TransferConflictResolution.Cancel,
            TransferConflictPolicy.resolve("movie.mkv", TransferConflictDecision(TransferConflictAction.CANCEL), setOf("movie.mkv"))
        )
    }

    @Test
    fun renameRequiresSafeUniqueName() {
        assertEquals(
            TransferConflictResolution.Proceed("movie-copy.mkv", replaceExisting = false),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie-copy.mkv"),
                setOf("movie.mkv")
            )
        )
        assertEquals(
            TransferConflictResolution.Reject("The chosen destination name already exists"),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "MOVIE-COPY.MKV"),
                setOf("movie.mkv", "movie-copy.mkv")
            )
        )
    }

    @Test
    fun renameRejectsPathSegmentsAndControlCharacters() {
        listOf("../movie.mkv", "folder/movie.mkv", "folder\\\\movie.mkv", "bad\\nname.mkv", ".", "..", "").forEach { name ->
            assertEquals(
                TransferConflictResolution.Reject("The replacement name is invalid"),
                TransferConflictPolicy.resolve(
                    "movie.mkv",
                    TransferConflictDecision(TransferConflictAction.RENAME, newName = name),
                    setOf("movie.mkv")
                )
            )
        }
    }
}
