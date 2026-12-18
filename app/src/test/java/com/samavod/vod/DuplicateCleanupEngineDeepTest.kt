package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deep boundary tests for [DuplicateCleanupEngine]: the reclaimable /
 * keep-newest / auto-select arithmetic and the general remove() path
 * that DuplicateCleanupEngineTest does not exercise, plus
 * removeDuplicates races (vanishing candidate/survivor, single-copy
 * groups, multi-group isolation). Remaining quirks are pinned as-is.
 */
class DuplicateCleanupEngineDeepTest {

    private fun item(
        uri: String,
        modified: Long,
        size: Long = 100,
        hash: String = "same-hash"
    ) = MediaItem(0, uri.substringAfterLast('/'), uri, size, "video/mp4", modified, hash)

    private fun engine(
        current: MutableList<MediaItem>,
        failedUris: Set<String> = emptySet(),
        unavailableUris: Set<String> = emptySet()
    ) = DuplicateCleanupEngine(
        groupsProvider = {
            current.filter { it.hash.isNotBlank() }
                .groupBy { it.hash }
                .values
                .map { it.distinctBy { item -> item.uri } }
                .filter { it.size > 1 }
        },
        itemsProvider = { current.toList() },
        existsItem = { it.uri !in unavailableUris && current.any { c -> c.uri == it.uri } },
        deleteItem = { candidate ->
            if (candidate.uri in failedUris) false
            else {
                current.removeAll { it.uri == candidate.uri }
                true
            }
        }
    )

    private fun inertEngine() = DuplicateCleanupEngine(
        groupsProvider = { emptyList() },
        itemsProvider = { emptyList() },
        existsItem = { true },
        deleteItem = { true }
    )

    @Test
    fun reclaimableIsZeroForEmptyBlankAndSingleCopyGroups() {
        val engine = inertEngine()
        assertEquals(0L, engine.reclaimable(emptyList()))
        assertEquals(
            0L,
            engine.reclaimable(listOf(item("", 100, 500), item("   ", 200, 500)))
        )
        // One copy is the survivor, so nothing is reclaimable however
        // large it is.
        assertEquals(0L, engine.reclaimable(listOf(item("content://a", 100, 500))))
    }

    @Test
    fun reclaimableCountsDistinctCopiesOnceAndNeverGoesNegative() {
        val engine = inertEngine()
        val group = listOf(
            item("content://a", 100, size = 100),
            // Twin spelling of the same document: ignored entirely, even
            // though it claims to be newer and far larger.
            item(" content://a ", 999, size = 999),
            item("content://b", 200, size = 50)
        )
        assertEquals(100L, engine.reclaimable(group))

        // A corrupt negative size contributes nothing: the reclaimable
        // total is floored at zero instead of going negative.
        val corrupt = listOf(
            item("content://a", 100, size = -50),
            item("content://b", 200, size = 100)
        )
        assertEquals(0L, engine.reclaimable(corrupt))
        // A negative non-survivor does not eat into a real reclaimable
        // copy, and a negative survivor size does not inflate it.
        assertEquals(
            100L,
            engine.reclaimable(
                listOf(
                    item("content://a", 100, size = -50),
                    item("content://c", 150, size = 100),
                    item("content://b", 200, size = 100)
                )
            )
        )
        assertEquals(
            100L,
            engine.reclaimable(
                listOf(
                    item("content://a", 100, size = 100),
                    item("content://b", 200, size = -50)
                )
            )
        )
    }

