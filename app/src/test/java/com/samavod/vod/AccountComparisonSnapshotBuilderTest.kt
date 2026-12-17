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
    fun supportsSeveralAccountsWithoutCrossContaminatingTheirInventories() {
        val rows = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput("a", "A", "https://a.example", inventory = listOf(item("a.bin", "/a.bin", false, 10))),
                AccountComparisonInput("b", "B", "https://b.example", inventory = listOf(item("b.bin", "/b.bin", false, 20))),
                AccountComparisonInput("c", "C", "https://c.example", inventory = listOf(item("c.bin", "/c.bin", false, 30)))
            )
        )

        assertEquals(3, rows.size)
        assertEquals(10L, rows[0].totalBytes)
        assertEquals(20L, rows[1].totalBytes)
        assertEquals(30L, rows[2].totalBytes)
    }

    @Test
    fun refreshingOneAccountDoesNotChangeAnotherAccountsSnapshot() {
        val before = listOf(
            AccountComparisonInput("a", "A", "https://a.example", inventory = listOf(item("old.bin", "/old.bin", false, 10))),
            AccountComparisonInput("b", "B", "https://b.example", inventory = listOf(item("stable.bin", "/stable.bin", false, 20)))
        )
        val after = listOf(
            before[0].copy(inventory = listOf(item("new.bin", "/new.bin", false, 99))),
            before[1]
        )

        val beforeRows = AccountComparisonSnapshotBuilder.build(before)
        val afterRows = AccountComparisonSnapshotBuilder.build(after)

        assertEquals(10L, beforeRows[0].totalBytes)
        assertEquals(99L, afterRows[0].totalBytes)
        assertEquals(20L, beforeRows[1].totalBytes)
        assertEquals(20L, afterRows[1].totalBytes)
    }

    @Test
    fun keepsConnectionAndAuthenticationStatesDistinctPerAccount() {
        val rows = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput("a", "A", "https://a.example", connectionStatus = "offline", authenticationStatus = "unknown"),
                AccountComparisonInput("b", "B", "https://b.example", connectionStatus = "connected", authenticationStatus = "expired"),
                AccountComparisonInput("c", "C", "https://c.example", connectionStatus = "connected", authenticationStatus = "permission_denied")
            )
        )

        assertEquals("offline", rows[0].connectionStatus)
        assertEquals("unknown", rows[0].authenticationStatus)
        assertEquals("connected", rows[1].connectionStatus)
        assertEquals("expired", rows[1].authenticationStatus)
        assertEquals("permission_denied", rows[2].authenticationStatus)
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
    fun spellingTwinsOfOneAccountDoNotCreateDuplicateRows() {
        val rows = AccountComparisonSnapshotBuilder.build(
            listOf(
                AccountComparisonInput("https://a.example", "A", "https://a.example"),
                AccountComparisonInput("HTTPS://A.EXAMPLE:443/", "A twin", "HTTPS://A.EXAMPLE:443/"),
                AccountComparisonInput("https://a.example:8443", "A other port", "https://a.example:8443")
            )
        )
        assertEquals(2, rows.size)
        assertEquals("A", rows[0].accountName)
        assertEquals("A other port", rows[1].accountName)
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
