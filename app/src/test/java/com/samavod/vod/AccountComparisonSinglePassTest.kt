package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountComparisonSinglePassTest {
    private fun item(name: String, directory: Boolean, size: Long) =
        FileItem(name, "/$name", directory, size, "", 0)

    @Test
    fun negativeFileSizesAreCoercedAndFolderSizesExcluded() {
        val row = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput(
                    "a", "A", "https://a.example",
                    inventory = listOf(
                        item("neg.bin", false, -50),
                        item("pos.bin", false, 70),
                        item("folder", true, 10_000)
                    )
                )
            )
        ).single()
        assertEquals(2, row.fileCount)
        assertEquals(1, row.folderCount)
        assertEquals(70L, row.totalBytes)
    }

    @Test
    fun largeInventoryAggregatesInOneRowWithoutCrossTalk() {
        val inventory = (0 until 1_000).map { i ->
            item("f$i", directory = i % 4 == 0, size = i.toLong())
        }
        val rows = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput("a", "A", "https://a.example", inventory = inventory),
                AccountComparisonInput("b", "B", "https://b.example")
            )
        )
        assertEquals(750, rows[0].fileCount)
        assertEquals(250, rows[0].folderCount)
        val expectedBytes = (0 until 1_000).filter { it % 4 != 0 }.sumOf { it.toLong() }
        assertEquals(expectedBytes, rows[0].totalBytes)
        // Unknown inventory of the other account is untouched by the first.
        assertNull(rows[1].fileCount)
        assertNull(rows[1].folderCount)
        assertNull(rows[1].totalBytes)
    }
}
