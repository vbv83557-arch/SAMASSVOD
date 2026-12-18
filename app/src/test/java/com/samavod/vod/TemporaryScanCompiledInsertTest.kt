package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement insert in replaceTemporaryScan: rows land
 * with the same values, a repeated path replaces, a null hash stays null,
 * another account's rows are untouched, and a second replace clears the
 * account's previous rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TemporaryScanCompiledInsertTest {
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
    fun rowsReplaceOnRepeatKeepNullHashAndScopeToAccount() {
        val db = db()
        val account = "https://temp.example"
        val other = "https://other.example"
        db.replaceTemporaryScan(
            other, "/b",
            listOf(FileItem("keep.mkv", "/b/keep.mkv", false, 7, "2026-12-01"))
        )

        db.replaceTemporaryScan(
            account, "/a",
            listOf(
                FileItem("one.mp4", "/a/one.mp4", false, 100, "2026-12-01", hash = "abc"),
                FileItem("sub", "/a/sub", true, 0, "2026-12-02"),
                // Same account + path as the first row: replaces it.
                FileItem("one.mp4", "/a/one.mp4", false, 250, "2026-12-03")
            )
        )

        val items = db.temporaryScan(account)
        assertEquals(2, items.size)
        val one = items.first { it.path == "/a/one.mp4" }
        assertEquals(250L, one.size)
        assertEquals("2026-12-03", one.modified)
        assertNull(one.hash)
        val sub = items.first { it.path == "/a/sub" }
        assertEquals(true, sub.isDirectory)
        assertNull(sub.hash)
        assertEquals(1, db.temporaryScan(other).size)

        // A second replace for the account clears its previous rows only.
        db.replaceTemporaryScan(
            account, "/a",
            listOf(FileItem("two.mp4", "/a/two.mp4", false, 5, "2026-12-04", hash = "def"))
        )
        val replaced = db.temporaryScan(account)
        assertEquals(1, replaced.size)
        assertEquals("/a/two.mp4", replaced[0].path)
        assertEquals("def", replaced[0].hash)
        assertEquals(1, db.temporaryScan(other).size)
    }
}
