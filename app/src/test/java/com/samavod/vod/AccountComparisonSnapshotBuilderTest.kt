package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountComparisonSnapshotBuilderTest {
    private fun item(name: String, path: String, directory: Boolean, size: Long) =
        FileItem(name, path, directory, size, "", 0)

    @Test
    fun unknownInventoryRemainsUnknownInsteadOfBecomingZero() {
        val row = AccountComparisonSnapshotBuilder.build(
            listOf(AccountComparisonInput("a", "Account A", "https://a.example"))
        ).single()

        assertNull(row.fileCount)
        assertNull(row.folderCount)
        assertNull(row.totalBytes)
        assertNull(row.lastSyncMillis)
        assertNull(row.operationCount)
    }

    @Test
    fun aggregatesOnlyTheInventoryBelongingToEachAccount() {
        val rows = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput(
                    "a", "Account A", "https://a.example",
                    inventory = listOf(
                        item("one.bin", "/one.bin", false, 100),
                        item("folder", "/folder", true, 900)
                    ),
                    lastSyncMillis = 1000,
                    indexStatus = "completed",
                    operationCount = 2
                ),
                AccountComparisonInput(
                    "b", "Account B", "https://b.example",
                    inventory = listOf(item("two.bin", "/two.bin", false, 40)),
                    lastSyncMillis = 2000,
                    indexStatus = "completed",
                    operationCount = 1
                )
            )
        )

        assertEquals(2, rows.size)
        assertEquals(1, rows[0].fileCount)
        assertEquals(1, rows[0].folderCount)
        assertEquals(100L, rows[0].totalBytes)
        assertEquals(1, rows[1].fileCount)
        assertEquals(0, rows[1].folderCount)
        assertEquals(40L, rows[1].totalBytes)
        assertEquals(2, rows[0].operationCount)
        assertEquals(1, rows[1].operationCount)
    }

    @Test
    fun duplicateAccountInputsDoNotCreateDuplicateRows() {
        val row = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput("a", "A", "https://a.example"),
                AccountComparisonInput("a", "A duplicate", "https://a.example")
            )
        )
        assertEquals(1, row.size)
        assertEquals("A", row.single().accountName)
    }

    @Test
    fun emptyButKnownInventoryIsARealZero() {
        val row = AccountComparisonSnapshotBuilder.build(
            listOf(AccountComparisonInput("a", "A", "https://a.example", inventory = emptyList()))
        ).single()
        assertEquals(0, row.fileCount)
        assertEquals(0, row.folderCount)
        assertEquals(0L, row.totalBytes)
    }
}
