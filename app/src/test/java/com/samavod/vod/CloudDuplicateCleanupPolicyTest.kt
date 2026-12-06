package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class CloudDuplicateCleanupPolicyTest {
    private fun candidate(account: String, path: String, modified: String, directory: Boolean = false): CloudDuplicateItem {
        val profile = AccountProfile(1, account, "https://$account.example", "token", "FULL", false, true)
        val file = FileItem(path.substringAfterLast('/'), path, directory, 100, modified)
        return CloudDuplicateItem(profile, file)
    }

    @Test
    fun keepsNewestCloudCopyWhenEveryCopyIsSelected() {
        val old = candidate("one", "/old.mp4", "2026-01-01T00:00:00Z")
        val newest = candidate("two", "/new.mp4", "2026-02-01T00:00:00Z")
        val group = RemoteDuplicateGroup("same hash", "hash match", listOf(old, newest), false)
        val requested = setOf(CloudDuplicateCleanupPolicy.key(old), CloudDuplicateCleanupPolicy.key(newest))

        val plan = CloudDuplicateCleanupPolicy.plan(listOf(group), requested)

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(old)), plan.deletableKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(newest)), plan.retainedKeys)
    }

    @Test
    fun keepsAnUnselectedCopyWhenOnlyPartOfAGroupIsSelected() {
        val selected = candidate("one", "/selected.mp4", "2026-02-01T00:00:00Z")
        val remaining = candidate("two", "/remaining.mp4", "2026-01-01T00:00:00Z")
        val group = RemoteDuplicateGroup("same name", "normalized name + size", listOf(selected, remaining), false)

        val plan = CloudDuplicateCleanupPolicy.plan(listOf(group), setOf(CloudDuplicateCleanupPolicy.key(selected)))

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(selected)), plan.deletableKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(remaining)), plan.retainedKeys)
    }

    @Test
    fun protectsOneSurvivorPerGroupIncludingFolders() {
        val first = candidate("one", "/a", "2026-01-01T00:00:00Z", true)
        val second = candidate("two", "/b", "2026-02-01T00:00:00Z", true)
        val third = candidate("three", "/c", "2026-03-01T00:00:00Z")
        val fourth = candidate("four", "/d", "2026-04-01T00:00:00Z")
        val groups = listOf(
            RemoteDuplicateGroup("folders", "folder name match", listOf(first, second), true),
            RemoteDuplicateGroup("files", "hash match", listOf(third, fourth), false),
        )
        val requested = groups.flatMap { it.items }.mapTo(linkedSetOf(), CloudDuplicateCleanupPolicy::key)

        val plan = CloudDuplicateCleanupPolicy.plan(groups, requested)

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(second), CloudDuplicateCleanupPolicy.key(fourth)), plan.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(first), CloudDuplicateCleanupPolicy.key(third)), plan.deletableKeys)
    }


    @Test
    fun selectsOlderCopiesUsingParsedTimestampsRatherThanLexicographicOrder() {
        val older = candidate("one", "/older.mp4", "900000000")
        val newer = candidate("two", "/newer.mp4", "1700000000")
        val group = RemoteDuplicateGroup("same hash", "hash match", listOf(older, newer), false)

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(older)), CloudDuplicateCleanupPolicy.olderKeys(listOf(group)))
    }
}
