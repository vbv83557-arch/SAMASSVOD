package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 42 (named extension after the six of map 262): deep edges of
 * [BulkTransferConflictPolicy] and [BulkTransferConflictResolver] beyond
 * BulkTransferConflictPolicyTest — padded-name identity, replace ordering,
 * restored-choice spelling, empty batches, and runtime-resolver repeats.
 * The defects this file originally pinned are fixed; the assertions
 * below pin the corrected behaviour.
 */
class BulkTransferConflictPolicyDeepTest {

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
    fun emptyBatchPlansEmptyForEveryActionIncludingCancel() {
        for (action in TransferConflictAction.values()) {
            val plan = BulkTransferConflictPolicy.plan(
                conflicts = emptyList(),
                destinationNames = setOf("movie.mkv"),
                action = action,
                replaceConfirmed = true
            )
            assertTrue(action.name, plan.entries.isEmpty())
            assertTrue(action.name, plan.executable.isEmpty())
            assertTrue(action.name, plan.skipped.isEmpty())
            // No conflict, so even CANCEL reports not-cancelled.
            assertFalse(action.name, plan.cancelled)
        }
    }

    @Test
    fun skipAndCancelEntriesCarryNoTargetNameAndAreNotExecutable() {
        val conflicts = listOf(destination("a.txt"), duplicate("b.txt", "/x/b.txt"))
        for (action in listOf(TransferConflictAction.SKIP, TransferConflictAction.CANCEL)) {
            val plan = BulkTransferConflictPolicy.plan(conflicts, setOf("a.txt"), action = action)
            assertTrue(plan.entries.all { it.targetName == null && !it.executable })
        }
    }

