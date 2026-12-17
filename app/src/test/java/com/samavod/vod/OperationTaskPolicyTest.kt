package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OperationTaskPolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun statusSpellingHealsAndUnknownIsNeverActive() {
        assertEquals("Running", OperationTaskPolicy.canonicalStatus(" running "))
        assertEquals("Failed", OperationTaskPolicy.canonicalStatus("FAILED"))
        assertEquals("Unknown", OperationTaskPolicy.canonicalStatus("  "))
        assertEquals("Unknown", OperationTaskPolicy.canonicalStatus("Exploded"))
    }

    @Test
    fun countsAndTimesClampWithoutTouchingIdentity() {
        val task = OperationTaskPolicy.canonical(
            FileOperation(
                1L, " Copy ", "src|a", "dst", -3, 99, " completed ",
                "err|or", 999_999L, 5L, "{\"kind\":\"copy\"}"
            ),
            now = 100L
        )
        assertEquals("Copy", task.type)
        assertEquals(0, task.total)
        assertEquals(99, task.completed)
        assertEquals("Completed", task.status)
        assertEquals(100L, task.created)
        assertEquals(100L, task.updated)
        assertEquals("src|a", task.source)
        assertEquals("err|or", task.error)
        val capped = OperationTaskPolicy.canonical(
            task.copy(total = 4, completed = 99), now = 100L
        )
        assertEquals(4, capped.completed)
    }

    @Test
    fun storedActiveSpellingsAreInterruptedAtStartup() {
        val db = ScanDatabase(context)
        database = db
        fun raw(status: String, total: Int = 2, completed: Int = 5): Long =
            db.writableDatabase.insert(
                "operation_queue", null, ContentValues().apply {
                    put("type", " Copy ")
                    put("source", "a")
                    put("target", "b")
                    put("total", total)
                    put("completed", completed)
                    put("status", status)
                    put("error", "")
                    put("created", System.currentTimeMillis())
                    put("updated", System.currentTimeMillis())
                    put("resume_payload", "")
                }
            )
        raw(" running ")
        raw("PAUSED")
        raw(" completed ")
        raw("Mystery")
        db.markInterruptedTasks()
        val byStatus = db.tasks().groupBy { it.status }
        assertEquals(2, byStatus["Failed"]?.size)
        assertEquals(1, byStatus["Completed"]?.size)
        assertEquals(1, byStatus["Unknown"]?.size)
        // Completed past total reads capped, type trimmed.
        assertEquals(2, byStatus["Completed"]?.first()?.completed)
        assertEquals("Copy", db.tasks().first().type)
    }

    @Test
    fun accountScopeTwinsCollapse() {
        val db = ScanDatabase(context)
        database = db
        val id = db.newTask(
            "Copy", "a", "b", -1, "",
            listOf(" https://example.com/ ", "https://example.com")
        )
        assertEquals(listOf("https://example.com"), db.operationAccounts(id))
        assertEquals(1, db.operationCountForAccount(" https://example.com/ "))
        assertEquals(0, db.tasks().first().total)
        // A padded stored twin is still counted for the account.
        db.writableDatabase.insert(
            "operation_accounts", null, ContentValues().apply {
                put("operation_id", id + 100)
                put("account_url", " https://example.com/ ")
            }
        )
        assertEquals(2, db.operationCountForAccount("https://example.com"))
    }
}
