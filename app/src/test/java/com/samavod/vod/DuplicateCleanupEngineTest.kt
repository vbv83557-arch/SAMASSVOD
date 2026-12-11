package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateCleanupEngineTest {
    private fun item(uri: String, modified: Long, hash: String = "same-hash") =
        MediaItem(0, uri.substringAfterLast('/'), uri, 100, "video/mp4", modified, hash)

    private fun engine(
        current: MutableList<MediaItem>,
        failedUris: Set<String> = emptySet(),
        unavailableUris: Set<String> = emptySet(),
    ) = DuplicateCleanupEngine(
        groupsProvider = {
            current.filter { it.hash.isNotBlank() }
                .groupBy { it.hash }
                .values
                .map { it.distinctBy { item -> item.uri } }
                .filter { it.size > 1 }
        },
        itemsProvider = { current.toList() },
        existsItem = { it.uri !in unavailableUris && current.any { currentItem -> currentItem.uri == it.uri } },
        deleteItem = { candidate ->
            if (candidate.uri in failedUris) false
            else {
                current.removeAll { it.uri == candidate.uri }
                true
            }
        },
    )

    @Test
    fun staleSelectionIsSkippedWhenNoCurrentDuplicateGroupExists() {
        val current = mutableListOf(item("content://only", 100))
        val result = engine(current).removeDuplicates(setOf("content://only"))

        assertTrue(result.deletedUris.isEmpty())
        assertEquals(setOf("content://only"), result.skippedUris)
        assertEquals(1, current.size)
    }

    @Test
    fun selectingEveryCopyRetainsOneCopy() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)

        val result = engine(current).removeDuplicates(setOf(old.uri, newest.uri))

        assertEquals(setOf(old.uri), result.deletedUris)
        assertEquals(setOf(newest.uri), result.retainedUris)
        assertEquals(listOf(newest.uri), current.map { it.uri })
    }

    @Test
    fun unavailableSafCopyIsNotCountedAsVerifiedDuplicate() {
        val old = item("content://old", 100)
        val newest = item("content://new", 200)
        val current = mutableListOf(old, newest)

        val result = engine(current, unavailableUris = setOf(newest.uri))
            .removeDuplicates(setOf(old.uri, newest.uri))

        assertTrue(result.deletedUris.isEmpty())
        assertEquals(setOf(newest.uri), result.skippedUris)
        assertEquals(setOf(old.uri), result.retainedUris)
        assertEquals(2, current.size)
    }

    @Test
    fun individualDeleteFailureDoesNotStopOtherSafeItems() {
        val old = item("content://old", 100)
        val middle = item("content://middle", 200)
        val newest = item("content://newest", 300)
        val current = mutableListOf(old, middle, newest)

        val result = engine(current, failedUris = setOf(old.uri))
            .removeDuplicates(setOf(old.uri, middle.uri))

        assertEquals(setOf(old.uri), result.failedUris)
        assertEquals(setOf(middle.uri), result.deletedUris)
        assertTrue(result.retainedUris.contains(newest.uri))
        assertEquals(setOf(old.uri, newest.uri), current.map { it.uri }.toSet())
    }

    @Test
    fun autoSelectRequiresKnownAndStrictlyOlderTimestamps() {
        val unknown = listOf(item("content://a", 0), item("content://b", 0))
        assertTrue(engine(unknown.toMutableList()).autoSelect(unknown).isEmpty())

        val tied = listOf(item("content://a", 100), item("content://b", 100))
        assertTrue(engine(tied.toMutableList()).autoSelect(tied).isEmpty())

        val known = listOf(item("content://old", 100), item("content://new", 200))
        assertEquals(setOf("content://old"), engine(known.toMutableList()).autoSelect(known))
    }

    @Test
    fun doesNotReportAConcurrentMissingSurvivorAsRetained() {
        val old = item("content://old", 100)
        val newest = item("content://newest", 200)
        val current = mutableListOf(old, newest)
        val cleanup = DuplicateCleanupEngine(
            groupsProvider = {
                current.filter { it.hash.isNotBlank() }
                    .groupBy { it.hash }
                    .values
                    .map { it.distinctBy { item -> item.uri } }
                    .filter { it.size > 1 }
            },
            itemsProvider = { current.toList() },
            existsItem = { candidate -> current.any { it.uri == candidate.uri } },
            deleteItem = { candidate ->
                // Simulate another process removing the planned survivor between verification
                // and the candidate delete; the result must not claim that survivor remains.
                current.removeAll { it.uri == candidate.uri || it.uri == newest.uri }
                true
            },
        )

        val result = cleanup.removeDuplicates(setOf(old.uri, newest.uri))

        assertEquals(setOf(old.uri), result.deletedUris)
        assertTrue(result.retainedUris.isEmpty())
        assertEquals(setOf(newest.uri), result.skippedUris)
        assertTrue(current.isEmpty())
    }

    @Test
    fun refreshesDuplicateMembershipBeforeEveryCandidateDelete() {
        val old = item("content://old", 100)
        val middle = item("content://middle", 200)
        val newest = item("content://newest", 300)
        val current = mutableListOf(old, middle, newest)
        val cleanup = DuplicateCleanupEngine(
            groupsProvider = {
                current.filter { it.hash.isNotBlank() }
                    .groupBy { it.hash }
                    .values
                    .map { it.distinctBy { item -> item.uri } }
                    .filter { it.size > 1 }
            },
            itemsProvider = { current.toList() },
            existsItem = { candidate -> current.any { it.uri == candidate.uri } },
            deleteItem = { candidate ->
                current.removeAll { it.uri == candidate.uri || it.uri == middle.uri }
                true
            },
        )

        val result = cleanup.removeDuplicates(setOf(old.uri, middle.uri))

        assertEquals(setOf(old.uri), result.deletedUris)
        assertEquals(setOf(middle.uri), result.skippedUris)
        assertTrue(result.retainedUris.contains(newest.uri))
        assertEquals(listOf(newest.uri), current.map { it.uri })
    }

    @Test
    fun resultSeparatesDeletedFailedSkippedAndRetainedUris() {
        val old = item("content://old", 100)
        val middle = item("content://middle", 200)
        val newest = item("content://newest", 300)
        val current = mutableListOf(old, middle, newest)
        val result = engine(current, failedUris = setOf(old.uri))
            .removeDuplicates(setOf(old.uri, middle.uri, "content://stale"))

        assertEquals(setOf(middle.uri), result.deletedUris)
        assertEquals(setOf(old.uri), result.failedUris)
        assertEquals(setOf("content://stale"), result.skippedUris)
        assertEquals(setOf(newest.uri), result.retainedUris)
    }
    @Test
    fun skippedCandidateThatStillExistsIsNotAlsoReportedAsRetained() {
        val old = item("content://old", 100)
        val newest = item("content://newest", 200)
        val current = mutableListOf(old, newest)
        var groupReads = 0
        val cleanup = DuplicateCleanupEngine(
            groupsProvider = {
                groupReads++
                if (groupReads == 1) listOf(listOf(old, newest)) else emptyList()
            },
            itemsProvider = { current.toList() },
            existsItem = { candidate -> current.any { it.uri == candidate.uri } },
            deleteItem = { candidate ->
                current.removeAll { it.uri == candidate.uri }
                true
            },
        )

        val result = cleanup.removeDuplicates(setOf(old.uri, newest.uri))

        assertTrue(result.deletedUris.isEmpty())
        assertTrue(result.failedUris.isEmpty())
        assertEquals(setOf(old.uri), result.skippedUris)
        assertEquals(setOf(newest.uri), result.retainedUris)
        assertTrue(result.skippedUris.intersect(result.retainedUris).isEmpty())
    }


}