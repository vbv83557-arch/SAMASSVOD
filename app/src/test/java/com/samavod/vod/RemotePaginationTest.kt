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
    @Test
    fun localStructuredSearchPagesRespectConfiguredSizesWithoutGapsOrDuplicates() {
        val entries = (0 until 500).map { index -> RemoteEntry("file-$index.mp4", "/$index.mp4", false, index.toLong(), "") }
        listOf(50, 100, 200).forEach { pageSize ->
            val first = RemotePagination.page(entries, 0, pageSize)
            val second = RemotePagination.page(entries, first.size, pageSize)
            assertEquals(pageSize, first.size)
            assertEquals(pageSize, second.size)
            assertEquals((0 until pageSize).map { "/$it.mp4" }, first.map { it.path })
            assertEquals((pageSize until pageSize * 2).map { "/$it.mp4" }, second.map { it.path })
            assertEquals(first.size + second.size, (first + second).distinctBy { it.path }.size)
        }
    }

    @Test
    fun repeatedOrEmptyPageHasNoProgressWhileMixedPageAddsOnlyNewPaths() {
        val first = RemoteEntry("one.mp4", "/one.mp4", false, 1, "")
        val second = RemoteEntry("two.mp4", "/two.mp4", false, 2, "")

        assertEquals(0, RemotePagination.appendDistinct(listOf(first), listOf(first)).size - 1)
        assertEquals(0, RemotePagination.appendDistinct(listOf(first), emptyList()).size - 1)
        assertEquals(
            listOf(first, second),
            RemotePagination.appendDistinct(listOf(first), listOf(first, second))
        )
    }
}
