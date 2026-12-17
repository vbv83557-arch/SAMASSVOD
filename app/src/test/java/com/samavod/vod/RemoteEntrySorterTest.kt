package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteEntrySorterTest {
    private fun entry(name: String, dir: Boolean = false, size: Long = 0, modified: String = "") =
        RemoteEntry(name, "/$name", dir, size, modified)

    @Test fun sortsNamesInBothDirectionsWhileKeepingFoldersFirst() {
        val input = listOf(entry("z.mp4"), entry("b-folder", true), entry("a-folder", true), entry("a.mp4"))
        assertEquals(listOf("a-folder", "b-folder", "a.mp4", "z.mp4"),
            RemoteEntrySorter.sort(input, "name", false).map { it.name })
        assertEquals(listOf("b-folder", "a-folder", "z.mp4", "a.mp4"),
            RemoteEntrySorter.sort(input, "name", true).map { it.name })
    }

    @Test fun foldersFirstCanBeDisabledWithoutChangingDefault() {
        val input = listOf(entry("z-folder", true), entry("a.mp4"), entry("m-folder", true))
        assertEquals(listOf("m-folder", "z-folder", "a.mp4"),
            RemoteEntrySorter.sort(input, "name", false).map { it.name })
        assertEquals(listOf("a.mp4", "m-folder", "z-folder"),
            RemoteEntrySorter.sort(input, "name", false, foldersFirst = false).map { it.name })
    }

    @Test fun appliesSizeSortToDirectoriesAndFiles() {
        val input = listOf(entry("small", true, 2), entry("large", true, 9),
            entry("file-small", size = 1), entry("file-large", size = 8))
        assertEquals(listOf("small", "large", "file-small", "file-large"),
            RemoteEntrySorter.sort(input, "size", false).map { it.name })
        assertEquals(listOf("large", "small", "file-large", "file-small"),
            RemoteEntrySorter.sort(input, "size", true).map { it.name })
    }

    @Test fun sortsDateUsingParsedTimestamps() {
        val input = listOf(entry("new", modified = "2026-12-05T10:00:00Z"),
            entry("old", modified = "2024-01-01T10:00:00Z"))
        assertEquals(listOf("old", "new"), RemoteEntrySorter.sort(input, "date", false).map { it.name })
    }

    @Test fun sortsByExtensionType() {
        val input = listOf(entry("b.mp4"), entry("a.pdf"), entry("c.mkv"))
        assertEquals(listOf("c.mkv", "b.mp4", "a.pdf"),
            RemoteEntrySorter.sort(input, "type", false).map { it.name })
    }

    @Test fun paddedSpellingsSortByTheirTrimmedKeys() {
        // Name: the padded "z" must not jump ahead of "a" by its space.
        assertEquals(listOf("a.mp4", " z.mp4 "),
            RemoteEntrySorter.sort(listOf(entry(" z.mp4 "), entry("a.mp4")), "name", false)
                .map { it.name })
        // Type: padded "mkv " is the same type as clean "mkv", before "mp4".
        assertEquals(listOf("c.mkv ", "b.mp4"),
            RemoteEntrySorter.sort(listOf(entry("b.mp4"), entry("c.mkv ")), "type", false)
                .map { it.name })
        // Date: padded ISO and padded epoch parse to their real instants
        // instead of sorting as the oldest entry.
        val dated = listOf(
            entry("new", modified = " 2026-12-05T10:00:00Z "),
            entry("old", modified = "2024-01-01T10:00:00Z"),
            entry("epoch", modified = " 1764934800000 ")
        )
        assertEquals(listOf("old", "epoch", "new"),
            RemoteEntrySorter.sort(dated, "date", false).map { it.name })
        assertEquals(
            RemoteEntrySorter.modifiedMillis("2026-12-05T10:00:00Z"),
            RemoteEntrySorter.modifiedMillis(" 2026-12-05T10:00:00Z ")
        )
    }

    @Test fun unknownDatesStayLastInBothDirections() {
        val input = listOf(
            entry("unknown", modified = "not-a-date"),
            entry("new", modified = "2026-12-05T10:00:00Z"),
            entry("old", modified = "2024-01-01T10:00:00Z")
        )
        assertEquals(listOf("old", "new", "unknown"),
            RemoteEntrySorter.sort(input, "date", false).map { it.name })
        assertEquals(listOf("new", "old", "unknown"),
            RemoteEntrySorter.sort(input, "date", true).map { it.name })
    }

    @Test fun equalPrimaryKeysKeepNameOrderInBothDirections() {
        val input = listOf(entry("b.mp4", size = 5), entry("a.mp4", size = 5), entry("c.mkv", size = 5))
        assertEquals(listOf("a.mp4", "b.mp4", "c.mkv"),
            RemoteEntrySorter.sort(input, "size", false).map { it.name })
        assertEquals(listOf("a.mp4", "b.mp4", "c.mkv"),
            RemoteEntrySorter.sort(input, "size", true).map { it.name })
        assertEquals(listOf("c.mkv", "a.mp4", "b.mp4"),
            RemoteEntrySorter.sort(input, "type", false).map { it.name })
    }

    @Test fun storedSortSettingMapsToPresentationSort() {
        assertEquals(FileManagerSort.DATE, FileManagerSort.fromStored("date"))
        assertEquals(FileManagerSort.SIZE, FileManagerSort.fromStored(" SIZE "))
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored("unsupported"))
        assertEquals(FileManagerSort.NAME, FileManagerSort.fromStored(null))
    }
}
