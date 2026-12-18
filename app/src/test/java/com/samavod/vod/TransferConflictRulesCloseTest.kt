package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 113 closure: every conflict decision end to end in the invisible
 * layer — preflight classification, one bulk choice planned for the whole
 * batch, the runtime resolver the engine consults, and the final policy
 * resolution — for replace / skip / rename (keep both) / cancel, across
 * file/file, file/folder, folder/file and folder/folder, and duplicate
 * selected names. No MainActivity, no network.
 */
class TransferConflictRulesCloseTest {

    private fun entry(name: String, path: String, isDir: Boolean = false) =
        RemoteEntry(name, path, isDir, if (isDir) 0L else 1L, "")

    private fun file(name: String, path: String) = FileItem(name, path, false, 1L, "")
    private fun folder(name: String, path: String) = FileItem(name, path, true, 0L, "")

    @Test
    fun preflightClassifiesDestinationAndDuplicateConflicts() {
        val preflight = BulkTransferPreflightPolicy.evaluate(
            items = listOf(
                entry("free.mkv", "/a/free.mkv"),
                entry("movie.mkv", "/a/movie.mkv"),
                entry("clip.mp4", "/a/clip.mp4"),
                entry("CLIP.MP4", "/b/clip.mp4")
            ),
            existingNames = setOf("movie.mkv")
        )
        assertEquals(listOf("free.mkv"), preflight.allowed.map { it.name })
        assertEquals(
            listOf(
                BulkTransferConflictReason.DESTINATION_EXISTS,
                BulkTransferConflictReason.DUPLICATE_SELECTION,
                BulkTransferConflictReason.DUPLICATE_SELECTION
            ),
            preflight.conflicts.map { it.reason }
        )
    }

