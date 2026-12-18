package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkTransferConflictPolicyTest {

    private fun conflict(
        name: String,
        path: String,
        reason: BulkTransferConflictReason
    ) = BulkTransferConflict(RemoteEntry(name, path, false, 1L, ""), reason)

    private fun destination(name: String, path: String = "/src/$name") =
        conflict(name, path, BulkTransferConflictReason.DESTINATION_EXISTS)

    private fun duplicate(name: String, path: String) =
        conflict(name, path, BulkTransferConflictReason.DUPLICATE_SELECTION)

    @Test
    fun renamePlansEveryConflictReservingNamesCaseInsensitively() {
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("movie.mkv", "/a/movie.mkv"), destination("MOVIE.MKV", "/b/movie.mkv")),
            destinationNames = setOf("movie.mkv"),
            allowedNames = setOf("movie (1).mkv"),
            action = TransferConflictAction.RENAME
        )

        assertEquals(
            listOf("movie (2).mkv", "MOVIE (3).MKV"),
            plan.entries.map { it.targetName }
        )
        assertTrue(plan.entries.all {
            it.disposition == BulkConflictDisposition.PROCEED_RENAMED && it.executable
        })
    }

    @Test
    fun renameKeepsFirstDuplicateNameAndRenamesTheRest() {
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(
                duplicate("clip.mp4", "/a/clip.mp4"),
                duplicate("clip.mp4", "/b/clip.mp4"),
                duplicate("CLIP.MP4", "/c/clip.mp4")
            ),
            destinationNames = emptySet(),
            action = TransferConflictAction.RENAME
        )

        assertEquals(
            listOf(
                BulkConflictDisposition.PROCEED_ORIGINAL,
                BulkConflictDisposition.PROCEED_RENAMED,
                BulkConflictDisposition.PROCEED_RENAMED
            ),
            plan.entries.map { it.disposition }
        )
        assertEquals(
            listOf("clip.mp4", "clip (1).mp4", "CLIP (2).MP4"),
            plan.entries.map { it.targetName }
        )
    }

    @Test
    fun replaceNeedsExplicitConfirmationAndNeverAppliesToDuplicates() {
        val conflicts = listOf(
            destination("movie.mkv"),
            duplicate("clip.mp4", "/a/clip.mp4"),
            duplicate("clip.mp4", "/b/clip.mp4")
        )

        val unconfirmed = BulkTransferConflictPolicy.plan(
            conflicts, setOf("movie.mkv"), action = TransferConflictAction.REPLACE
        )
        assertTrue(unconfirmed.entries.all {
            it.disposition == BulkConflictDisposition.SKIP && !it.executable
        })

        val confirmed = BulkTransferConflictPolicy.plan(
            conflicts, setOf("movie.mkv"),
            action = TransferConflictAction.REPLACE, replaceConfirmed = true
        )
        assertEquals(
            listOf(
                BulkConflictDisposition.REPLACE_EXISTING,
                BulkConflictDisposition.SKIP,
                BulkConflictDisposition.SKIP
            ),
            confirmed.entries.map { it.disposition }
        )
        assertEquals("movie.mkv", confirmed.entries.first().targetName)
    }

    @Test
    fun confirmedReplaceOnlyReplacesEachDestinationNameOnce() {
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(
                destination("movie.mkv", "/a/movie.mkv"),
                destination("MOVIE.MKV", "/b/movie.mkv")
            ),
            destinationNames = setOf("movie.mkv"),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )

        // The second item must not replace the first one just transferred.
        assertEquals(
            listOf(BulkConflictDisposition.REPLACE_EXISTING, BulkConflictDisposition.SKIP),
            plan.entries.map { it.disposition }
        )
    }

    @Test
    fun skipAndCancelApplyToTheWholeBatch() {
        val conflicts = listOf(destination("a.txt"), duplicate("b.txt", "/x/b.txt"))

        val skipped = BulkTransferConflictPolicy.plan(
            conflicts, setOf("a.txt"), action = TransferConflictAction.SKIP
        )
        assertEquals(2, skipped.skipped.size)
        assertFalse(skipped.cancelled)

        val cancelled = BulkTransferConflictPolicy.plan(
            conflicts, setOf("a.txt"), action = TransferConflictAction.CANCEL
        )
        assertTrue(cancelled.cancelled)
        assertTrue(cancelled.executable.isEmpty())
    }

    @Test
    fun renameSkipsUnsafeNamesInsteadOfFailingTheBatch() {
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("bad/name.mkv"), destination("ok.mkv")),
            destinationNames = setOf("bad/name.mkv", "ok.mkv"),
            action = TransferConflictAction.RENAME
        )

        assertEquals(
            listOf(BulkConflictDisposition.SKIP, BulkConflictDisposition.PROCEED_RENAMED),
            plan.entries.map { it.disposition }
        )
        assertEquals("ok (1).mkv", plan.entries[1].targetName)
    }

    @Test
    fun restoredChoiceNeverResumesIntoReplaceWithoutStoredConfirmation() {
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction(null))
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction("bogus"))
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction("REPLACE"))
        assertEquals(
            TransferConflictAction.REPLACE,
            BulkTransferConflictPolicy.restoredAction("replace", replaceConfirmed = true)
        )
        assertEquals(TransferConflictAction.RENAME, BulkTransferConflictPolicy.restoredAction("RENAME"))
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction("SKIP"))
    }

    @Test
    fun runtimeResolverAppliesTheSameChoiceAndReservesSuggestedNames() {
        val item = FileItem("movie.mkv", "/src/movie.mkv", false, 1L, "")
        val existing = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")

        val rename = BulkTransferConflictResolver(
            TransferConflictAction.RENAME, initiallyTaken = setOf("movie (1).mkv")
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie (2).mkv"),
            rename.decide(item, existing)
        )
        // The next conflict (e.g. a folder child) gets a different name.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie (3).mkv"),
            rename.decide(item, existing)
        )

        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            BulkTransferConflictResolver(TransferConflictAction.REPLACE).decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
            BulkTransferConflictResolver(
                TransferConflictAction.REPLACE, replaceConfirmed = true
            ).decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            BulkTransferConflictResolver(TransferConflictAction.SKIP).decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.CANCEL),
            BulkTransferConflictResolver(TransferConflictAction.CANCEL).decide(item, existing)
        )
    }

    @Test
    fun runtimeResolverReplaceDegradesToSkipForFolderKindsEvenWhenConfirmed() {
        val file = FileItem("movie.mkv", "/src/movie.mkv", false, 1L, "")
        val folder = FileItem("movie.mkv", "/src/movie.mkv", true, 0L, "")
        val existingFile = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")
        val existingFolder = FileItem("movie.mkv", "/dst/movie.mkv", true, 0L, "")
        val resolver = {
            BulkTransferConflictResolver(
                TransferConflictAction.REPLACE, replaceConfirmed = true
            )
        }
        // Folder over file, file over folder, folder over folder: skip.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver().decide(folder, existingFile)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver().decide(file, existingFolder)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver().decide(folder, existingFolder)
        )
        // File over file with confirmation still replaces.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
            resolver().decide(file, existingFile)
        )
    }
}
