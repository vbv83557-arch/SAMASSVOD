package com.samavod.vod

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guards the key-once sorter against the previous comparator-per-comparison
 * form, including stable equal-key order under descending.
 */
class RemoteEntrySorterKeyOnceTest {

    private fun entry(
        name: String,
        dir: Boolean = false,
        size: Long = 0,
        modified: String = ""
    ) = RemoteEntry(name, "/$name", dir, size, modified)

    private val input = listOf(
        entry("b.MP4", size = 10, modified = "2026-12-02T00:00:00Z"),
        entry("A-folder", dir = true, size = 10, modified = "bad-date"),
        entry("a.mp4", size = 10, modified = "2026-12-02T00:00:00Z"),
        entry("c-folder", dir = true, size = 5, modified = "2024-01-01T00:00:00Z"),
        entry("noext", size = 1, modified = "1700000000000"),
        entry("B.mp4", size = 10, modified = "2026-12-02T00:00:00Z")
    )

    /** The previous implementation, kept here as the ordering oracle. */
    private fun legacy(
        entries: List<RemoteEntry>,
        sortBy: String,
        descending: Boolean,
        foldersFirst: Boolean
    ): List<RemoteEntry> {
        val direction = if (descending) -1 else 1
        val comparator = Comparator<RemoteEntry> { first, second ->
            val primary = when (sortBy) {
                "date" -> {
                    val a = RemoteEntrySorter.modifiedMillis(first.modified)
                    val b = RemoteEntrySorter.modifiedMillis(second.modified)
                    when {
                        a == null && b == null -> 0
                        a == null -> 1
                        b == null -> -1
                        else -> direction * a.compareTo(b)
                    }
                }
                "size" -> direction * first.size.compareTo(second.size)
                "type" -> direction * first.name.trim().substringAfterLast('.', "").lowercase(Locale.ROOT)
                    .compareTo(second.name.trim().substringAfterLast('.', "").lowercase(Locale.ROOT))
                else -> direction * first.name.trim().lowercase(Locale.ROOT)
                    .compareTo(second.name.trim().lowercase(Locale.ROOT))
            }
            if (primary != 0) primary
            else {
                val byName = first.name.trim().lowercase(Locale.ROOT)
                    .compareTo(second.name.trim().lowercase(Locale.ROOT))
                if (byName != 0) byName
                else first.path.trim().lowercase(Locale.ROOT)
                    .compareTo(second.path.trim().lowercase(Locale.ROOT))
            }
        }
        if (!foldersFirst) return entries.sortedWith(comparator)
        return entries.filter { it.isDir }.sortedWith(comparator) +
            entries.filterNot { it.isDir }.sortedWith(comparator)
    }

    @Test
    fun everySortDirectionAndGroupingMatchesOrderingOracle() {
        for (sortBy in listOf("date", "size", "type", "name", "unknown", "")) {
            for (descending in listOf(false, true)) {
                for (foldersFirst in listOf(true, false)) {
                    assertEquals(
                        "$sortBy/$descending/$foldersFirst",
                        legacy(input, sortBy, descending, foldersFirst).map { it.name },
                        RemoteEntrySorter.sort(input, sortBy, descending, foldersFirst)
                            .map { it.name }
                    )
                }
            }
        }
    }

    @Test
    fun equalKeysKeepNameOrderEvenDescending() {
        val tied = listOf(entry("first.mp4", size = 7), entry("second.mp4", size = 7))
        assertEquals(
            listOf("first.mp4", "second.mp4"),
            RemoteEntrySorter.sort(tied, "size", descending = true).map { it.name }
        )
        assertEquals(
            listOf("first.mp4", "second.mp4"),
            RemoteEntrySorter.sort(tied, "type", descending = true).map { it.name }
        )
    }

    @Test
    fun emptyAndSingleEntryAreUnchanged() {
        assertEquals(emptyList<RemoteEntry>(), RemoteEntrySorter.sort(emptyList(), "date", true))
        val single = listOf(entry("only.mkv"))
        assertEquals(single, RemoteEntrySorter.sort(single, "date", true))
    }
}
