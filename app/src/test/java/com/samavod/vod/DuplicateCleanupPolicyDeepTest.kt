package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 48: deep edges of [DuplicateCleanupPolicy] beyond the
 * basic protect/plan/snapshot coverage in [DuplicateCleanupPolicyTest].
 * This is a destructive path, so survivor choice, overlapping groups
 * and stale/blank requests are pinned exactly as they behave today,
 * quirks included; nothing here fixes them.
 */
class DuplicateCleanupPolicyDeepTest {

    private fun item(
        name: String,
        uri: String,
        modified: Long,
        size: Long = 100,
        mime: String = "video/mp4",
        hash: String = "hash"
    ) = MediaItem(0, name, uri, size, mime, modified, hash)

    @Test
    fun emptyInputsPlanNothingAndBlankRequestIsStaleVerbatim() {
        val empty = DuplicateCleanupPolicy.plan(emptyList(), emptySet())
        assertEquals(emptySet<String>(), empty.deletableUris)
        assertEquals(emptySet<String>(), empty.retainedUris)
        assertEquals(emptySet<String>(), empty.staleUris)
        // A blank requested URI identifies nothing; it is reported
        // stale exactly as spelled, never silently dropped.
        val blank = DuplicateCleanupPolicy.plan(
            listOf(listOf(item("a.mp4", "content://a", 1), item("b.mp4", "content://b", 2))),
            setOf("   ")
        )
        assertEquals(emptySet<String>(), blank.deletableUris)
        assertEquals(emptySet<String>(), blank.retainedUris)
        assertEquals(setOf("   "), blank.staleUris)
    }

    @Test
    fun groupWithNothingSelectedRetainsNothing() {
        // Asymmetry pinned as-is: unselected copies are listed as
        // retained only when something in the group was selected.
        val group = listOf(item("a.mp4", "content://a", 1), item("b.mp4", "content://b", 2))
        val plan = DuplicateCleanupPolicy.plan(listOf(group), setOf("content://elsewhere"))
        assertEquals(emptySet<String>(), plan.deletableUris)
        assertEquals(emptySet<String>(), plan.retainedUris)
        assertEquals(setOf("content://elsewhere"), plan.staleUris)
    }

    @Test
    fun selectedNewestIsDeletableWhenAnOlderCopyStays() {
        val group = listOf(
            item("new.mp4", "content://new", 300),
            item("mid.mp4", "content://mid", 200),
            item("old.mp4", "content://old", 100)
        )
        val plan = DuplicateCleanupPolicy.plan(
            listOf(group), setOf("content://new", "content://mid")
        )
        assertEquals(setOf("content://new", "content://mid"), plan.deletableUris)
        assertEquals(setOf("content://old"), plan.retainedUris)
        assertEquals(emptySet<String>(), plan.staleUris)
        // Nothing is protected while any copy remains unselected.
        assertEquals(
            emptySet<String>(),
            DuplicateCleanupPolicy.protectedUris(
                listOf(group), setOf("content://new", "content://mid")
            )
        )
    }

    @Test
    fun survivorTieBreaksByLargestRawUriSpelling() {
        val group = listOf(
            item("a.mp4", "content://a", 100),
            item("z.mp4", "content://z", 100),
            item("m.mp4", "content://m", 100)
        )
        val requested = setOf("content://a", "content://z", "content://m")
        assertEquals(
            setOf("content://z"),
            DuplicateCleanupPolicy.protectedUris(listOf(group), requested)
        )
        val plan = DuplicateCleanupPolicy.plan(listOf(group), requested)
        assertEquals(setOf("content://z"), plan.retainedUris)
        assertEquals(setOf("content://a", "content://m"), plan.deletableUris)
    }

    @Test
    fun paddedSurvivorSpellingWinsTieBreakByTrimmedKey() {
        // The tie-break compares the trimmed URI key, so the padded
        // " content://z " (key content://z) beats clean "content://a"
        // instead of losing on its leading space. The retained
        // spelling is still the stored one, so deletion targets
        // stay exact.
        val group = listOf(
            item("z.mp4", " content://z ", 100),
            item("a.mp4", "content://a", 100)
        )
        val requested = setOf("content://z", "content://a")
        assertEquals(
            setOf(" content://z "),
            DuplicateCleanupPolicy.protectedUris(listOf(group), requested)
        )
        val plan = DuplicateCleanupPolicy.plan(listOf(group), requested)
        assertEquals(setOf(" content://z "), plan.retainedUris)
        assertEquals(setOf("content://a"), plan.deletableUris)
        assertEquals(emptySet<String>(), plan.staleUris)
    }

