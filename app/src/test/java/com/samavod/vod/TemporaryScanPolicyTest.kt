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
class TemporaryScanPolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun replaceClearsEveryStoredSpellingAndCanonicalisesRows() {
        val db = ScanDatabase(context); database = db
        // Stale rows stored under a padded spelling.
        db.writableDatabase.insert("temporary_scan", null, ContentValues().apply {
            put("account_url", " https://example.com/ "); put("path", "/Old.mkv")
            put("name", "Old.mkv"); put("is_dir", 0); put("size", 5L)
            put("modified", ""); put("root", "/"); put("created", 1L)
        })
        db.replaceTemporaryScan(
            "https://example.com", " //Movies// ",
            listOf(
                FileItem("", "//Movies//a.mkv", false, -9L, " 2026 ", hash = "  "),
                FileItem("a.mkv", "/Movies/a.mkv", false, 10L, "2026", hash = " abc "),
                FileItem("b.mkv", "Movies/b.mkv", false, 3L, "", hash = null)
            )
        )
        val rows = db.temporaryScan(" https://example.com/ ")
        assertEquals(listOf("/Movies/a.mkv", "/Movies/b.mkv"), rows.map { it.path })
        assertEquals(10L, rows[0].size)
        assertEquals("abc", rows[0].hash)
        assertNull(rows[1].hash)
    }

    @Test
    fun storedTwinsCollapseOnRead() {
        val db = ScanDatabase(context); database = db
        fun raw(account: String, path: String, name: String, size: Long) {
            db.writableDatabase.insert("temporary_scan", null, ContentValues().apply {
                put("account_url", account); put("path", path); put("name", name)
                put("is_dir", 0); put("size", size); put("modified", "")
                put("hash", " "); put("root", "/"); put("created", 1L)
            })
        }
        raw("https://example.com", "//Movies//a.mkv", "", -4L)
        raw(" https://example.com/ ", "/Movies/a.mkv", "a.mkv", 7L)
        raw("https://other.example.com", "/Movies/a.mkv", "a.mkv", 1L)
        val rows = db.temporaryScan("https://example.com")
        assertEquals(1, rows.size)
        assertEquals("a.mkv", rows.single().name)
        assertEquals(7L, rows.single().size)
        assertNull(rows.single().hash)
    }

    @Test
    fun blankAccountAndRootDefaults() {
        val db = ScanDatabase(context); database = db
        db.replaceTemporaryScan("  ", "/", listOf(FileItem("a.mkv", "/a.mkv", false, 1L, "")))
        assertEquals(emptyList<FileItem>(), db.temporaryScan("https://example.com"))
        assertEquals("/", TemporaryScanPolicy.canonicalRoot(" "))
        assertEquals("/Movies", TemporaryScanPolicy.canonicalRoot("//Movies//"))
    }
}
