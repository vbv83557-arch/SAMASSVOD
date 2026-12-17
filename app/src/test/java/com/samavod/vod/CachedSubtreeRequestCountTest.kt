package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/** P0-04: cached-subtree request count, one pass instead of folders x inventory. */
class CachedSubtreeRequestCountTest {
    @Test fun emptyDirsNeedNoRequests() {
        assertEquals(0, cachedSubtreeRequestCountFromPaths(emptyList(), listOf("/a.mkv"), 100))
    }

    @Test fun directChildrenRoundUpPerFolderWithOnePageMinimum() {
        val paths = (1..250).map { "/Movies/m$it.mkv" } + listOf("/Series/s1.mkv", "/top.mkv")
        // 250 direct children = 3 pages, 1 child = 1 page, empty folder = 1 page.
        assertEquals(
            5,
            cachedSubtreeRequestCountFromPaths(listOf("/Movies", "/Series", "/Empty"), paths, 100)
        )
    }

    @Test fun nestedChildrenDoNotCountForAncestorsAndRootParentIsSlash() {
        val paths = listOf("/Movies/2024/a.mkv", "/Movies/b.mkv", "/c.mkv", "bare.mkv", "")
        // /Movies: only b.mkv is direct (1 page). /: only c.mkv (1 page).
        // "bare.mkv" has no slash, so its parent is itself, as before.
        assertEquals(2, cachedSubtreeRequestCountFromPaths(listOf("/Movies", "/"), paths, 100))
        assertEquals(1, cachedSubtreeRequestCountFromPaths(listOf("bare.mkv"), paths, 1))
    }

    @Test fun duplicateFoldersCountTwiceAsBefore() {
        val paths = (1..101).map { "/Movies/m$it.mkv" }
        assertEquals(
            4,
            cachedSubtreeRequestCountFromPaths(listOf("/Movies", "/Movies"), paths, 100)
        )
    }
}