    @Test
    fun bulkReplaceNeverPlansFolderSourceOrKnownFolderDestination() {
        val conflicts = listOf(
            BulkTransferConflict(entry("Season", "/a/Season", isDir = true), BulkTransferConflictReason.DESTINATION_EXISTS),
            BulkTransferConflict(entry("movie.mkv", "/a/movie.mkv"), BulkTransferConflictReason.DESTINATION_EXISTS),
            BulkTransferConflict(entry("poster.jpg", "/a/poster.jpg"), BulkTransferConflictReason.DESTINATION_EXISTS)
        )
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = conflicts,
            destinationNames = setOf("Season", "movie.mkv", "poster.jpg"),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true,
            destinationIsDirectory = mapOf("season" to true, "movie.mkv" to true, "poster.jpg" to false)
        )
        assertEquals(
            listOf(
                BulkConflictDisposition.SKIP,
                BulkConflictDisposition.SKIP,
                BulkConflictDisposition.REPLACE_EXISTING
            ),
            plan.entries.map { it.disposition }
        )
        // Without destination kinds the folder source still never replaces,
        // and a plain file-over-file replace still plans as before.
        val noKinds = BulkTransferConflictPolicy.plan(
            conflicts = conflicts,
            destinationNames = setOf("Season", "movie.mkv", "poster.jpg"),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )
        assertEquals(BulkConflictDisposition.SKIP, noKinds.entries[0].disposition)
        assertEquals(BulkConflictDisposition.REPLACE_EXISTING, noKinds.entries[2].disposition)
    }

    @Test
    fun keepBothRenameReservesAcrossDestinationAllowedAndDuplicates() {
        val preflight = BulkTransferPreflightPolicy.evaluate(
            items = listOf(
                entry("movie.mkv", "/a/movie.mkv"),
                entry("movie.mkv", "/b/movie.mkv"),
                entry("clip.mp4", "/a/clip.mp4"),
                entry("clip.mp4", "/b/clip.mp4")
            ),
            existingNames = setOf("movie.mkv", "movie (1).mkv")
        )
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = preflight.conflicts,
            destinationNames = setOf("movie.mkv", "movie (1).mkv"),
            allowedNames = preflight.allowed.map { it.name }.toSet(),
            action = TransferConflictAction.RENAME
        )
        val targets = plan.entries.map { it.targetName }
        assertEquals(
            listOf("movie (2).mkv", "movie (3).mkv", "clip.mp4", "clip (1).mp4"),
            targets
        )
        // Keep both: no planned name collides with destination or a sibling plan.
        val keys = targets.map { TransferConflictPolicy.nameKey(it.orEmpty()) }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(plan.entries.all { it.executable })
    }

    @Test
    fun everyKindAndActionResolvesSafelyThroughResolverAndPolicy() {
        val sources = listOf(file("item", "/src/item"), folder("item", "/src/item"))
        val existing = listOf(file("item", "/dst/item"), folder("item", "/dst/item"))
        for (source in sources) {
            for (dest in existing) {
                val kind = TransferConflictKindPolicy.classify(source.isDirectory, dest.isDirectory)

                // Skip and cancel are always non-mutating outcomes.
                assertEquals(
                    TransferConflictResolution.Skip,
                    TransferConflictPolicy.resolve(
                        dest.name,
                        BulkTransferConflictResolver(TransferConflictAction.SKIP).decide(source, dest),
                        setOf(dest.name)
                    )
                )
                assertEquals(
                    TransferConflictResolution.Cancel,
                    TransferConflictPolicy.resolve(
                        dest.name,
                        BulkTransferConflictResolver(TransferConflictAction.CANCEL).decide(source, dest),
                        setOf(dest.name)
                    )
                )

                // Rename (keep both) proceeds under a fresh name for every kind.
                val renameDecision =
                    BulkTransferConflictResolver(TransferConflictAction.RENAME).decide(source, dest)
                val renamed = TransferConflictPolicy.resolve(dest.name, renameDecision, setOf(dest.name))
                assertTrue(renamed is TransferConflictResolution.Proceed)
                renamed as TransferConflictResolution.Proceed
                assertFalse(renamed.replaceExisting)
                assertEquals("item (1)", renamed.targetName)

                // Confirmed replace proceeds only file-over-file; every
                // folder-involved kind degrades to skip at the resolver and
                // is rejected by the kind guard the engine now applies.
                val replaceDecision = BulkTransferConflictResolver(
                    TransferConflictAction.REPLACE, replaceConfirmed = true
                ).decide(source, dest)
                if (kind == TransferConflictKind.FILE_OVER_FILE) {
                    assertEquals(
                        TransferConflictResolution.Proceed("item", replaceExisting = true),
                        TransferConflictPolicy.resolve(dest.name, replaceDecision, setOf(dest.name))
                    )
                } else {
                    assertEquals(TransferConflictAction.SKIP, replaceDecision.action)
                    assertTrue(
                        TransferConflictKindPolicy.guard(
                            kind,
                            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
                        ) is TransferConflictResolution.Reject
                    )
                }

                // Unconfirmed replace never proceeds, whatever the kind.
                val unconfirmed = BulkTransferConflictResolver(
                    TransferConflictAction.REPLACE, replaceConfirmed = false
                ).decide(source, dest)
                assertEquals(TransferConflictAction.SKIP, unconfirmed.action)
                assertTrue(
                    TransferConflictPolicy.resolve(
                        dest.name,
                        TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = false),
                        setOf(dest.name)
                    ) is TransferConflictResolution.Reject
                )
            }
        }
    }

    @Test
    fun manualRenameOntoExistingOrSameNameIsRejected() {
        assertTrue(
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = " MOVIE.mkv "),
                setOf("movie.mkv")
            ) is TransferConflictResolution.Reject
        )
        assertTrue(
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "poster.jpg"),
                setOf("movie.mkv", "poster.jpg")
            ) is TransferConflictResolution.Reject
        )
        assertEquals(
            TransferConflictResolution.Proceed("movie-copy.mkv", replaceExisting = false),
            TransferConflictPolicy.resolve(
                "movie.mkv",
                TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie-copy.mkv"),
                setOf("movie.mkv")
            )
        )
    }

    @Test
    fun bulkCancelAndSkipPlanNothingExecutable() {
        val conflicts = listOf(
            BulkTransferConflict(entry("movie.mkv", "/a/movie.mkv"), BulkTransferConflictReason.DESTINATION_EXISTS),
            BulkTransferConflict(entry("clip.mp4", "/a/clip.mp4"), BulkTransferConflictReason.DUPLICATE_SELECTION)
        )
        val cancelled = BulkTransferConflictPolicy.plan(
            conflicts, setOf("movie.mkv"), action = TransferConflictAction.CANCEL
        )
        assertTrue(cancelled.cancelled)
        assertTrue(cancelled.executable.isEmpty())

        val skipped = BulkTransferConflictPolicy.plan(
            conflicts, setOf("movie.mkv"), action = TransferConflictAction.SKIP
        )
        assertFalse(skipped.cancelled)
        assertEquals(2, skipped.skipped.size)
        assertTrue(skipped.executable.isEmpty())
    }
}
