package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanPagePolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun rawPage(
        db: ScanDatabase, runId: Long, folder: String, page: Int,
        name: String?, path: String, size: Long, hash: String?, thumb: String? = null
    ) {
        db.writableDatabase.insert("remote_scan_page_items", null, ContentValues().apply {
            put("run_id", runId); put("folder_path", folder); put("page_num", page)
            put("item_path", path); put("name", name); put("is_dir", 0)
            put("size", size); put("modified", " 2026 "); put("hash", hash)
            put("thumb", thumb)
        })
    }

    @Test
    fun saveCanonicalisesPageAndCursorAndCollapsesTwins() {
        val db = ScanDatabase(context); database = db
        val runId = db.beginScan("https://scan.example", "FULL")
        db.beginRemoteScanCheckpoint(runId, "https://scan.example", "FULL", "/")
        db.saveRemoteScanPage(
            runId, " //Movies// ", 0, -5, " fp-1 ",
            listOf(
                FileItem("", "//Movies//a.mkv", false, -9L, " 2026 ", hash = "  "),
                FileItem("a.mkv", "/Movies/a.mkv", false, 10L, "2026", hash = " abc "),
                FileItem("b.mkv", "Movies/b.mkv", false, 3L, "")
            )
        )
        val cursor = db.remoteScanPageCursor(runId)
        assertEquals("/Movies", cursor.activePath)
        assertEquals(2, cursor.nextPage)
        assertEquals(0, cursor.total)
        assertEquals("fp-1", cursor.firstPageFingerprint)
        val items = db.remoteScanPageItems(runId, "/Movies/")
        assertEquals(listOf("/Movies/a.mkv", "/Movies/b.mkv"), items.map { it.path })
        assertEquals(10L, items[0].size)
        assertEquals("abc", items[0].hash)
        assertEquals("a.mkv", items[0].name)
    }

    @Test
    fun storedTwinsCollapseOnReadAndSignedThumbIsDropped() {
        val db = ScanDatabase(context); database = db
        rawPage(db, 7L, "//Movies//", 1, "", "//Movies//a.mkv", -4L, " ",
            "https://cdn.example/a.jpg?sign=secret")
        rawPage(db, 7L, "/Movies", 2, "a.mkv", "/Movies/a.mkv", 7L, " abc ")
        rawPage(db, 7L, "/Other", 1, "x.mkv", "/Other/x.mkv", 1L, null)
        val items = db.remoteScanPageItems(7L, "Movies")
        assertEquals(1, items.size)
        assertEquals("a.mkv", items.single().name)
        assertEquals(7L, items.single().size)
        assertEquals("abc", items.single().hash)
        assertNull(items.single().thumbnail)
    }

    @Test
    fun resetAndResaveClearEveryFolderSpelling() {
        val db = ScanDatabase(context); database = db
        val runId = db.beginScan("https://scan.example", "FULL")
        db.beginRemoteScanCheckpoint(runId, "https://scan.example", "FULL", "/")
        rawPage(db, runId, "//Movies//", 1, "old.mkv", "/Movies/old.mkv", 1L, null)
        // Re-saving page 1 replaces the stale spelling's rows too.
        db.saveRemoteScanPage(
            runId, "/Movies", 1, 1, "fp",
            listOf(FileItem("new.mkv", "/Movies/new.mkv", false, 2L, ""))
        )
        assertEquals(
            listOf("/Movies/new.mkv"),
            db.remoteScanPageItems(runId, "/Movies").map { it.path }
        )
        rawPage(db, runId, "Movies/", 2, "twin.mkv", "/Movies/twin.mkv", 1L, null)
        db.resetRemoteScanPages(runId, "//Movies")
        assertEquals(emptyList<FileItem>(), db.remoteScanPageItems(runId, "/Movies"))
        assertEquals(1, db.remoteScanPageCursor(runId).nextPage)
    }

    @Test
    fun sameFolderAnotherSpellingKeepsCursorDifferentFolderResets() {
        val db = ScanDatabase(context); database = db
        val runId = db.beginScan("https://scan.example", "FULL")
        db.beginRemoteScanCheckpoint(runId, "https://scan.example", "FULL", "/")
        db.beginRemoteScanFolder(runId, "/Movies")
        db.saveRemoteScanPage(
            runId, "/Movies", 1, 250, "fp",
            listOf(FileItem("a.mkv", "/Movies/a.mkv", false, 1L, ""))
        )
        db.beginRemoteScanFolder(runId, "//Movies//")
        var cursor = db.remoteScanPageCursor(runId)
        assertEquals("/Movies", cursor.activePath)
        assertEquals(2, cursor.nextPage)
        assertEquals(250, cursor.total)
        db.beginRemoteScanFolder(runId, "/Series")
        cursor = db.remoteScanPageCursor(runId)
        assertEquals("/Series", cursor.activePath)
        assertEquals(1, cursor.nextPage)
        assertEquals(0, cursor.total)
        assertEquals("", cursor.firstPageFingerprint)
    }
}
