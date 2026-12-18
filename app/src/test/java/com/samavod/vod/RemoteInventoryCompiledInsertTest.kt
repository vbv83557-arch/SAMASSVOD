package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement inserts in saveRemoteInventory and
 * replaceRemoteInventory: rows land with the same canonical values
 * (main stores a missing hash as "", never NULL), derived mime, and
 * REPLACE semantics as the ContentValues path, and replace still
 * clears only its own account.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteInventoryCompiledInsertTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun rows(db: ScanDatabase, sql: String): List<List<String>> {
        val out = mutableListOf<List<String>>()
        db.readableDatabase.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                out += (0 until cursor.columnCount).map { cursor.getString(it) ?: "NULL" }
            }
        }
        return out
    }

    @Test
    fun saveKeepsValuesNullHashAndReplace() {
        val db = db()
        db.saveRemoteInventory(
            "https://a",
            listOf(
                FileItem("x.mp4", "/x.mp4", false, 10L, "2026-01-01", hash = "hx"),
                FileItem("dir", "/dir", true, 0L, "2026-01-02"),
                // Duplicate (account,path) replaces, as CONFLICT_REPLACE did.
                FileItem("x2.mp4", "/x.mp4", false, 20L, "2026-01-03"),
            ),
        )
        assertEquals(
            listOf(
                listOf("https://a", "/dir", "dir", "1", "0", "2026-01-02", "application/octet-stream", ""),
                listOf("https://a", "/x.mp4", "x2.mp4", "0", "20", "2026-01-03", "video/*", ""),
            ),
            rows(
                db,
                "SELECT account_url,path,name,is_dir,size,modified,mime,hash " +
                    "FROM remote_inventory ORDER BY path",
            ),
        )
        val scanned = rows(db, "SELECT MIN(scanned) FROM remote_inventory").single().single().toLong()
        assertTrue(scanned > 0L)
    }

    @Test
    fun replaceClearsOnlyItsOwnAccount() {
        val db = db()
        db.saveRemoteInventory("https://a", listOf(FileItem("old.mp4", "/old.mp4", false, 1L, "m")))
        db.saveRemoteInventory("https://b", listOf(FileItem("keep.mp4", "/keep.mp4", false, 2L, "m")))
        db.replaceRemoteInventory(
            "https://a",
            listOf(FileItem("new.srt", "/new.srt", false, 3L, "m2", hash = "hn")),
        )
        assertEquals(
            listOf(
                listOf("https://a", "/new.srt", "new.srt", "0", "3", "m2", "text/*", "hn"),
                listOf("https://b", "/keep.mp4", "keep.mp4", "0", "2", "m", "video/*", ""),
            ),
            rows(
                db,
                "SELECT account_url,path,name,is_dir,size,modified,mime,hash " +
                    "FROM remote_inventory ORDER BY account_url,path",
            ),
        )
    }
}