    @Test
    fun twinRequestSpellingsSelectStoredSpellingOnce() {
        val group = listOf(
            item("a.mp4", "content://a", 100),
            item("b.mp4", "content://b", 200)
        )
        val plan = DuplicateCleanupPolicy.plan(
            listOf(group), setOf("content://a", " content://a ")
        )
        // Both spellings are members (neither is stale), but the
        // deletable set carries the stored spelling exactly once.
        assertEquals(setOf("content://a"), plan.deletableUris)
        assertEquals(setOf("content://b"), plan.retainedUris)
        assertEquals(emptySet<String>(), plan.staleUris)
    }

    @Test
    fun overlappingGroupsRetainedWinsOverDeletableInPlan() {
        // plan() decides per group, then reconciles: a URI that is
        // the survivor of one group and a non-survivor of another is
        // retained only, never also deletable -- retained wins, the
        // same rule protectedUris/safeSelection apply.
        val first = listOf(
            item("a.mp4", "content://a", 100),
            item("b.mp4", "content://b", 300)
        )
        val second = listOf(
            item("b.mp4", "content://b", 300),
            item("c.mp4", "content://c", 500)
        )
        val requested = setOf("content://a", "content://b", "content://c")
        val plan = DuplicateCleanupPolicy.plan(listOf(first, second), requested)
        assertEquals(setOf("content://b", "content://c"), plan.retainedUris)
        assertEquals(setOf("content://a"), plan.deletableUris)
        assertTrue("content://b" in plan.retainedUris)
        assertFalse("content://b" in plan.deletableUris)
        // plan() now agrees with protectedUris/safeSelection: both
        // group survivors are protected, so only "a" is safe to delete.
        assertEquals(
            setOf("content://b", "content://c"),
            DuplicateCleanupPolicy.protectedUris(listOf(first, second), requested)
        )
        assertEquals(
            setOf("content://a"),
            DuplicateCleanupPolicy.safeSelection(listOf(first, second), requested)
        )
        // Reconciliation is by trimmed key, so a padded retained
        // spelling also protects the clean deletable spelling.
        val paddedFirst = listOf(
            item("a.mp4", "content://a", 100),
            item("b.mp4", " content://b ", 300)
        )
        val paddedPlan = DuplicateCleanupPolicy.plan(
            listOf(paddedFirst, second), requested
        )
        assertEquals(
            setOf(" content://b ", "content://c"), paddedPlan.retainedUris
        )
        assertEquals(setOf("content://a"), paddedPlan.deletableUris)
    }

    @Test
    fun planPreservesGroupThenMemberInsertionOrder() {
        val first = listOf(
            item("a1.mp4", "content://a1", 1),
            item("a2.mp4", "content://a2", 2),
            item("a3.mp4", "content://a3", 3)
        )
        val second = listOf(
            item("b1.mp4", "content://b1", 1),
            item("b2.mp4", "content://b2", 2)
        )
        val requested = setOf(
            "content://a1", "content://a2", "content://a3",
            "content://b1", "content://b2"
        )
        val plan = DuplicateCleanupPolicy.plan(listOf(first, second), requested)
        assertEquals(
            listOf("content://a1", "content://a2", "content://b1"),
            plan.deletableUris.toList()
        )
        assertEquals(
            listOf("content://a3", "content://b2"),
            plan.retainedUris.toList()
        )
    }

    @Test
    fun protectedIgnoresEmptySingleBlankAndStaleRequests() {
        assertEquals(
            emptySet<String>(),
            DuplicateCleanupPolicy.protectedUris(emptyList(), setOf("content://a"))
        )
        assertEquals(
            emptySet<String>(),
            DuplicateCleanupPolicy.protectedUris(
                listOf(listOf(item("a.mp4", "content://a", 1))),
                setOf("content://a")
            )
        )
        // Blank-URI rows never join a group, so this is still a
        // single-copy group with nothing to protect.
        assertEquals(
            emptySet<String>(),
            DuplicateCleanupPolicy.protectedUris(
                listOf(
                    listOf(
                        item("a.mp4", "content://a", 1),
                        item("blank.mp4", "  ", 999)
                    )
                ),
                setOf("content://a", "  ")
            )
        )
        // A stale extra request does not unprotect the survivor.
        val pair = listOf(item("a.mp4", "content://a", 1), item("b.mp4", "content://b", 2))
        assertEquals(
            setOf("content://b"),
            DuplicateCleanupPolicy.protectedUris(
                listOf(pair), setOf("content://a", "content://b", "content://gone")
            )
        )
    }

