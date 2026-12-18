package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class DuplicateCleanupPlanSinglePassTest {
    private fun item(uri: String, modified: Long) =
        MediaItem(0, "$uri.mp4", uri, 100, "video/mp4", modified, "hash")

    /**
     * The pre-optimization multi-pass plan, kept as the semantic
     * reference, with the retained-wins reconciliation for
     * overlapping groups and the trimmed-key survivor tie-break.
     */
    private fun oldPlan(
        groups: List<List<MediaItem>>,
        requestedUris: Set<String>
    ): LocalDuplicateCleanupPlan {
        val distinctGroups = groups
            .map { group -> group.distinctBy { it.uri } }
            .filter { it.size > 1 }
        val members = distinctGroups.flatten().mapTo(linkedSetOf()) { it.uri }
        val stale = requestedUris - members
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()
        distinctGroups.forEach { group ->
            val selected = group.filter { it.uri in requestedUris }
            if (selected.isEmpty()) return@forEach
            val unselected = group.filterNot { it.uri in requestedUris }
            if (unselected.isNotEmpty()) {
                retained += unselected.map { it.uri }
                deletable += selected.map { it.uri }
            } else {
                val survivor = group.maxWithOrNull(
                    compareBy<MediaItem> { it.modified }.thenBy { DuplicateCleanupPolicy.uriKey(it.uri) }
                ) ?: return@forEach
                retained += survivor.uri
                selected.filterNot { it.uri == survivor.uri }.forEach { deletable += it.uri }
            }
        }
        val retainedKeys = retained.mapTo(linkedSetOf()) {
            DuplicateCleanupPolicy.uriKey(it)
        }
        deletable.removeAll { DuplicateCleanupPolicy.uriKey(it) in retainedKeys }
        return LocalDuplicateCleanupPlan(deletable, retained, stale)
    }

    private fun oldProtected(
        groups: List<List<MediaItem>>,
        requestedUris: Set<String>
    ): Set<String> =
        groups.mapNotNull { group ->
            val distinct = group.distinctBy { it.uri }
            if (distinct.size > 1 && distinct.all { it.uri in requestedUris }) {
                distinct.maxWithOrNull(
                    compareBy<MediaItem> { it.modified }.thenBy { DuplicateCleanupPolicy.uriKey(it.uri) }
                )?.uri
            } else {
                null
            }
        }.toSet()

    private fun assertSamePlan(
        groups: List<List<MediaItem>>,
        requested: Set<String>
    ) {
        val expected = oldPlan(groups, requested)
        val actual = DuplicateCleanupPolicy.plan(groups, requested)
        // Lists, not sets: insertion order feeds the confirmation listing.
        assertEquals(expected.deletableUris.toList(), actual.deletableUris.toList())
        assertEquals(expected.retainedUris.toList(), actual.retainedUris.toList())
        assertEquals(expected.staleUris.toList(), actual.staleUris.toList())
        assertEquals(
            oldProtected(groups, requested).toList(),
            DuplicateCleanupPolicy.protectedUris(groups, requested).toList()
        )
        assertEquals(
            (requested - oldProtected(groups, requested)).toList(),
            DuplicateCleanupPolicy.safeSelection(groups, requested).toList()
        )
    }

    @Test
    fun duplicateUriInGroupKeepsFirstOccurrenceForSurvivor() {
        // The later copy of content://a is newer but distinctBy dropped it,
        // so the survivor is content://b.
        val group = listOf(
            item("content://a", 100),
            item("content://b", 200),
            item("content://a", 300)
        )
        val plan = DuplicateCleanupPolicy.plan(
            listOf(group), setOf("content://a", "content://b")
        )
        assertEquals(listOf("content://a"), plan.deletableUris.toList())
        assertEquals(listOf("content://b"), plan.retainedUris.toList())
        assertSamePlan(listOf(group), setOf("content://a", "content://b"))
    }

    @Test
    fun groupCollapsingToOneDistinctUriIsStaleNotDeletable() {
        val group = listOf(item("content://a", 100), item("content://a", 200))
        assertSamePlan(listOf(group), setOf("content://a"))
        val plan = DuplicateCleanupPolicy.plan(listOf(group), setOf("content://a"))
        assertEquals(listOf("content://a"), plan.staleUris.toList())
    }

    @Test
    fun uriSharedByTwoGroupsKeepsFirstInsertionOrder() {
        val groups = listOf(
            listOf(item("content://a", 1), item("content://b", 2)),
            listOf(item("content://b", 3), item("content://c", 4))
        )
        assertSamePlan(groups, setOf("content://a", "content://b", "content://c"))
        assertSamePlan(groups, setOf("content://b"))
        assertSamePlan(groups, emptySet())
        assertSamePlan(emptyList(), setOf("content://a"))
    }

    @Test
    fun matchesOldMultiPassPlanOnRandomGroups() {
        val random = Random(22)
        val uris = listOf("content://a", "content://b", "content://c", "content://d", "content://e")
        repeat(2_000) {
            val groups = List(random.nextInt(0, 5)) {
                List(random.nextInt(0, 6)) {
                    item(uris.random(random), listOf(1L, 2L, 2L, 3L).random(random))
                }
            }
            val requested = (uris + "content://stale")
                .shuffled(random)
                .take(random.nextInt(0, 7))
                .toSet()
            assertSamePlan(groups, requested)
        }
    }
}
