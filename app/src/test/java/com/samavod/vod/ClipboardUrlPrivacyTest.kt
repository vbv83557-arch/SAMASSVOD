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
class ClipboardUrlPrivacyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private var database: ScanDatabase? = null

    private fun database(): ScanDatabase = database ?: ScanDatabase(context).also { database = it }

    @After fun cleanDatabase() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun storedUrls(db: ScanDatabase): List<String> {
        val urls = mutableListOf<String>()
        db.readableDatabase.rawQuery("SELECT url FROM app_clipboard ORDER BY item_order", null).use {
            while (it.moveToNext()) urls += it.getString(0) ?: ""
        }
        return urls
    }

    @Test fun signedRawUrlIsNeverPersistedWithTheClipboard() {
        val db = database()
        db.saveClipboard(
            "https://a.example", "/", "COPY",
            listOf(RemoteEntry("movie.mkv", "/movie.mkv", false, 4, "", "https://cdn.example/movie.mkv?sign=secret"))
        )

        assertEquals(listOf(""), storedUrls(db))
        val snapshot = db.clipboard()
        assertEquals("", snapshot!!.items.single().url)
        assertEquals("/movie.mkv", snapshot.items.single().path)
    }

    @Test fun legacySignedUrlRowIsPurgedOnRead() {
        val db = database()
        db.writableDatabase.insert("app_clipboard", null, ContentValues().apply {
            put("item_order", 0); put("source_account", "https://a.example")
            put("source_path", "/"); put("operation", "MOVE"); put("created", 1L)
            put("name", "movie.mkv"); put("path", "/movie.mkv"); put("is_dir", 0)
            put("size", 4L); put("modified", "")
            put("url", "https://cdn.example/movie.mkv?sign=secret")
            put("type", 0)
        })

        val snapshot = db.clipboard()

        assertEquals("", snapshot!!.items.single().url)
        assertEquals(listOf(""), storedUrls(db))
    }
}
