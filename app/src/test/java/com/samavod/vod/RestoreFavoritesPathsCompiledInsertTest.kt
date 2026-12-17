package com.samavod.vod

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement inserts for the "favorites" and "paths"
 * restore loops in replaceBackupCollections: rows land with the same values
 * and defaults as the ContentValues path, and a duplicate (account,path)
 * still replaces instead of failing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreFavoritesPathsCompiledInsertTest {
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
    fun favoritesAndPathsRestoreRowsKeepValuesDefaultsAndReplace() {
        val db = db()
        val root = JSONObject()
            .put(
                "favorites", JSONArray()
                    .put(
                        JSONObject().put("account", "http://a").put("path", "/movies")
                            .put("label", "Movies").put("kind", "folder")
                    )
                    .put(JSONObject().put("account", "http://a").put("path", "/bare"))
                    .put(
                        JSONObject().put("account", "http://a").put("path", "/movies")
                            .put("label", "Renamed").put("kind", "series")
                    )
            )
            .put(
                "recent", JSONArray()
                    .put(JSONObject().put("account", "http://a").put("path", "/x").put("opened", 111))
                    .put(JSONObject().put("account", "http://a").put("path", "/y"))
            )
            .put(
                "recentFiles", JSONArray()
                    .put(
                        JSONObject().put("account", "http://a").put("path", "/d/ep.mp4")
                            .put("opened", 222).put("label", "ep").put("kind", "file")
                    )
                    .put(JSONObject().put("account", "http://a").put("path", "/d/bare.mkv"))
            )

        db.replaceBackupCollections(root, setOf("favorites", "paths"))

        assertEquals(
            listOf(
                listOf("http://a", "/bare", "bare", "folder"),
                listOf("http://a", "/movies", "Renamed", "series")
            ),
            rows(db, "SELECT account_url,path,label,kind FROM favorites ORDER BY path")
        )
        assertEquals(
            listOf(listOf("http://a", "/x", "111")),
            rows(db, "SELECT account_url,path,opened FROM recent_locations WHERE path='/x'")
        )
        assertTrue(
            rows(db, "SELECT opened FROM recent_locations WHERE path='/y'")[0][0].toLong() > 0
        )
        assertEquals(
            listOf(listOf("http://a", "/d/ep.mp4", "222", "ep", "file")),
            rows(
                db,
                "SELECT account_url,path,opened,label,kind FROM recent_files WHERE path='/d/ep.mp4'"
            )
        )
        assertEquals(
            listOf(listOf("bare.mkv", "file")),
            rows(db, "SELECT label,kind FROM recent_files WHERE path='/d/bare.mkv'")
        )
    }
}
