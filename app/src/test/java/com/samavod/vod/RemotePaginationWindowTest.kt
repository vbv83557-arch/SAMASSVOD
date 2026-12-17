package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RemotePaginationWindowTest {
    private fun entry(path: String) = RemoteEntry(path.substringAfterLast('/'), path, false, 0L, "")

    @Test fun pageMatchesDropTakeOnRandomWindows() {
        val random = Random(29)
        repeat(500) {
            val items = (0 until random.nextInt(0, 80)).map { entry("/f$it") }
            val offset = random.nextInt(0, 100)
            val pageSize = random.nextInt(1, 100)
            assertEquals(items.drop(offset).take(pageSize), RemotePagination.page(items, offset, pageSize))
        }
    }

    @Test fun pageHandlesEndAndHugePageSize() {
        val items = listOf(entry("/a"), entry("/b"))
        assertTrue(RemotePagination.page(items, 2, 10).isEmpty())
        assertTrue(RemotePagination.page(items, 99, 10).isEmpty())
        assertEquals(items, RemotePagination.page(items, 0, Int.MAX_VALUE))
        assertEquals(listOf(entry("/b")), RemotePagination.page(items, 1, Int.MAX_VALUE))
    }

    @Test fun appendDistinctKeepsFirstSeenOrderAndIsIndependent() {
        val existing = listOf(entry("/a"), entry("/b"))
        val incoming = listOf(entry("/b"), entry("/c"), entry("/c"), entry("/d"))
        val result = RemotePagination.appendDistinct(existing, incoming)
        assertEquals(listOf("/a", "/b", "/c", "/d"), result.map { it.path })
        result.clear()
        assertEquals(2, existing.size)
    }
}
