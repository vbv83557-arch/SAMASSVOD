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
    fun startsAtFirstPageForAnEmptyListing() {
        assertEquals(1, RemotePagination.nextPage(0, 100))
    }
}
