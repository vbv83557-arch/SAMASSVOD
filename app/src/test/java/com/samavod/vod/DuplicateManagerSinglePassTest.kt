package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateManagerSinglePassTest {
    private fun account(id: Long) = AccountProfile(
        id = id, name = "Account $id", baseUrl = "https://$id.example",
        tokenKey = "token-$id", tier = "FULL", protected = false, active = false
    )

    private fun entry(name: String, path: String, size: Long = 0, directory: Boolean = false) =
        FileItem(name, path, directory, size, "2026-12-05T10:00:00Z")

    @Test fun folderCopySuffixesGroupAndBlankNamesAreSkipped() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1) to entry("Movies", "/Movies", directory = true),
            account(2) to entry("Movies (1)", "/Movies (1)", directory = true),
            account(1) to entry("Shows copy 2", "/Shows copy 2", directory = true),
            account(2) to entry("Shows", "/Shows", directory = true),
            account(1) to entry("(1)", "/(1)", directory = true),
            account(2) to entry("(2)", "/(2)", directory = true)
        ))
        assertEquals(2, groups.size)
        assertTrue(groups.all { it.folder && it.items.size == 2 })
        // Folder groups sort by their first item's name, case-insensitively.
        assertEquals(listOf("Movies", "Shows copy 2"), groups.map { it.signature })
    }

    @Test fun firstRowWinsForTheSameAccountAndPath() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1) to entry("Movie.mkv", "/Movie.mkv", size = 500),
            account(1) to entry("Other.mkv", "/Movie.mkv", size = 999),
            account(2) to entry("Movie.mkv", "/Movie.mkv", size = 500)
        ))
        assertEquals(1, groups.size)
        assertEquals(listOf("Movie.mkv", "Movie.mkv"), groups.single().items.map { it.file.name })
        assertEquals(listOf(500L, 500L), groups.single().items.map { it.file.size })
    }

    @Test fun folderGroupsSortBeforeFileGroups() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1) to entry("Movie.mkv", "/Movie.mkv", size = 500),
            account(2) to entry("Movie.mkv", "/Movie.mkv", size = 500),
            account(1) to entry("Zulu", "/Zulu", directory = true),
            account(2) to entry("Zulu", "/Zulu", directory = true)
        ))
        assertEquals(2, groups.size)
        assertTrue(groups.first().folder)
        assertEquals("Zulu", groups.first().signature)
    }

    @Test fun largeFolderInventoryGroupsEveryPair() {
        val items = (1..500).flatMap { index ->
            listOf(
                account(1) to entry("Folder$index", "/Folder$index", directory = true),
                account(2) to entry("Folder$index", "/Folder$index", directory = true)
            )
        }
        val groups = DuplicateManager().remoteGroups(items)
        assertEquals(500, groups.size)
        assertTrue(groups.all { it.folder && it.items.size == 2 })
    }
}
