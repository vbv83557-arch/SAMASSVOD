package com.samavod.vod

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateCleanupEngineSinglePassTest {
    private fun item(uri: String, modified: Long, size: Long = 100) =
        MediaItem(0, uri.substringAfterLast('/'), uri, size, "video/mp4", modified, "same-hash")

    private fun engine(current: MutableList<MediaItem>) = DuplicateCleanupEngine(
        groupsProvider = {
            current.filter { it.hash.isNotBlank() }
                .groupBy { it.hash }
                .values
                .map { group -> group.distinctBy { it.uri } }
        },
        itemsProvider = { current.toList() },
        existsItem = { candidate -> current.any { it.uri == candidate.uri } },
        deleteItem = { candidate ->
            val removed = current.removeAll { it.uri == candidate.uri }
            removed
        },
    )

    @Test fun pureHelpersMatchLegacyOnRandomGroups() {
        val random = Random(23)
        val engine = engine(mutableListOf())
        repeat(2_000) {
            val group = (0 until random.nextInt(0, 8)).map {
                item("content://${random.nextInt(0, 5)}",
                    random.nextLong(-1, 4), random.nextLong(0, 1_000))
            }
            val distinct = group.distinctBy { it.uri }
            // keepNewest refuses to rank when any distinct copy has an
            // unknown (non-positive) time, as autoSelect does.
            val survivor = if (distinct.any { it.modified <= 0L }) null else distinct.maxWithOrNull(
                compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri
            val reclaimSurvivor = distinct.maxWithOrNull(
                compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri
            assertEquals(distinct.filterNot { it.uri == reclaimSurvivor }.sumOf { it.size },
                engine.reclaimable(group))
            assertEquals(survivor, engine.keepNewest(group))
            val legacyAuto = if (distinct.size < 2 || distinct.any { it.modified <= 0L }) {
                emptySet()
            } else {
                val newest = distinct.maxOf { it.modified }
                distinct.filter { it.modified < newest }.mapTo(linkedSetOf()) { it.uri }
            }
            assertEquals(legacyAuto, engine.autoSelect(group))
        }
    }

    @Test fun selectingEveryCopyOfThreeRetainsNewestOnly() {
        val a = item("content://a", 100)
        val b = item("content://b", 200)
        val c = item("content://c", 300)
        val current = mutableListOf(a, b, c)
        val result = engine(current).removeDuplicates(setOf(a.uri, b.uri, c.uri))
        assertEquals(setOf(a.uri, b.uri), result.deletedUris)
        assertEquals(setOf(c.uri), result.retainedUris)
        assertTrue(result.failedUris.isEmpty())
        assertEquals(listOf(c.uri), current.map { it.uri })
    }

    @Test fun unknownAndSingleCopySelectionsAreReportedNotDeleted() {
        val only = item("content://only", 100)
        val current = mutableListOf(only)
        val result = engine(current).removeDuplicates(setOf(only.uri, "content://ghost"))
        assertTrue(result.deletedUris.isEmpty())
        assertEquals(setOf("content://ghost"), result.skippedUris)
        assertEquals(listOf(only.uri), current.map { it.uri })
    }
}
