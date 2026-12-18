package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled INSERT OR IGNORE for operation account scope in
 * newTask: blank and duplicate urls are filtered exactly as before (after
 * current main's OperationTaskPolicy.canonicalAccount; the .example urls
 * below are already in canonical spelling), the
 * stored scope is the distinct url set, and a task without urls stores no
 * scope rows and reports its scope as unknown. The upgrade backfill uses
 * the same compiled statement; it is private to onUpgrade and covered by
 * equivalence simulation rather than a direct test here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OperationAccountsCompiledInsertTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun newTaskStoresDistinctNonBlankAccountScope() {
        val db = db()
        val id = db.newTask(
            "COPY",
            "/a",
            "/b",
            3,
            accountUrls = listOf("https://b.example", "https://a.example", "https://b.example", " ", ""),
        )
        assertTrue(id > 0L)
        assertEquals(listOf("https://a.example", "https://b.example"), db.operationAccounts(id))
        assertTrue(db.operationScopeKnown(id))
    }

    @Test
    fun newTaskWithoutUrlsStoresNoScope() {
        val db = db()
        val id = db.newTask("COPY", "/a", "/b", 1)
        assertTrue(id > 0L)
        assertEquals(emptyList<String>(), db.operationAccounts(id))
        assertFalse(db.operationScopeKnown(id))
    }

    @Test
    fun scopesArePerOperation() {
        val db = db()
        val first = db.newTask("COPY", "/a", "/b", 1, accountUrls = listOf("https://a.example"))
        val second = db.newTask("MOVE", "/c", "/d", 1, accountUrls = listOf("https://a.example", "https://c.example"))
        assertEquals(listOf("https://a.example"), db.operationAccounts(first))
        assertEquals(listOf("https://a.example", "https://c.example"), db.operationAccounts(second))
    }
}
