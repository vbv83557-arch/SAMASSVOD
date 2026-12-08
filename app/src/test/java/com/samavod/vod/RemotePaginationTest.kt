package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class RemotePaginationTest {
    @Test
    fun calculatesNextPageForEverySupportedPageSize() {
        listOf(50, 100, 200).forEach { size ->
            assertEquals(2, RemotePagination.nextPage(size, size))
            assertEquals(3, RemotePagination.nextPage(size * 2, size))
        }
    }

    @Test
    fun appendingPagesDoesNotDuplicatePathsAndPreservesOrder() {
        val first = RemoteEntry("one.mp4", "/one.mp4", false, 1, "")
        val second = RemoteEntry("two.mp4", "/two.mp4", false, 2, "")
        val repeated = RemoteEntry("one.mp4", "/one.mp4", false, 1, "")
        assertEquals(
            listOf(first, second),
            RemotePagination.appendDistinct(listOf(first), listOf(repeated, second))
        )
    }

    @Test
    fun startsAtFirstPageForAnEmptyListing() {
        assertEquals(1, RemotePagination.nextPage(0, 100))
    }
}