    @Test
    fun safeSelectionKeepsStaleAndBlankRequestsForGeneralDeletion() {
        // safeSelection is the general-library path: only protected
        // survivors are removed; stale/blank spellings pass through
        // untouched for the caller to handle.
        val pair = listOf(item("a.mp4", "content://a", 1), item("b.mp4", "content://b", 2))
        val requested = setOf("content://a", " content://b ", "content://gone", "  ")
        assertEquals(
            setOf("content://a", "content://gone", "  "),
            DuplicateCleanupPolicy.safeSelection(listOf(pair), requested)
        )
    }

    @Test
    fun distinctCopiesFiltersBlankAndKeepsFirstSpelling() {
        val group = listOf(
            item("a.mp4", " content://a ", 100),
            item("a2.mp4", "content://a", 200),
            item("blank.mp4", "   ", 300),
            item("b.mp4", "content://b", 50)
        )
        val distinct = DuplicateCleanupPolicy.distinctCopies(group)
        assertEquals(listOf(" content://a ", "content://b"), distinct.map { it.uri })
        // First occurrence wins, including its older modified stamp.
        assertEquals(100L, distinct[0].modified)
        assertEquals("content://a", DuplicateCleanupPolicy.uriKey(" content://a "))
        assertEquals("", DuplicateCleanupPolicy.uriKey("   "))
    }

    @Test
    fun matchesMetadataMimeDerivationAndNameCaseSensitivity() {
        val indexed = item("movie.mkv", "content://movie", 200, mime = "")
        // Blank mime on both sides derives from the name extension.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mkv", "application/octet-stream", 100, 200
            )
        )
        // A padded current name passes the trimmed name comparison
        // and mime derivation reads the trimmed name too, so the
        // extension is "mkv", not "mkv ", and the guard passes.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, " movie.mkv ", "null", 100, 200
            )
        )
        // The same holds when the indexed name is the padded one.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                item(" movie.mkv ", "content://movie", 200, mime = ""),
                "movie.mkv", "null", 100, 200
            )
        )
        // Name comparison is trimmed but case-sensitive.
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "Movie.mkv", "", 100, 200
            )
        )
        // A specific mime that differs from the derived one fails,
        // even with identical name/size/modified.
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mkv", "audio/mp4", 100, 200
            )
        )
    }

    @Test
    fun matchesMetadataExactSizeAndModifiedIncludingNegatives() {
        val indexed = item("movie.mp4", "content://movie", -5, size = -1)
        // No clamping in the guard: equal negative values match,
        // any difference fails.
        assertTrue(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", -1, -5
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", 0, -5
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesMetadata(
                indexed, "movie.mp4", "video/mp4", -1, 0
            )
        )
    }

    @Test
    fun matchesSnapshotPlaceholderHashesNeverMatchEachOther() {
        // Identical placeholders are still not a hash: blank, "null"
        // and "{}" on both sides never satisfy the guard.
        for (placeholder in listOf("", "   ", "null", " NULL ", "{}", "{ }")) {
            val indexed = item("movie.mp4", "content://movie", 200, hash = placeholder)
            assertFalse(
                "placeholder <$placeholder> must not match",
                DuplicateCleanupPolicy.matchesSnapshot(
                    indexed,
                    LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, placeholder)
                )
            )
        }
    }

    @Test
    fun matchesSnapshotUnknownHashSpellingFoldsCaseAndPadding() {
        // Non-digest hash formats keep a trimmed, case-folded key, so
        // the same unknown-format hash in another spelling matches,
        // while a different one still fails.
        val indexed = item("movie.mp4", "content://movie", 200, hash = " Hash-ABC ")
        assertTrue(
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, "hash-abc")
            )
        )
        assertFalse(
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, "hash-abd")
            )
        )
        // Metadata mismatch fails even when the hash matches.
        assertFalse(
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 101, 200, "hash-abc")
            )
        )
    }
}