    @Test
    fun paddedDestinationNameReservesTheTrimmedNameInRenamePlan() {
        // Fixed: plan() reserves taken names by nameKey (trim +
        // lowercase), so a destination listed padded reserves its
        // trimmed name and the conflict is renamed instead of
        // proceeding under its original name into that collision.
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("movie.mkv")),
            destinationNames = setOf(" movie.mkv "),
            action = TransferConflictAction.RENAME
        )
        assertEquals(BulkConflictDisposition.PROCEED_RENAMED, plan.entries.single().disposition)
        assertEquals("movie (1).mkv", plan.entries.single().targetName)

        // The mirror image: a padded conflict name is the same name
        // as its trimmed form and is renamed, padding dropped.
        val paddedConflict = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination(" movie.mkv ")),
            destinationNames = setOf("movie.mkv"),
            action = TransferConflictAction.RENAME
        )
        assertEquals(
            BulkConflictDisposition.PROCEED_RENAMED,
            paddedConflict.entries.single().disposition
        )
        assertEquals("movie (1).mkv", paddedConflict.entries.single().targetName)

        // A padded allowed name reserves its trimmed name too.
        val paddedAllowed = BulkTransferConflictPolicy.plan(
            conflicts = listOf(duplicate("clip.mp4", "/a/clip.mp4")),
            destinationNames = emptySet(),
            allowedNames = setOf(" clip.mp4 "),
            action = TransferConflictAction.RENAME
        )
        assertEquals(
            BulkConflictDisposition.PROCEED_RENAMED,
            paddedAllowed.entries.single().disposition
        )
        assertEquals("clip (1).mp4", paddedAllowed.entries.single().targetName)
    }

    @Test
    fun paddedAllowedNameStillBlocksThePlannerSuggestion() {
        // The planner re-keys taken names with nameKey (trim + lowercase),
        // so a padded allowed name does block its trimmed suggestion even
        // though plan()'s own taken set kept the padding.
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("movie.mkv")),
            destinationNames = setOf("movie.mkv"),
            allowedNames = setOf(" movie (1).mkv "),
            action = TransferConflictAction.RENAME
        )
        assertEquals("movie (2).mkv", plan.entries.single().targetName)
        assertEquals(BulkConflictDisposition.PROCEED_RENAMED, plan.entries.single().disposition)
    }

    @Test
    fun skippedDuplicateDoesNotConsumeTheOneReplaceSlotForItsName() {
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(
                duplicate("movie.mkv", "/a/movie.mkv"),
                destination("movie.mkv", "/b/movie.mkv"),
                destination("MOVIE.MKV", "/c/movie.mkv")
            ),
            destinationNames = setOf("movie.mkv"),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )
        assertEquals(
            listOf(
                BulkConflictDisposition.SKIP,
                BulkConflictDisposition.REPLACE_EXISTING,
                BulkConflictDisposition.SKIP
            ),
            plan.entries.map { it.disposition }
        )
        assertEquals(1, plan.executable.size)
        assertEquals(2, plan.skipped.size)
        assertFalse(plan.cancelled)
    }

    @Test
    fun confirmedReplaceVerifiesTheNameExistsAtDestination() {
        // Fixed: a confirmed replace is accepted only when the name
        // actually exists at the destination (by nameKey); a ghost
        // DESTINATION_EXISTS entry degrades to SKIP.
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("ghost.mkv")),
            destinationNames = emptySet(),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )
        assertEquals(BulkConflictDisposition.SKIP, plan.entries.single().disposition)
        assertEquals(null, plan.entries.single().targetName)

        // Existence is by trimmed, case-folded name, and a ghost entry
        // does not disturb a real replace later in the batch.
        val mixed = BulkTransferConflictPolicy.plan(
            conflicts = listOf(
                destination("ghost.mkv", "/a/ghost.mkv"),
                destination("movie.mkv", "/b/movie.mkv")
            ),
            destinationNames = setOf(" MOVIE.MKV "),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )
        assertEquals(
            listOf(
                BulkConflictDisposition.SKIP,
                BulkConflictDisposition.REPLACE_EXISTING
            ),
            mixed.entries.map { it.disposition }
        )
    }

    @Test
    fun restoredActionTrimsAndCaseFoldsButUnknownStaysSkip() {
        assertEquals(
            TransferConflictAction.CANCEL,
            BulkTransferConflictPolicy.restoredAction(" cancel ")
        )
        assertEquals(
            TransferConflictAction.RENAME,
            BulkTransferConflictPolicy.restoredAction("Rename ")
        )
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction(""))
        assertEquals(TransferConflictAction.SKIP, BulkTransferConflictPolicy.restoredAction("   "))
        assertEquals(
            TransferConflictAction.SKIP,
            BulkTransferConflictPolicy.restoredAction("REPLACE ")
        )
        assertEquals(
            TransferConflictAction.REPLACE,
            BulkTransferConflictPolicy.restoredAction(" replace ", replaceConfirmed = true)
        )
        // A stored confirmation never upgrades an unknown value.
        assertEquals(
            TransferConflictAction.SKIP,
            BulkTransferConflictPolicy.restoredAction("overwrite", replaceConfirmed = true)
        )
    }

    @Test
    fun runtimeResolverReplaceHasAOncePerNameGuard() {
        // Fixed: like plan(), the runtime resolver remembers replaced
        // names (by nameKey), so a second same-name conflict at
        // execution time skips instead of replacing again — including
        // the item the first decision just transferred.
        val resolver = BulkTransferConflictResolver(
            TransferConflictAction.REPLACE, replaceConfirmed = true
        )
        val item = FileItem("movie.mkv", "/src/movie.mkv", false, 1L, "")
        val existing = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")
        assertEquals(
            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
            resolver.decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver.decide(item, existing)
        )
        // Case/padding variants of the same name are the same slot.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver.decide(item, FileItem(" MOVIE.MKV ", "/dst2/movie.mkv", false, 1L, ""))
        )
        // A different name may still replace once.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
            resolver.decide(item, FileItem("other.mkv", "/dst/other.mkv", false, 1L, ""))
        )
    }

    @Test
    fun runtimeResolverRenameToFreeDifferentNameKeepsThatNameOnce() {
        val resolver = BulkTransferConflictResolver(TransferConflictAction.RENAME)
        val item = FileItem("other.mkv", "/src/other.mkv", false, 1L, "")
        val existing = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")

        // The item name itself is free, so the "rename" keeps it; the
        // reservation then forces the next identical conflict aside.
        assertEquals(
            TransferConflictDecision(TransferConflictAction.RENAME, newName = "other.mkv"),
            resolver.decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.RENAME, newName = "other (1).mkv"),
            resolver.decide(item, existing)
        )
    }

    @Test
    fun runtimeResolverRenameSkipsUnsafeNamesRepeatedly() {
        val resolver = BulkTransferConflictResolver(TransferConflictAction.RENAME)
        val item = FileItem("bad/name.mkv", "/src/bad/name.mkv", false, 1L, "")
        val existing = FileItem("bad/name.mkv", "/dst/bad/name.mkv", false, 1L, "")
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver.decide(item, existing)
        )
        assertEquals(
            TransferConflictDecision(TransferConflictAction.SKIP),
            resolver.decide(item, existing)
        )
    }

    @Test
    fun runtimeResolverPaddedInitiallyTakenStillBlocksSuggestion() {
        val resolver = BulkTransferConflictResolver(
            TransferConflictAction.RENAME,
            initiallyTaken = setOf(" movie (1).mkv ")
        )
        val item = FileItem("movie.mkv", "/src/movie.mkv", false, 1L, "")
        val existing = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")
        assertEquals(
            TransferConflictDecision(TransferConflictAction.RENAME, newName = "movie (2).mkv"),
            resolver.decide(item, existing)
        )
    }

    @Test
    fun asFunctionAdapterDecidesThroughTheSameResolverState() {
        val resolver = BulkTransferConflictResolver(TransferConflictAction.RENAME)
        val decide = resolver.asFunction()
        val item = FileItem("movie.mkv", "/src/movie.mkv", false, 1L, "")
        val existing = FileItem("movie.mkv", "/dst/movie.mkv", false, 1L, "")
        assertEquals("movie (1).mkv", decide(item, existing).newName)
        // State is shared with decide(): the adapter reservation counts.
        assertEquals("movie (2).mkv", resolver.decide(item, existing).newName)
        assertFalse(decide(item, FileItem("x.mkv", "/dst/x.mkv", false, 1L, "")).confirmed)
    }
}
