package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class OpenListDirectorySortKeyOnceTest {
    private fun item(name: String, isDirectory: Boolean = false) =
        FileItem(name, "/$name", isDirectory, 0L, "")

    /** The pre-optimization comparator, recomputing lowercase per comparison. */
    private fun oldSort(items: List<FileItem>): List<FileItem> =
        items.sortedWith(
            compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.lowercase() }
        )

    @Test
    fun foldersFirstThenNameLowercaseWithStableTies() {
        val items = listOf(
            item("banana.txt"),
            item("Zoo", isDirectory = true),
            item("Apple.txt"),
            item("apple.TXT"),
            item("aardvark", isDirectory = true),
            item("Banana.txt")
        )

        assertEquals(
            listOf("aardvark", "Zoo", "Apple.txt", "apple.TXT", "banana.txt", "Banana.txt"),
            sortedDirectoryItems(items).map { it.name }
        )
        assertEquals(oldSort(items), sortedDirectoryItems(items))
    }

    @Test
    fun matchesOldComparatorOnRandomListings() {
        val random = Random(21)
        val names = listOf("a", "A", "b.mkv", "B.MKV", "فيلم.mp4", "Z", "10", "2", "", "a")
        repeat(200) {
            val items = List(random.nextInt(0, 40)) {
                item(names.random(random), isDirectory = random.nextBoolean())
            }
            assertEquals(oldSort(items), sortedDirectoryItems(items))
        }
    }

    @Test
    fun emptyAndSingleItemListingsAreUnchanged() {
        assertEquals(emptyList<FileItem>(), sortedDirectoryItems(emptyList()))
        val single = listOf(item("only", isDirectory = true))
        assertEquals(single, sortedDirectoryItems(single))
    }
}
