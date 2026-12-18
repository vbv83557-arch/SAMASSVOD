package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 44: deep edges of [CloudDuplicateCleanupPolicy] and
 * [CloudDuplicateCleanupExecutor] beyond the existing tests. The
 * defects documented here were fixed under gap 43-44 fixes; the
 * corrected behaviour is pinned below.
 */
class CloudDuplicateCleanupPolicyDeepTest {
    private fun candidate(
        account: String,
        path: String,
        modified: String,
        directory: Boolean = false,
        size: Long = 100,
        hash: String? = null,
        baseUrl: String = "https://$account.example"
    ): CloudDuplicateItem {
        val profile = AccountProfile(1, account, baseUrl, "token", "FULL", false, true)
        val file = FileItem(path.substringAfterLast('/'), path, directory, size, modified, hash = hash)
        return CloudDuplicateItem(profile, file)
    }

    private fun group(
        items: List<CloudDuplicateItem>,
        folder: Boolean = false,
        confidence: String = "hash match"
    ) = RemoteDuplicateGroup("sig", confidence, items, folder)

    @Test
    fun retainedKeyIsNeverDeletableAcrossDifferentGroups() {
        val sharedOld = candidate("one", "/shared.mp4", "2026-01-01T00:00:00Z")
        val otherNew = candidate("two", "/other.mp4", "2026-02-01T00:00:00Z")
        val sharedNew = candidate("one", "/shared.mp4", "2026-03-01T00:00:00Z")
        val thirdOld = candidate("three", "/third.mp4", "2026-01-15T00:00:00Z")
        val requested = setOf(
            CloudDuplicateCleanupPolicy.key(sharedOld),
            CloudDuplicateCleanupPolicy.key(otherNew),
            CloudDuplicateCleanupPolicy.key(thirdOld)
        )
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(
                group(listOf(sharedOld, otherNew)),
                group(listOf(sharedNew, thirdOld))
            ),
            requested
        )
        // Each group protects its own survivor; across groups the sets
        // are exclusive and retention wins over deletion, so the shared
        // key (deletable in the first group, retained in the second)
        // is retained only.
        assertFalse(CloudDuplicateCleanupPolicy.key(sharedOld) in plan.deletableKeys)
        assertTrue(CloudDuplicateCleanupPolicy.key(sharedOld) in plan.retainedKeys)
        assertTrue(CloudDuplicateCleanupPolicy.key(thirdOld) in plan.deletableKeys)
        assertTrue(CloudDuplicateCleanupPolicy.key(otherNew) in plan.retainedKeys)
        // Group order does not matter: retention still wins.
        val reversed = CloudDuplicateCleanupPolicy.plan(
            listOf(
                group(listOf(sharedNew, thirdOld)),
                group(listOf(sharedOld, otherNew))
            ),
            requested
        )
        assertFalse(CloudDuplicateCleanupPolicy.key(sharedOld) in reversed.deletableKeys)
        assertTrue(CloudDuplicateCleanupPolicy.key(sharedOld) in reversed.retainedKeys)
    }

    @Test
    fun folderReviewOnlyKeyIsNeverDeletableFromAFileGroup() {
        val folderCopy = candidate("one", "/a", "2026-01-01T00:00:00Z", directory = true)
        val fileCopy = candidate("one", "/a", "2026-01-01T00:00:00Z")
        val survivor = candidate("two", "/b", "2026-02-01T00:00:00Z")
        val requested = setOf(
            CloudDuplicateCleanupPolicy.key(folderCopy),
            CloudDuplicateCleanupPolicy.key(survivor)
        )
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(
                group(listOf(folderCopy, survivor), folder = true, confidence = "folder name match"),
                group(listOf(fileCopy, survivor))
            ),
            requested
        )
        // The same key is review-only as a folder and would be
        // deletable as a file; review wins over deletion.
        assertTrue(CloudDuplicateCleanupPolicy.key(folderCopy) in plan.reviewOnlyKeys)
        assertFalse(CloudDuplicateCleanupPolicy.key(folderCopy) in plan.deletableKeys)
        assertTrue(CloudDuplicateCleanupPolicy.key(survivor) in plan.retainedKeys)
    }

    @Test
    fun emptyAndUnknownRequestsProduceAnEmptyPlan() {
        val only = candidate("one", "/a.mp4", "2026-01-01T00:00:00Z")
        val empty = CloudDuplicateCleanupPolicy.plan(emptyList(), setOf("anything"))
        assertTrue(empty.deletableKeys.isEmpty())
        assertTrue(empty.retainedKeys.isEmpty())
        assertTrue(empty.reviewOnlyKeys.isEmpty())
        // No selection means no survivor is retained either.
        val unselected = CloudDuplicateCleanupPolicy.plan(listOf(group(listOf(only))), emptySet())
        assertTrue(unselected.deletableKeys.isEmpty())
        assertTrue(unselected.retainedKeys.isEmpty())
        // A requested key that matches no group is ignored, and a group
        // with no items contributes nothing.
        val unknown = CloudDuplicateCleanupPolicy.plan(
            listOf(group(emptyList()), group(listOf(only))),
            setOf("https://nowhere.example::/missing.mp4")
        )
        assertTrue(unknown.deletableKeys.isEmpty())
        assertTrue(unknown.retainedKeys.isEmpty())
        assertTrue(CloudDuplicateCleanupPolicy.olderKeys(emptyList()).isEmpty())
        assertTrue(CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(only)))).isEmpty())
    }

    @Test
    fun confidenceSpellingGatesAutoSelectButNotTheManualPlan() {
        val older = candidate("one", "/a.mp4", "2026-01-01T00:00:00Z")
        val newer = candidate("two", "/b.mp4", "2026-02-01T00:00:00Z")
        // Auto-select requires the exact "hash match" spelling.
        for (confidence in listOf("Hash match", "hash match ", " hash match", "hash-match")) {
            assertTrue(
                confidence,
                CloudDuplicateCleanupPolicy.olderKeys(
                    listOf(group(listOf(older, newer), confidence = confidence))
                ).isEmpty()
            )
        }
        // The manual plan ignores confidence entirely: even a folder
        // name match in a non-folder group is deletable when requested.
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(group(listOf(older, newer), confidence = "folder name match")),
            setOf(CloudDuplicateCleanupPolicy.key(older), CloudDuplicateCleanupPolicy.key(newer))
        )
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(older)), plan.deletableKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(newer)), plan.retainedKeys)
    }

    @Test
    fun olderKeysWithTwoTiedNewestSelectsOnlyTheStrictlyOlder() {
        val older = candidate("one", "/a.mp4", "2026-01-01T00:00:00Z")
        val tiedNewA = candidate("two", "/b.mp4", "2026-02-01T00:00:00Z")
        val tiedNewB = candidate("three", "/c.mp4", "2026-02-01T03:00:00+03:00")
        assertEquals(
            setOf(CloudDuplicateCleanupPolicy.key(older)),
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(older, tiedNewA, tiedNewB))))
        )
        // The same key older in two groups is reported once.
        val otherNew = candidate("four", "/d.mp4", "2026-03-01T00:00:00Z")
        assertEquals(
            setOf(CloudDuplicateCleanupPolicy.key(older)),
            CloudDuplicateCleanupPolicy.olderKeys(
                listOf(
                    group(listOf(older, tiedNewA)),
                    group(listOf(older, otherNew))
                )
            )
        )
    }

    @Test
    fun mixedEpochSecondsAndIsoTimestampsNormaliseToMillis() {
        // 2026-01-01 as epoch seconds is normalised to millis before
        // comparison, so the genuinely older 2025 ISO copy is the one
        // auto-selected.
        val epochSeconds = candidate("one", "/a.mp4", "1767225600")
        val isoOlder = candidate("two", "/b.mp4", "2025-01-01T00:00:00Z")
        assertEquals(
            setOf(CloudDuplicateCleanupPolicy.key(isoOlder)),
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(epochSeconds, isoOlder))))
        )
        // Epoch seconds for the same instant as an ISO value ties.
        val isoSameInstant = candidate("five", "/e.mp4", "2026-01-01T00:00:00Z")
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(epochSeconds, isoSameInstant))))
                .isEmpty()
        )
        // Survivor selection uses the same normalisation: the
        // epoch-seconds copy is the newest and is retained.
        val plan = CloudDuplicateCleanupPolicy.plan(
            listOf(group(listOf(epochSeconds, isoOlder))),
            setOf(
                CloudDuplicateCleanupPolicy.key(epochSeconds),
                CloudDuplicateCleanupPolicy.key(isoOlder)
            )
        )
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(epochSeconds)), plan.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(isoOlder)), plan.deletableKeys)
        // Epoch millis for the same instant as an ISO value ties.
        val epochMillis = candidate("three", "/c.mp4", "1767225600000")
        val isoSame = candidate("four", "/d.mp4", "2026-01-01T00:00:00Z")
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(listOf(group(listOf(epochMillis, isoSame))))
                .isEmpty()
        )
    }

    @Test
    fun duplicateTwinOrderDecidesWhetherTimestampsAreUnknown() {
        val unknownFirst = candidate("one", "/a.mp4", "")
        val knownTwin = candidate("one", "/a.mp4", "2026-01-01T00:00:00Z")
        val newer = candidate("two", "/b.mp4", "2026-02-01T00:00:00Z")
        // The first copy per key wins: an unknown first timestamp blocks
        // auto-select even though its twin carries a known one.
        assertTrue(
            CloudDuplicateCleanupPolicy.olderKeys(
                listOf(group(listOf(unknownFirst, knownTwin, newer)))
            ).isEmpty()
        )
        // With the known copy first, the unknown twin is dropped and
        // auto-select proceeds, pinned as-is.
        assertEquals(
            setOf(CloudDuplicateCleanupPolicy.key(knownTwin)),
            CloudDuplicateCleanupPolicy.olderKeys(
                listOf(group(listOf(knownTwin, unknownFirst, newer)))
            )
        )
    }

    @Test
    fun survivorTieOnPathBreaksByRawBaseUrlSpelling() {
        val lower = candidate("one", "/same.mp4", "not-a-date", baseUrl = "https://a.example")
        val upper = candidate("two", "/same.mp4", "also-not-a-date", baseUrl = "https://B.example")
        val requested = setOf(
            CloudDuplicateCleanupPolicy.key(lower),
            CloudDuplicateCleanupPolicy.key(upper)
        )
        val plan = CloudDuplicateCleanupPolicy.plan(listOf(group(listOf(lower, upper))), requested)
        // Both timestamps unknown and paths equal: the lexicographically
        // greater raw baseUrl wins, and lowercase 'a' outranks 'B'.
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(lower)), plan.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(upper)), plan.deletableKeys)
        // An unselected copy is the survivor even with an unknown date
        // against a selected known-newest copy.
        val selectedNewest = candidate("three", "/new.mp4", "2026-02-01T00:00:00Z")
        val unselectedUnknown = candidate("four", "/old.mp4", "")
        val partial = CloudDuplicateCleanupPolicy.plan(
            listOf(group(listOf(selectedNewest, unselectedUnknown))),
            setOf(CloudDuplicateCleanupPolicy.key(selectedNewest))
        )
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(unselectedUnknown)), partial.retainedKeys)
        assertEquals(setOf(CloudDuplicateCleanupPolicy.key(selectedNewest)), partial.deletableKeys)
    }

    @Test
    fun snapshotPlaceholderHashAcceptsNoCurrentHash() {
        val realHash = "a".repeat(64)
        for (placeholder in listOf<String?>(null, "", "null", "NULL", " Null ", "{}", "{ }")) {
            val original = candidate("one", "/movie.mp4", "2026-01-01T00:00:00Z", hash = placeholder)
            // A placeholder expected digest is not identity evidence:
            // it accepts neither a real current hash nor another
            // placeholder.
            assertFalse(
                "placeholder=$placeholder",
                CloudDuplicateCleanupPolicy.matchesSnapshot(
                    original, original.file.copy(hash = realHash)
                )
            )
            assertFalse(
                CloudDuplicateCleanupPolicy.matchesSnapshot(
                    original, original.file.copy(hash = null)
                )
            )
        }
        // A real expected digest still rejects a placeholder current one.
        val original = candidate("one", "/movie.mp4", "2026-01-01T00:00:00Z", hash = realHash)
        assertFalse(
            CloudDuplicateCleanupPolicy.matchesSnapshot(original, original.file.copy(hash = "null"))
        )
    }

    @Test
    fun snapshotDirectorySizeRootAndUnknownModifiedEdges() {
        val folder = candidate("one", "/Movies", "2026-01-01T00:00:00Z", directory = true, size = 100, hash = "a".repeat(64))
        // Directory size is not part of the snapshot identity.
        assertTrue(
            CloudDuplicateCleanupPolicy.matchesSnapshot(folder, folder.file.copy(size = 999999))
        )
        // The root path canonicalises to "/" and matches itself.
        val root = candidate("one", "/", "2026-01-01T00:00:00Z", directory = true, hash = "a".repeat(64))
        assertTrue(
            CloudDuplicateCleanupPolicy.matchesSnapshot(root, root.file.copy(path = "//"))
        )
        // A blank candidate or current path never matches.
        val blank = candidate("one", "", "2026-01-01T00:00:00Z")
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(blank, blank.file.copy(path = "/")))
        val named = candidate("one", "/a.mp4", "2026-01-01T00:00:00Z")
        assertFalse(CloudDuplicateCleanupPolicy.matchesSnapshot(named, named.file.copy(path = " ")))
        // ".." segments are preserved, never resolved to another folder.
        val dotdot = candidate("one", "/Movies/../a.mp4", "2026-01-01T00:00:00Z", hash = "a".repeat(64))
        assertTrue(CloudDuplicateCleanupPolicy.matchesSnapshot(dotdot, dotdot.file))
        assertFalse(
            CloudDuplicateCleanupPolicy.matchesSnapshot(dotdot, dotdot.file.copy(path = "/a.mp4"))
        )
        // Identical unknown modified strings match; different ones do not.
        val unknown = candidate("one", "/a.mp4", "not-a-date", hash = "a".repeat(64))
        assertTrue(CloudDuplicateCleanupPolicy.matchesSnapshot(unknown, unknown.file))
        assertFalse(
            CloudDuplicateCleanupPolicy.matchesSnapshot(
                unknown, unknown.file.copy(modified = "also-not-a-date")
            )
        )
        assertFalse(
            CloudDuplicateCleanupPolicy.matchesSnapshot(
                unknown.copy(file = unknown.file.copy(modified = "")),
                unknown.file.copy(modified = "2026-01-01T00:00:00Z")
            )
        )
    }

    @Test
    fun keyDistinguishesAccountBasePathPortAndPathCase() {
        val base = candidate("one", "/Movies/a.mkv", "2026-01-01T00:00:00Z")
        val basePath = candidate(
            "one", "/Movies/a.mkv", "2026-01-01T00:00:00Z",
            baseUrl = "https://one.example/base"
        )
        val otherPort = candidate(
            "one", "/Movies/a.mkv", "2026-01-01T00:00:00Z",
            baseUrl = "https://one.example:8443"
        )
        val lowerPath = candidate("one", "/movies/a.mkv", "2026-01-01T00:00:00Z")
        val keys = listOf(base, basePath, otherPort, lowerPath)
            .map { CloudDuplicateCleanupPolicy.key(it) }
        assertEquals(4, keys.toSet().size)
        // "." segments collapse and a relative path canonicalises to the
        // same key as the absolute spelling, pinned as-is.
        val dotSegment = candidate("one", "/Movies/./a.mkv", "2026-01-01T00:00:00Z")
        val relative = candidate("one", "Movies/a.mkv", "2026-01-01T00:00:00Z")
        assertEquals(
            CloudDuplicateCleanupPolicy.key(base),
            CloudDuplicateCleanupPolicy.key(dotSegment)
        )
        assertEquals(
            CloudDuplicateCleanupPolicy.key(base),
            CloudDuplicateCleanupPolicy.key(relative)
        )
    }

    @Test
    fun executorErrorAndCallbackFailuresDoNotStopTheBatch() {
        // An Error (not Exception) from attempt is reported for that
        // candidate only; later candidates still run.
        val attempted = mutableListOf<String>()
        val failures = mutableListOf<String>()
        val progress = mutableListOf<Int>()
        CloudDuplicateCleanupExecutor.execute(
            candidates = listOf("first", "boom", "third"),
            attempt = { candidate ->
                attempted += candidate
                if (candidate == "boom") throw AssertionError("fatal")
                null
            },
            onFailure = { candidate, message -> failures += "$candidate:$message" },
            onProgress = { progress += it }
        )
        assertEquals(listOf("first", "boom", "third"), attempted)
        assertEquals(listOf("boom:fatal"), failures)
        assertEquals(listOf(1, 2, 3), progress)

        // A throwing onFailure does not stop progress or later
        // candidates.
        val attempted2 = mutableListOf<String>()
        val progress2 = mutableListOf<Int>()
        CloudDuplicateCleanupExecutor.execute(
            candidates = listOf("bad", "later"),
            attempt = { candidate -> attempted2 += candidate; "nope" },
            onFailure = { _, _ -> throw IllegalStateException("reporter down") },
            onProgress = { progress2 += it }
        )
        assertEquals(listOf("bad", "later"), attempted2)
        assertEquals(listOf(1, 2), progress2)

        // A throwing onProgress likewise does not stop the batch.
        val attempted3 = mutableListOf<String>()
        CloudDuplicateCleanupExecutor.execute(
            candidates = listOf("first", "second"),
            attempt = { candidate -> attempted3 += candidate; null },
            onFailure = { _, _ -> },
            onProgress = { throw AssertionError("progress down") }
        )
        assertEquals(listOf("first", "second"), attempted3)

        // Cancellation still stops the batch immediately.
        val attempted4 = mutableListOf<String>()
        var cancelled: Throwable? = null
        try {
            CloudDuplicateCleanupExecutor.execute(
                candidates = listOf("first", "stop", "third"),
                attempt = { candidate ->
                    attempted4 += candidate
                    if (candidate == "stop") throw InterruptedException("cancelled")
                    null
                },
                onFailure = { _, _ -> },
                onProgress = { }
            )
        } catch (caught: InterruptedException) {
            cancelled = caught
        }
        assertEquals("cancelled", cancelled?.message)
        assertEquals(listOf("first", "stop"), attempted4)
    }

    @Test
    fun executorRecordsEmptyAndMessagelessFailuresAndContinues() {
        val failures = mutableListOf<String>()
        val progress = mutableListOf<Int>()
        CloudDuplicateCleanupExecutor.execute(
            candidates = listOf("empty", "messageless", "ok"),
            attempt = { candidate ->
                when (candidate) {
                    "empty" -> ""
                    "messageless" -> throw RuntimeException()
                    else -> null
                }
            },
            onFailure = { candidate, message -> failures += "$candidate:[$message]" },
            onProgress = { progress += it }
        )
        assertEquals(listOf("empty:[Delete failed]", "messageless:[Delete failed]"), failures)
        assertEquals(listOf(1, 2, 3), progress)
        // An empty candidate list does nothing at all.
        CloudDuplicateCleanupExecutor.execute(
            candidates = emptyList<String>(),
            attempt = { throw AssertionError("must not run") },
            onFailure = { _, _ -> throw AssertionError("must not run") },
            onProgress = { throw AssertionError("must not run") }
        )
    }

    @Test
    fun executeAfterVerificationFailureOrderAndResult() {
        val calls = mutableListOf<String>()
        val result = CloudDuplicateCleanupExecutor.executeAfterVerification(
            verify = { calls += "verify" },
            checkpoint = { calls += "checkpoint" },
            delete = { calls += "delete"; "done" }
        )
        assertEquals("done", result)
        assertEquals(listOf("verify", "checkpoint", "delete"), calls)

        // A failing verify runs neither checkpoint nor delete.
        val calls2 = mutableListOf<String>()
        var verifyError: Throwable? = null
        try {
            CloudDuplicateCleanupExecutor.executeAfterVerification(
                verify = { calls2 += "verify"; throw IllegalStateException("stale") },
                checkpoint = { calls2 += "checkpoint" },
                delete = { calls2 += "delete" }
            )
        } catch (caught: IllegalStateException) {
            verifyError = caught
        }
        assertEquals("stale", verifyError?.message)
        assertEquals(listOf("verify"), calls2)

        // A failing delete propagates after verification and checkpoint.
        val calls3 = mutableListOf<String>()
        var deleteError: Throwable? = null
        try {
            CloudDuplicateCleanupExecutor.executeAfterVerification(
                verify = { calls3 += "verify" },
                checkpoint = { calls3 += "checkpoint" },
                delete = { calls3 += "delete"; throw IllegalStateException("denied") }
            )
        } catch (caught: IllegalStateException) {
            deleteError = caught
        }
        assertEquals("denied", deleteError?.message)
        assertEquals(listOf("verify", "checkpoint", "delete"), calls3)
    }

    @Test
    fun throwIfCancelledIgnoresNonCancelledResults() {
        // None of these throw.
        CloudDuplicateCleanupPolicy.throwIfCancelled(ApiResult.Loading)
        CloudDuplicateCleanupPolicy.throwIfCancelled(ApiResult.Success("ok"))
        CloudDuplicateCleanupPolicy.throwIfCancelled(ApiResult.Failure("denied"))
    }
}
