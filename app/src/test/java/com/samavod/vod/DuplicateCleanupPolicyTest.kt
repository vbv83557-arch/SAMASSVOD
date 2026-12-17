package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class DuplicateCleanupPolicyTest {
    private fun item(name: String, uri: String, modified: Long) =
        MediaItem(0, name, uri, 100, "video/mp4", modified, "hash")

    @Test
    fun protectsNewestCopyWhenEveryDuplicateIsSelected() {
        val group = listOf(
            item("movie.mp4", "content://old", 100),
            item("movie-copy.mp4", "content://new", 200)
        )

        assertEquals(setOf("content://new"), DuplicateCleanupPolicy.protectedUris(listOf(group), setOf("content://old", "content://new")))
        assertEquals(setOf("content://old"), DuplicateCleanupPolicy.safeSelection(listOf(group), setOf("content://old", "content://new")))
    }

    @Test
    fun allowsRemovingSelectedSubsetWithoutBlockingRemainingCopy() {
        val group = listOf(
            item("movie.mp4", "content://old", 100),
            item("movie-copy.mp4", "content://new", 200)
        )

        assertEquals(emptySet<String>(), DuplicateCleanupPolicy.protectedUris(listOf(group), setOf("content://old")))
        assertEquals(setOf("content://old"), DuplicateCleanupPolicy.safeSelection(listOf(group), setOf("content://old")))
    }

    @Test
    fun protectsOneNewestCopyInEachFullySelectedGroup() {
        val first = listOf(item("a.mp4", "content://a1", 1), item("a2.mp4", "content://a2", 2))
        val second = listOf(item("b.mp4", "content://b1", 3), item("b2.mp4", "content://b2", 4))
        val requested = setOf("content://a1", "content://a2", "content://b1", "content://b2")

        assertEquals(setOf("content://a2", "content://b2"), DuplicateCleanupPolicy.protectedUris(listOf(first, second), requested))
        assertEquals(setOf("content://a1", "content://b1"), DuplicateCleanupPolicy.safeSelection(listOf(first, second), requested))
    }

    @Test
    fun localSnapshotRequiresMatchingMetadataAndContentHash() {
        val indexed = item("movie.mp4", "content://movie", 200)
        val matching = LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, "hash")
        assertEquals(true, DuplicateCleanupPolicy.matchesSnapshot(indexed, matching))
    }

    @Test
    fun localSnapshotRejectsChangedMetadataOrContentHash() {
        val indexed = item("movie.mp4", "content://movie", 200)
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("renamed.mp4", "video/mp4", 100, 200, "hash")
            )
        )
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 101, 200, "hash")
            )
        )
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, "changed-hash")
            )
        )
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 201, "hash")
            )
        )
    }

    @Test
    fun localSnapshotSeesTwinNameMimeAndHashSpellings() {
        val digest = "a".repeat(64)
        val indexed = MediaItem(0, " movie.mp4 ", "content://movie", 100, "Video/MP4; codecs=avc1", 200, "SHA256:" + digest.uppercase())
        assertEquals(
            true,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, digest)
            )
        )
        // A genuinely different digest or mime still fails the guard.
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, "b".repeat(64))
            )
        )
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed,
                LocalDocumentSnapshot("movie.mp4", "audio/mp4", 100, 200, digest)
            )
        )
        // A blank indexed hash never matches, twin spellings or not.
        assertEquals(
            false,
            DuplicateCleanupPolicy.matchesSnapshot(
                indexed.copy(hash = "null"),
                LocalDocumentSnapshot("movie.mp4", "video/mp4", 100, 200, digest)
            )
        )
    }

    @Test
    fun duplicateOnlyPlanNeverDeletesStaleSelectionOutsideCurrentGroups() {
        val current = listOf(
            listOf(item("a.mp4", "content://a1", 1), item("a-copy.mp4", "content://a2", 2))
        )

        val plan = DuplicateCleanupPolicy.plan(current, setOf("content://a1", "content://removed"))

        assertEquals(setOf("content://a1"), plan.deletableUris)
        assertEquals(setOf("content://a2"), plan.retainedUris)
        assertEquals(setOf("content://removed"), plan.staleUris)
    }

    @Test
    fun duplicateOnlyPlanKeepsNewestWhenAllCurrentCopiesAreSelected() {
        val group = listOf(
            item("old.mp4", "content://old", 100),
            item("new.mp4", "content://new", 200)
        )

        val plan = DuplicateCleanupPolicy.plan(listOf(group), setOf("content://old", "content://new"))

        assertEquals(setOf("content://old"), plan.deletableUris)
        assertEquals(setOf("content://new"), plan.retainedUris)
        assertEquals(emptySet<String>(), plan.staleUris)
    }

    @Test
    fun duplicateOnlyPlanTreatsSingleRemainingItemAsStaleNotDeletable() {
        val onlyCopy = listOf(item("only.mp4", "content://only", 100))

        val plan = DuplicateCleanupPolicy.plan(listOf(onlyCopy), setOf("content://only"))

        assertEquals(emptySet<String>(), plan.deletableUris)
        assertEquals(emptySet<String>(), plan.retainedUris)
        assertEquals(setOf("content://only"), plan.staleUris)
    }

    @Test
    fun duplicateOnlyPlanKeepsUnselectedCopyAndDeletesOnlySelectedSubset() {
        val group = listOf(
            item("selected.mp4", "content://selected", 200),
            item("remaining.mp4", "content://remaining", 100)
        )

        val plan = DuplicateCleanupPolicy.plan(listOf(group), setOf("content://selected"))

        assertEquals(setOf("content://selected"), plan.deletableUris)
        assertEquals(setOf("content://remaining"), plan.retainedUris)
    }

    @Test
    fun twinUriSpellingsAreOneCopyNeverDeletableAgainstItself() {
        // One real copy under padded + clean spellings, plus a blank row:
        // not a multi-copy group, so nothing is deletable or protected.
        val group = listOf(
            item("movie.mp4", " content://only ", 100),
            item("movie.mp4", "content://only", 100),
            item("blank.mp4", "  ", 100)
        )
        val plan = DuplicateCleanupPolicy.plan(listOf(group), setOf("content://only", " content://only "))
        assertEquals(emptySet<String>(), plan.deletableUris)
        assertEquals(emptySet<String>(), plan.retainedUris)
        assertEquals(setOf("content://only", " content://only "), plan.staleUris)
        assertEquals(emptySet<String>(), DuplicateCleanupPolicy.protectedUris(listOf(group), setOf("content://only")))

        // A padded request still selects the real second copy, and the
        // survivor is protected under either spelling.
        val pair = listOf(item("a.mp4", "content://a", 100), item("b.mp4", "content://b", 200))
        val pairPlan = DuplicateCleanupPolicy.plan(listOf(pair), setOf(" content://a "))
        assertEquals(setOf("content://a"), pairPlan.deletableUris)
        assertEquals(setOf("content://b"), pairPlan.retainedUris)
        assertEquals(
            setOf("content://b"),
            DuplicateCleanupPolicy.protectedUris(listOf(pair), setOf("content://a", " content://b "))
        )
        assertEquals(
            setOf("content://a"),
            DuplicateCleanupPolicy.safeSelection(listOf(pair), setOf("content://a", " content://b "))
        )
    }
}
