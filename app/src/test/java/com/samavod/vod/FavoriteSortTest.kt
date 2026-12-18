package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteSortTest {

    private fun entry(label: String, kind: String = "file", addedAt: Long = 0L, path: String = "/$label") =
        FavoriteEntry("https://a.example", path, label, kind, addedAt)

    @Test
    fun existingNameAndTypeOrdersArePreserved() {
        val entries = listOf(entry("banana", "folder"), entry("Apple", "file"), entry("cherry", "file"))

        assertEquals(
            listOf("Apple", "banana", "cherry"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.NAME_ASC).map { it.label }
        )
        assertEquals(
            listOf("cherry", "banana", "Apple"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.NAME_DESC).map { it.label }
        )
        assertEquals(
            listOf("Apple", "cherry", "banana"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.TYPE).map { it.label }
        )
    }

    @Test
    fun recentlyAddedPutsNewestFirstAndUnknownStampsLast() {
        val entries = listOf(
            entry("legacy-b", addedAt = 0L),
            entry("old", addedAt = 100L),
            entry("newest", addedAt = 300L),
            entry("legacy-a", addedAt = 0L),
            entry("middle", addedAt = 200L)
        )

        assertEquals(
            listOf("newest", "middle", "old", "legacy-a", "legacy-b"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.RECENTLY_ADDED).map { it.label }
        )
    }

    @Test
    fun equalStampsAndEqualLabelsOrderDeterministically() {
        val entries = listOf(
            entry("same", addedAt = 100L, path = "/b"),
            entry("same", addedAt = 100L, path = "/a")
        )

        assertEquals(
            listOf("/a", "/b"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.RECENTLY_ADDED).map { it.path }
        )
        assertEquals(
            listOf("/a", "/b"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.NAME_ASC).map { it.path }
        )
    }

    @Test
    fun cycleVisitsAllFourModesAndLabelsMatchTheScreenWording() {
        var mode = FavoriteSort.Mode.NAME_ASC
        val visited = mutableListOf(mode)
        repeat(3) { mode = FavoriteSort.next(mode); visited += mode }

        assertEquals(FavoriteSort.Mode.values().toList(), visited)
        assertEquals(FavoriteSort.Mode.NAME_ASC, FavoriteSort.next(mode))
        assertEquals("الترتيب: الأحدث إضافة", FavoriteSort.label(FavoriteSort.Mode.RECENTLY_ADDED, true))
        assertEquals("Sort: recently added", FavoriteSort.label(FavoriteSort.Mode.RECENTLY_ADDED, false))
        assertEquals("الترتيب: الاسم أ-ي", FavoriteSort.label(FavoriteSort.Mode.NAME_ASC, true))
    }

    @Test
    fun storedNamesAreStableAndUnknownValuesFallBackToNameAsc() {
        assertEquals("name_asc", FavoriteSort.Mode.NAME_ASC.storedValue)
        assertEquals("name_desc", FavoriteSort.Mode.NAME_DESC.storedValue)
        assertEquals("type", FavoriteSort.Mode.TYPE.storedValue)
        assertEquals("recently_added", FavoriteSort.Mode.RECENTLY_ADDED.storedValue)
        FavoriteSort.Mode.values().forEach {
            assertEquals(it, FavoriteSort.Mode.parse(it.storedValue))
        }
        assertEquals(FavoriteSort.Mode.RECENTLY_ADDED, FavoriteSort.Mode.parse(" Recently_Added "))
        assertEquals(FavoriteSort.Mode.NAME_ASC, FavoriteSort.Mode.parse(null))
        assertEquals(FavoriteSort.Mode.NAME_ASC, FavoriteSort.Mode.parse(""))
        assertEquals(FavoriteSort.Mode.NAME_ASC, FavoriteSort.Mode.parse("newest-first"))
    }

    @Test
    fun futureStampsAreClippedToNowAndUnknownStampsStayLast() {
        val now = 1_000_000L
        val entries = listOf(
            entry("zzz-future", addedAt = now + 999_999L),
            entry("aaa-now", addedAt = now),
            entry("older", addedAt = now - 1L),
            entry("legacy", addedAt = 0L),
            entry("negative", addedAt = -5L)
        )

        // Clipped to now, the future stamp ties with the genuine now stamp
        // and the name order decides; unknowns remain last, name-ordered.
        assertEquals(
            listOf("aaa-now", "zzz-future", "older", "legacy", "negative"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.RECENTLY_ADDED, now).map { it.label }
        )
        // Without a bound the previous behaviour is unchanged.
        assertEquals(
            "zzz-future",
            FavoriteSort.sorted(entries, FavoriteSort.Mode.RECENTLY_ADDED).first().label
        )
    }

    @Test
    fun typeOrderNormalisesKindCaseAndPadding() {
        val entries = listOf(
            entry("folder-entry", kind = "Folder"),
            entry("file-entry", kind = " file ")
        )

        assertEquals(
            listOf("file-entry", "folder-entry"),
            FavoriteSort.sorted(entries, FavoriteSort.Mode.TYPE).map { it.label }
        )
    }
}