    @Test
    fun keepNewestTieBreaksByLargestUriAndIgnoresBlankUris() {
        val engine = inertEngine()
        assertNull(engine.keepNewest(emptyList()))
        assertNull(engine.keepNewest(listOf(item("  ", 999))))
        assertEquals(
            "content://b",
            engine.keepNewest(
                listOf(item("content://a", 100), item("content://b", 100))
            )
        )
        // A blank-URI row never wins, however new it claims to be.
        assertEquals(
            "content://a",
            engine.keepNewest(listOf(item("", 999), item("content://a", 100)))
        )
        // Like autoSelect, keepNewest refuses to rank copies when any
        // distinct copy has an unknown (non-positive) time.
        assertNull(
            engine.keepNewest(
                listOf(item("content://a", -5), item("content://b", -1))
            )
        )
        assertNull(
            engine.keepNewest(
                listOf(item("content://a", 0), item("content://b", 200))
            )
        )
        assertNull(
            engine.keepNewest(
                listOf(item("content://a", 100), item("content://b", -1))
            )
        )
        // A blank-URI row is skipped, not treated as an unknown time,
        // and a padded twin's unknown time is ignored with the twin.
        assertEquals(
            "content://a",
            engine.keepNewest(listOf(item("", -5), item("content://a", 100)))
        )
        assertEquals(
            "content://b",
            engine.keepNewest(
                listOf(
                    item("content://a", 100),
                    item(" content://a ", -5),
                    item("content://b", 200)
                )
            )
        )
        // The first twin spelling is the copy that counts; a newer
        // padded twin does not become the survivor.
        assertEquals(
            "content://b",
            engine.keepNewest(
                listOf(
                    item("content://a", 100),
                    item(" content://a ", 999),
                    item("content://b", 200)
                )
            )
        )
        assertEquals(
            "content://a",
            engine.keepNewest(
                listOf(item("content://a", 100), item(" content://a ", 999))
            )
        )
    }

    @Test
    fun autoSelectIgnoresBlankAndTwinRowsButRefusesUnknownTimes() {
        val engine = inertEngine()
        assertTrue(engine.autoSelect(emptyList()).isEmpty())
        assertTrue(engine.autoSelect(listOf(item("content://a", 100))).isEmpty())
        // A blank-URI row is skipped, not treated as an unknown time.
        assertEquals(
            setOf("content://a"),
            engine.autoSelect(
                listOf(item("", 100), item("content://a", 100), item("content://b", 200))
            )
        )
        // Any non-positive timestamp on a real copy refuses the group.
        assertTrue(
            engine.autoSelect(
                listOf(item("content://a", -1), item("content://b", 200))
            ).isEmpty()
        )
        // The padded twin's newer time is ignored with the twin itself.
        assertEquals(
            setOf("content://a"),
            engine.autoSelect(
                listOf(
                    item("content://a", 100),
                    item(" content://a ", 300),
                    item("content://b", 200)
                )
            )
        )
        // Copies tied for newest are all kept; only strictly older
        // copies are selected.
        assertEquals(
            setOf("content://a"),
            engine.autoSelect(
                listOf(
                    item("content://a", 100),
                    item("content://b", 300),
                    item("content://c", 300)
                )
            )
        )
    }

