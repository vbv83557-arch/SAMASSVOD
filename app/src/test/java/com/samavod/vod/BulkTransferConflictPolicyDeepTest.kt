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
 * Current behaviour is pinned as is; defects are documented in the report,
 * not fixed here.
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
    fun paddedDestinationNameDoesNotReserveTheTrimmedNameInRenamePlan() {
        // Pinned as-is: plan() lowercases taken names but does not trim
        // them, unlike TransferConflictPolicy.nameKey (trim + lowercase)
        // and the preflight identity. A destination listed padded
        // therefore does not reserve the trimmed name, and the conflict
        // proceeds under its original name into that collision.
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("movie.mkv")),
            destinationNames = setOf(" movie.mkv "),
            action = TransferConflictAction.RENAME
        )
        assertEquals(BulkConflictDisposition.PROCEED_ORIGINAL, plan.entries.single().disposition)
        assertEquals("movie.mkv", plan.entries.single().targetName)

        // The mirror image: a padded conflict name is likewise treated
        // as a different, free name and keeps its padding.
        val paddedConflict = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination(" movie.mkv ")),
            destinationNames = setOf("movie.mkv"),
            action = TransferConflictAction.RENAME
        )
        assertEquals(
            BulkConflictDisposition.PROCEED_ORIGINAL,
            paddedConflict.entries.single().disposition
        )
        assertEquals(" movie.mkv ", paddedConflict.entries.single().targetName)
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
    fun confirmedReplaceDoesNotVerifyTheNameExistsAtDestination() {
        // Pinned as-is: plan() trusts the caller's conflict list; a
        // DESTINATION_EXISTS entry whose name is absent from
        // destinationNames still plans a replace.
        val plan = BulkTransferConflictPolicy.plan(
            conflicts = listOf(destination("ghost.mkv")),
            destinationNames = emptySet(),
            action = TransferConflictAction.REPLACE,
            replaceConfirmed = true
        )
        assertEquals(BulkConflictDisposition.REPLACE_EXISTING, plan.entries.single().disposition)
        assertEquals("ghost.mkv", plan.entries.single().targetName)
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
    fun runtimeResolverReplaceHasNoOncePerNameGuard() {
        // Pinned as-is: unlike plan(), the runtime resolver does not
        // remember replaced names, so a second same-name conflict at
        // execution time replaces again — including, potentially, the
        // item the first decision just transferred.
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
            TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true),
            resolver.decide(item, existing)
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
