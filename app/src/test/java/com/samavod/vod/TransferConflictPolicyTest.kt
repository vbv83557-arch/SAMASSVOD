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
    fun renameSeesPaddedDestinationAndCurrentSpellings() {
        // A padded listing name is the same destination: renaming onto its
        // trimmed twin, or "renaming" the padded current name to itself,
        // must be rejected instead of proceeding into a collision.
        assertEquals(
            TransferConflictResolution.Reject("The chosen destination name already exists"),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie-copy.mkv"),
                setOf("movie.mkv", " movie-copy.mkv ")
            )
        )
        assertEquals(
            TransferConflictResolution.Reject("Choose a name different from the conflicting destination"),
            TransferConflictPolicy.resolve(
                " movie.mkv ",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "MOVIE.MKV"),
                setOf(" movie.mkv ")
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

class TransferRenamePlannerTest {
    @Test
    fun suggestsSequentialNamePreservingExtension() {
        assertEquals("movie (1).mkv",
            TransferRenamePlanner.suggestAvailableName("movie.mkv", setOf("movie.mkv")))
        assertEquals("movie (3).mkv",
            TransferRenamePlanner.suggestAvailableName("movie.mkv",
                setOf("movie.mkv", "movie (1).mkv", "MOVIE (2).MKV")))
    }

    @Test
    fun freeNameIsReturnedUnchanged() {
        assertEquals("new.mkv", TransferRenamePlanner.suggestAvailableName("new.mkv", setOf("old.mkv")))
    }

    @Test
    fun handlesNoExtensionAndHiddenAndMultiDotNames() {
        assertEquals("folder (1)", TransferRenamePlanner.suggestAvailableName("folder", setOf("folder")))
        assertEquals(".hidden (1)", TransferRenamePlanner.suggestAvailableName(".hidden", setOf(".hidden")))
        assertEquals("archive.tar (1).gz",
            TransferRenamePlanner.suggestAvailableName("archive.tar.gz", setOf("archive.tar.gz")))
    }

    @Test
    fun paddedTakenSpellingsAreNotSuggestedAgain() {
        assertEquals("movie (2).mkv",
            TransferRenamePlanner.suggestAvailableName("movie.mkv",
                setOf(" movie.mkv ", "movie (1).mkv ")))
        assertEquals(
            listOf("a (1).txt", "a (2).txt"),
            TransferRenamePlanner.planBatchNames(
                listOf("a.txt", "a.txt"), setOf(" a.txt ")))
    }

    @Test
    fun batchPlanningReservesEachPlannedName() {
        assertEquals(
            listOf("a (1).txt", "a (2).txt", "b.txt"),
            TransferRenamePlanner.planBatchNames(
                listOf("a.txt", "a.txt", "b.txt"), setOf("a.txt"))
        )
    }
}