    @Test
    fun groupsAndPreviewReflectCurrentGroupsAndPaddedRequests() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)
        val engine = engine(current)

        assertEquals(listOf(listOf(old, newest)), engine.groups())

        val both = engine.previewDuplicates(setOf(old.uri, newest.uri))
        assertEquals(setOf(old.uri), both.deletableUris)
        assertEquals(setOf(newest.uri), both.retainedUris)
        assertTrue(both.staleUris.isEmpty())

        // A padded request spelling still selects the copy, and the
        // plan reports the stored spelling, not the padded one.
        val padded = engine.previewDuplicates(setOf(" ${old.uri} "))
        assertEquals(setOf(old.uri), padded.deletableUris)
        assertEquals(setOf(newest.uri), padded.retainedUris)
        assertTrue(padded.staleUris.isEmpty())

        val stale = engine.previewDuplicates(setOf("content://gone"))
        assertTrue(stale.deletableUris.isEmpty())
        assertTrue(stale.retainedUris.isEmpty())
        assertEquals(setOf("content://gone"), stale.staleUris)
    }

    @Test
    fun removeProtectsSurvivorOnlyWhenWholeGroupSelected() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val unrelated = item("content://solo", 300, hash = "other-hash")
        val current = mutableListOf(old, newest, unrelated)
        val engine = engine(current)

        assertEquals(0, engine.remove(emptySet()))
        assertEquals(0, engine.remove(setOf("content://gone")))
        assertEquals(3, current.size)

        // General Library deletion: the duplicate survivor is protected,
        // an unrelated selected file is not.
        assertEquals(2, engine.remove(setOf(old.uri, newest.uri, unrelated.uri)))
        assertEquals(listOf(newest.uri), current.map { it.uri })
    }

    @Test
    fun removeAttemptsTwinSpellingsInItemsOnce() {
        val a = item("content://a", 100)
        val twin = item(" content://a ", 100)
        val b = item("content://b", 200)
        val deleteAttempts = mutableListOf<String>()
        val engine = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(a, b)) },
            itemsProvider = { listOf(a, twin, b) },
            existsItem = { true },
            deleteItem = { candidate ->
                deleteAttempts += candidate.uri
                true
            }
        )
        // Twin spellings are one copy (uriKey, first spelling wins as
        // in distinctCopies): the same document is delete-attempted
        // and counted once. The survivor b is still protected.
        assertEquals(1, engine.remove(setOf(a.uri, b.uri)))
        assertEquals(listOf(a.uri), deleteAttempts)

        // When the padded spelling comes first, it is the one attempt.
        val twinFirstAttempts = mutableListOf<String>()
        val twinFirst = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(a, b)) },
            itemsProvider = { listOf(twin, a, b) },
            existsItem = { true },
            deleteItem = { candidate ->
                twinFirstAttempts += candidate.uri
                true
            }
        )
        assertEquals(1, twinFirst.remove(setOf(a.uri, b.uri)))
        assertEquals(listOf(twin.uri), twinFirstAttempts)
    }

    @Test
    fun removeDuplicatesEmptyRequestChangesNothingAndBlankIsSkipped() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)
        val engine = engine(current)

        val empty = engine.removeDuplicates(emptySet())
        assertTrue(empty.deletedUris.isEmpty())
        assertTrue(empty.failedUris.isEmpty())
        assertTrue(empty.skippedUris.isEmpty())
        assertTrue(empty.retainedUris.isEmpty())
        assertEquals(2, current.size)

        // A blank requested URI identifies nothing and is reported
        // skipped verbatim; no copy is touched.
        val blank = engine.removeDuplicates(setOf("   "))
        assertTrue(blank.deletedUris.isEmpty())
        assertEquals(setOf("   "), blank.skippedUris)
        assertTrue(blank.retainedUris.isEmpty())
        assertEquals(2, current.size)
    }

    @Test
    fun removeDuplicatesHandlesEachGroupIndependently() {
        val aOld = item("content://a-old", 100, hash = "hash-a")
        val aNew = item("content://a-new", 200, hash = "hash-a")
        val bOld = item("content://b-old", 100, hash = "hash-b")
        val bNew = item("content://b-new", 200, hash = "hash-b")
        val current = mutableListOf(aOld, aNew, bOld, bNew)

        val result = engine(current).removeDuplicates(
            setOf(aOld.uri, aNew.uri, bOld.uri, bNew.uri)
        )

        assertEquals(setOf(aOld.uri, bOld.uri), result.deletedUris)
        assertEquals(setOf(aNew.uri, bNew.uri), result.retainedUris)
        assertTrue(result.failedUris.isEmpty())
        assertTrue(result.skippedUris.isEmpty())
        assertEquals(setOf(aNew.uri, bNew.uri), current.map { it.uri }.toSet())
    }

    @Test
    fun removeDuplicatesFailureInOneGroupDoesNotBlockAnother() {
        val aOld = item("content://a-old", 100, hash = "hash-a")
        val aNew = item("content://a-new", 200, hash = "hash-a")
        val bOld = item("content://b-old", 100, hash = "hash-b")
        val bNew = item("content://b-new", 200, hash = "hash-b")
        val current = mutableListOf(aOld, aNew, bOld, bNew)

        val result = engine(current, failedUris = setOf(aOld.uri))
            .removeDuplicates(setOf(aOld.uri, aNew.uri, bOld.uri, bNew.uri))

        assertEquals(setOf(aOld.uri), result.failedUris)
        assertEquals(setOf(bOld.uri), result.deletedUris)
        // The failed copy is not also reported retained; both survivors are.
        assertEquals(setOf(aNew.uri, bNew.uri), result.retainedUris)
        assertEquals(
            setOf(aOld.uri, aNew.uri, bNew.uri),
            current.map { it.uri }.toSet()
        )
    }

    @Test
    fun removeDuplicatesUnselectedGroupIsUntouchedAndUnreported() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)

        val result = engine(current).removeDuplicates(setOf("content://gone"))

        assertTrue(result.deletedUris.isEmpty())
        assertTrue(result.retainedUris.isEmpty())
        assertEquals(setOf("content://gone"), result.skippedUris)
        assertEquals(2, current.size)
    }

    @Test
    fun removeDuplicatesPaddedRequestDeletesStoredSpelling() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)

        val result = engine(current)
            .removeDuplicates(setOf(" ${old.uri} ", newest.uri))

        assertEquals(setOf(old.uri), result.deletedUris)
        assertEquals(setOf(newest.uri), result.retainedUris)
        assertEquals(listOf(newest.uri), current.map { it.uri })
    }

    @Test
    fun removeDuplicatesSingleCopyGroupRetainsOrSkipsOnRecheck() {
        val only = item("content://only", 100)
        var deleteCalls = 0
        val retainedEngine = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(only)) },
            itemsProvider = { listOf(only) },
            existsItem = { true },
            deleteItem = { deleteCalls++; true }
        )
        val retained = retainedEngine.removeDuplicates(setOf(only.uri))
        assertTrue(retained.deletedUris.isEmpty())
        assertEquals(setOf(only.uri), retained.retainedUris)
        assertTrue(retained.skippedUris.isEmpty())
        assertEquals(0, deleteCalls)

        // Verified on the first pass, gone on the single-copy recheck:
        // reported skipped, never retained, never deleted.
        var existsCalls = 0
        val vanishingEngine = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(only)) },
            itemsProvider = { listOf(only) },
            existsItem = { existsCalls++ == 0 },
            deleteItem = { deleteCalls++; true }
        )
        val vanished = vanishingEngine.removeDuplicates(setOf(only.uri))
        assertTrue(vanished.deletedUris.isEmpty())
        assertTrue(vanished.retainedUris.isEmpty())
        assertEquals(setOf(only.uri), vanished.skippedUris)
        assertEquals(0, deleteCalls)
    }

    @Test
    fun removeDuplicatesCandidateVanishingBeforeDeleteIsSkipped() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        var deleteCalls = 0
        val engine = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(old, newest)) },
            // The candidate row is already gone from the item index.
            itemsProvider = { listOf(newest) },
            existsItem = { true },
            deleteItem = { deleteCalls++; true }
        )

        val result = engine.removeDuplicates(setOf(old.uri, newest.uri))

        assertTrue(result.deletedUris.isEmpty())
        assertEquals(setOf(old.uri), result.skippedUris)
        assertEquals(setOf(newest.uri), result.retainedUris)
        assertEquals(0, deleteCalls)
    }

    @Test
    fun removeDuplicatesSurvivorVanishingAtRecheckBlocksDeletion() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        var deleteCalls = 0
        var newestExistsCalls = 0
        val engine = DuplicateCleanupEngine(
            groupsProvider = { listOf(listOf(old, newest)) },
            itemsProvider = { listOf(old, newest) },
            existsItem = { candidate ->
                // The survivor verifies on the initial pass, then is
                // gone for every recheck before the candidate delete.
                if (candidate.uri == newest.uri) newestExistsCalls++ == 0 else true
            },
            deleteItem = { deleteCalls++; true }
        )

        val result = engine.removeDuplicates(setOf(old.uri, newest.uri))

        // With no verified survivor left, the candidate must not be
        // deleted; both copies end up skipped and none retained.
        assertTrue(result.deletedUris.isEmpty())
        assertEquals(setOf(old.uri, newest.uri), result.skippedUris)
        assertTrue(result.retainedUris.isEmpty())
        assertEquals(0, deleteCalls)
    }
}
