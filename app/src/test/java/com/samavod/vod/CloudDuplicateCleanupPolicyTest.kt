package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudDuplicateCleanupPolicyTest {
    private fun candidate(account: String, path: String, modified: String, directory: Boolean = false, hash: String? = null): CloudDuplicateItem {
        val profile = AccountProfile(1, account, "https://$account.example", "token", "FULL", false, true)
        val file = FileItem(path.substringAfterLast('/'), path, directory, 100, modified, hash = hash)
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
        assertTrue(plan.reviewOnlyKeys.isEmpty())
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
    fun folderNameMatchesAreReviewOnlyAndNeverAutoSelectedForDeletion() {
        val first = candidate("one", "/a", "2026-01-01T00:00:00Z", directory = true)
        val second = candidate("two", "/b", "2026-02-01T00:00:00Z", directory = true)
        val group = RemoteDuplicateGroup("folders", "folder name match", listOf(first, second), true)
        val keys = setOf(CloudDuplicateCleanupPolicy.key(first), CloudDuplicateCleanupPolicy.key(second))

        val plan = CloudDuplicateCleanupPolicy.plan(listOf(group), keys)

        assertTrue(plan.deletableKeys.isEmpty())
        assertTrue(plan.retainedKeys.isEmpty())
        assertEquals(keys, plan.reviewOnlyKeys)
        assertTrue(CloudDuplicateCleanupPolicy.olderKeys(listOf(group)).isEmpty())
    }

    @Test
    fun protectsOneSurvivorPerGroupAcrossFilesAndFolders() {
        val first = candidate("one", "/a", "2026-01-01T00:00:00Z", directory = true)
        val second = candidate("two", "/b", "2026-02-01T00:00:00Z", directory = true)
        val third = candidate("three", "/c", "2026-03-01T00:00:00Z")
        val fourth = candidate("four", "/d", "2026-04-01T00:00:00Z")
        val groups = listOf(
            RemoteDuplicateGroup("folders", "folder name match", listOf(first, second), true),
            RemoteDuplicateGroup("files", "hash match", listOf(third, fourth), false)
        )
        val requested = groups.flatMap { it.items }.mapTo(linkedSetOf(), CloudDuplicateCleanupPolicy::key)

        val plan = CloudDuplicateCleanupPolicy.plan(groups, requested)

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(fourth)), plan.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(third)), plan.deletableKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(first), CloudDuplicateCleanupPolicy.key(second)), plan.reviewOnlyKeys)
    }

    @Test
    fun selectsOlderCopiesUsingParsedTimestampsRatherThanLexicographicOrder() {
        val older = candidate("one", "/older.mp4", "900000000")
        val newer = candidate("two", "/newer.mp4", "1700000000")
        val group = RemoteDuplicateGroup("same hash", "hash match", listOf(older, newer), false)

        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(older)), CloudDuplicateCleanupPolicy.olderKeys(listOf(group)))
    }

    @Test
    fun snapshotValidationRejectsChangedPathTypeSizeModifiedOrHash() {
        val original = candidate("one", "/movie.mp4", "2026-01-01T00:00:00Z", hash = "abc")
        assertTrue(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(path = "/renamed.mp4")))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(isDirectory = true)))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(size = 101)))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(modified = "2026-01-02T00:00:00Z")))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(hash = "different")))
    }

    @Test
    fun snapshotValidationSeesPathInstantAndHashSpellings() {
        val original = candidate("one", "/Movies/movie.mp4", "2026-01-01T00:00:00Z", hash = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")
        val respelled = original.file.copy(
            path = "//Movies//movie.mp4/",
            modified = "2026-01-01T03:00:00+03:00",
            hash = "SHA256:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
        )
        assertTrue(CloudDuplicateCleanupPolicy.matchesSnapshot(original, respelled))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, respelled.copy(path = "/Movies/other.mp4")))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, respelled.copy(modified = "2026-01-01T01:00:00Z")))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, respelled.copy(hash = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb")))
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(original, respelled.copy(hash = null)))
    }

    @Test
    fun probableNameAndSizeMatchesAreNeverAutoSelectedAsOlder() {
        val older = candidate("one", "/movie.mp4", "2026-01-01T00:00:00Z")
        val newer = candidate("two", "/movie.mp4", "2026-02-01T00:00:00Z")
        val possible = RemoteDuplicateGroup(
            "movie.mp4 • 100",
            "normalized name + size",
            listOf(older, newer),
            false
        )

        assertTrue(CloudDuplicateCleanupPolicy.olderKeys(listOf(possible)).isEmpty())
    }

    @Test
    fun unknownOrTiedTimestampsAreNeverAutoSelectedAsOlder() {
        val unknownA = candidate("one", "/a.mp4", "")
        val unknownB = candidate("two", "/b.mp4", "not-a-date")
        val unknown = RemoteDuplicateGroup("weak match", "normalized name + size", listOf(unknownA, unknownB), false)
        val tiedA = candidate("three", "/c.mp4", "2026-02-01T00:00:00Z")
        val tiedB = candidate("four", "/d.mp4", "2026-02-01T00:00:00Z")
        val tied = RemoteDuplicateGroup("same time", "hash match", listOf(tiedA, tiedB), false)

        assertEquals(emptySet<String>(), CloudDuplicateCleanupPolicy.olderKeys(listOf(unknown, tied)))
    }


    @Test
    fun cancellationAfterCloudSnapshotVerificationPreventsDelete() {
        var verified = false
        var deleteAttempted = false
        var cancelled = false
        try {
            CloudDuplicateCleanupExecutor.executeAfterVerification(
                verify = { verified = true },
                checkpoint = { throw InterruptedException("cancelled after verification") },
                delete = { deleteAttempted = true }
            )
        } catch (_: InterruptedException) {
            cancelled = true
        }
        assertTrue(verified)
        assertTrue(cancelled)
        assertFalse(deleteAttempted)
    }

    @Test
    fun cancelledCloudSnapshotVerificationPropagatesCancellation() {
        var cancelled = false
        try {
            CloudDuplicateCleanupPolicy.throwIfCancelled(ApiResult.Cancelled)
        } catch (_: InterruptedException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    @Test
    fun continuesAfterIndividualCloudCandidateFailure() {
        val attempted = mutableListOf<String>()
        val failures = mutableListOf<String>()
        val progress = mutableListOf<Int>()

        CloudDuplicateCleanupExecutor.execute(
            candidates = listOf("stale-copy", "delete-failed-copy", "safe-copy"),
            attempt = { candidate ->
                attempted += candidate
                when (candidate) {
                    "stale-copy" -> "Could not revalidate stale path"
                    "delete-failed-copy" -> throw IllegalStateException("Permission denied")
                    else -> null
                }
            },
            onFailure = { candidate, message -> failures += "$candidate: $message" },
            onProgress = { progress += it }
        )

        assertEquals(
            listOf("stale-copy", "delete-failed-copy", "safe-copy"),
            attempted
        )
        assertEquals(
            listOf(
                "stale-copy: Could not revalidate stale path",
                "delete-failed-copy: Permission denied"
            ),
            failures
        )
        assertEquals(listOf(1, 2, 3), progress)
    }

    @Test
    fun cloudCleanupCancellationStopsFurtherCandidates() {
        val attempted = mutableListOf<String>()
        val failures = mutableListOf<String>()
        var cancelled = false

        try {
            CloudDuplicateCleanupExecutor.execute(
                candidates = listOf("first", "cancel", "third"),
                attempt = { candidate ->
                    attempted += candidate
                    if (candidate == "cancel") throw InterruptedException("cancelled")
                    null
                },
                onFailure = { candidate, message -> failures += "$candidate: $message" },
                onProgress = {}
            )
        } catch (_: InterruptedException) {
            cancelled = true
        }

        assertTrue(cancelled)
        assertEquals(listOf("first", "cancel"), attempted)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun spellingTwinsOfOneCopyAreNeverAutoSelectedOrDeleted() {
        fun twin(baseUrl: String, path: String, modified: String) = CloudDuplicateItem(
            AccountProfile(1, "one", baseUrl, "token", "FULL", false, true),
            FileItem("movie.mkv", path, false, 100, modified)
        )
        val first = twin("https://one.example", "/Movies/movie.mkv", "2026-01-01T00:00:00Z")
        val sameCopy = twin("HTTPS://ONE.EXAMPLE:443/", "//Movies//movie.mkv/", "2026-02-01T00:00:00Z")
        val group = RemoteDuplicateGroup("same hash", "hash match", listOf(first, sameCopy), false)

        assertEquals(CloudDuplicateCleanupPolicy.key(first), CloudDuplicateCleanupPolicy.key(sameCopy))
        assertTrue(CloudDuplicateCleanupPolicy.olderKeys(listOf(group)).isEmpty())
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(group),
            setOf(CloudDuplicateCleanupPolicy.key(first), CloudDuplicateCleanupPolicy.key(sameCopy))
        )
        assertTrue(plan.deletableKeys.isEmpty())
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(first)), plan.retainedKeys)
    }

}
