package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountComparisonOperationOwnershipTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun countsMultiAccountOperationsOncePerAccountWithoutCrossContamination() {
        val database = ScanDatabase(context)
        try {
            val shared = database.newTask(
                "Cross-account copy",
                "https://a.example:/source",
                "https://b.example:/target",
                1,
                accountUrls = listOf(
                    "https://a.example",
                    "https://b.example",
                    "https://a.example"
                )
            )
            database.newTask(
                "Account A operation",
                "/a",
                "/a-target",
                1,
                accountUrls = listOf("https://a.example")
            )
            database.newTask(
                "Account B operation",
                "/b",
                "/b-target",
                1,
                accountUrls = listOf("https://b.example")
            )

            assertTrue(database.operationScopeKnown(shared))
            assertEquals(
                listOf("https://a.example", "https://b.example"),
                database.operationAccounts(shared)
            )
            assertEquals(2, database.operationCountForAccount("https://a.example"))
            assertEquals(2, database.operationCountForAccount("https://b.example"))
            assertEquals(0, database.operationCountForAccount("https://c.example"))
        } finally {
            database.close()
        }
    }

    @Test
    fun unknownLegacyOperationKeepsEveryAccountCountUnknown() {
        val database = ScanDatabase(context)
        try {
            database.newTask(
                "Known account A operation",
                "/a",
                "/a-target",
                1,
                accountUrls = listOf("https://a.example")
            )
            database.newTask(
                "Known account B operation",
                "/b",
                "/b-target",
                1,
                accountUrls = listOf("https://b.example")
            )
            val unknown = database.newTask(
                "Legacy operation without account metadata",
                "/legacy",
                "/legacy-target",
                1
            )

            assertTrue(!database.operationScopeKnown(unknown))
            assertTrue(database.operationAccounts(unknown).isEmpty())
            assertNull(database.operationCountForAccount("https://a.example"))
            assertNull(database.operationCountForAccount("https://b.example"))
            assertNull(database.operationCountForAccount("https://unrelated.example"))
        } finally {
            database.close()
        }
    }
}
