package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import kotlin.random.Random

class BulkTransferPreflightSingleLowercaseTest {
    private fun file(name: String, path: String) =
        RemoteEntry(name, path, false, 10L, "2025-01-01T00:00:00Z")

    /** Reference: the previous groupingBy + per-item lowercase algorithm. */
    private fun reference(
        items: List<RemoteEntry>,
        existingNames: Set<String>
    ): Pair<List<String>, List<Pair<String, BulkTransferConflictReason>>> {
        val existing = existingNames.mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }
        val counts = items.groupingBy { it.name.lowercase(Locale.ROOT) }.eachCount()
        val allowed = mutableListOf<String>()
        val conflicts = mutableListOf<Pair<String, BulkTransferConflictReason>>()
        items.forEach { item ->
            val name = item.name.lowercase(Locale.ROOT)
            when {
                name in existing ->
                    conflicts += item.path to BulkTransferConflictReason.DESTINATION_EXISTS
                (counts[name] ?: 0) > 1 ->
                    conflicts += item.path to BulkTransferConflictReason.DUPLICATE_SELECTION
                else -> allowed += item.path
            }
        }
        return allowed to conflicts
    }

    @Test
    fun destinationConflictStillWinsOverDuplicateSelection() {
        val items = listOf(file("A.mkv", "/1/A.mkv"), file("a.MKV", "/2/a.MKV"))
        val result = BulkTransferPreflightPolicy.evaluate(items, setOf("a.mkv"))
        assertEquals(emptyList<String>(), result.allowed.map { it.path })
        assertEquals(
            listOf(
                BulkTransferConflictReason.DESTINATION_EXISTS,
                BulkTransferConflictReason.DESTINATION_EXISTS
            ),
            result.conflicts.map { it.reason }
        )
    }

    @Test
    fun emptySelectionAndEmptyDestinationStayEmpty() {
        val result = BulkTransferPreflightPolicy.evaluate(emptyList(), emptySet())
        assertEquals(emptyList<String>(), result.allowed.map { it.path })
        assertEquals(0, result.conflicts.size)
    }

    @Test
    fun matchesReferenceOnSeededRandomSelections() {
        val pool = listOf("a.mkv", "A.MKV", "b.mp4", "B.MP4", "c.mkv", "İ.mkv", "d.mkv")
        val random = Random(20261216)
        repeat(500) {
            val items = List(random.nextInt(0, 12)) { index ->
                file(pool.random(random), "/src/$index/item")
            }
            val existing = pool.shuffled(random).take(random.nextInt(0, 4)).toSet()
            val expected = reference(items, existing)
            val actual = BulkTransferPreflightPolicy.evaluate(items, existing)
            assertEquals(expected.first, actual.allowed.map { it.path })
            assertEquals(
                expected.second,
                actual.conflicts.map { it.item.path to it.reason }
            )
        }
    }
}
