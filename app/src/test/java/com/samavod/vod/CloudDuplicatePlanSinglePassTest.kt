package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** P0-04: key/timestamp computed once per distinct copy; semantics unchanged. */
class CloudDuplicatePlanSinglePassTest {
    private fun candidate(account: String, path: String, modified: String): CloudDuplicateItem {
        val profile = AccountProfile(1, account, "https://$account.example", "token", "FULL", false, true)
        return CloudDuplicateItem(profile, FileItem(path.substringAfterLast('/'), path, false, 100, modified))
    }

    private fun group(items: List<CloudDuplicateItem>, folder: Boolean = false, confidence: String = "hash match") =
        RemoteDuplicateGroup("sig", confidence, items, folder)

    @Test
    fun duplicateKeyKeepsFirstCopyForSurvivorChoice() {
        // Same account+path twice: distinctBy kept the first (older) copy, so
        // the other account's copy is the survivor even though the dropped
        // duplicate carried the newest timestamp.
        val first = candidate("one", "/same.mp4", "2026-01-01T00:00:00Z")
        val droppedDuplicate = candidate("one", "/same.mp4", "2026-03-01T00:00:00Z")
        val other = candidate("two", "/other.mp4", "2026-02-01T00:00:00Z")
        val requested = setOf(
            CloudDuplicateCleanupPolicy.key(first),
            CloudDuplicateCleanupPolicy.key(other)
        )
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(group(listOf(first, droppedDuplicate, other))), requested
        )
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(other)), plan.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(first)), plan.deletableKeys)
    }

    @Test
    fun survivorTieBreaksByPathThenBaseUrlAndUnknownDateIsOldest() {
        val unknown = candidate("zzz", "/zzz.mp4", "not-a-date")
        val sameTimeLowPath = candidate("two", "/a.mp4", "2026-02-01T00:00:00Z")
        val sameTimeHighPath = candidate("one", "/b.mp4", "2026-02-01T00:00:00Z")
        val items = listOf(unknown, sameTimeLowPath, sameTimeHighPath)
        val requested = items.mapTo(linkedSetOf(), CloudDuplicateCleanupPolicy::key)
        val plan = CloudDuplicateCleanupPolicy.plan(listOf(group(items)), requested)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(sameTimeHighPath)), plan.retainedKeys)
        // Deletable order follows the selected order, as before.
        assertEquals(
            listOf(
                CloudDuplicateCleanupPolicy.key(unknown),
                CloudDuplicateCleanupPolicy.key(sameTimeLowPath)
            ),
            plan.deletableKeys.toList()
        )
    }

    @Test
    fun olderKeysSkipUnknownTiedAndDuplicateCopies() {
        val older = candidate("one", "/older.mp4", "2026-01-01T00:00:00Z")
        val newer = candidate("two", "/newer.mp4", "2026-02-01T00:00:00Z")
        val duplicateOfOlder = candidate("one", "/older.mp4", "2026-03-01T00:00:00Z")
        assertEquals(
            setOf(CloudDuplicateCleanupPolicy.key(older)),
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(older, newer, duplicateOfOlder))))
        )
        val unknown = candidate("three", "/unknown.mp4", "")
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(older, unknown)))).isEmpty()
        )
        val tied = candidate("four", "/tied.mp4", "2026-01-01T00:00:00Z")
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(older, tied)))).isEmpty()
        )
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(
                listOf(group(listOf(older, newer), confidence = "normalized name + size"))
            ).isEmpty()
        )
    }

    @Test
    fun planOverManyGroupsKeepsOneSurvivorEach() {
        val groups = (1..1_000).map { index ->
            group(
                listOf(
                    candidate("one", "/g$index-old.mp4", "2026-01-01T00:00:00Z"),
                    candidate("two", "/g$index-new.mp4", "2026-02-01T00:00:00Z")
                )
            )
        }
        val requested = groups.flatMap { it.items }.mapTo(linkedSetOf(), CloudDuplicateCleanupPolicy::key)
        val plan = CloudDuplicateCleanupPolicy.plan(groups, requested)
        assertEquals(1_000, plan.retainedKeys.size)
        assertEquals(1_000, plan.deletableKeys.size)
        assertTrue(plan.retainedKeys.intersect(plan.deletableKeys).isEmpty())
        assertEquals(1_000, CloudDuplicateCleanupPolicy.olderKeys(groups).size)
    }
}
