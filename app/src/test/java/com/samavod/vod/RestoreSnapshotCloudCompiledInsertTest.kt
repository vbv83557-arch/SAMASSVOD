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
 * Guards the compiled-statement inserts for the "cloud", "favorites", and
 * "paths" loops in restoreSnapshot: inventory, favorite, and recent rows
 * land with the same values and defaults as the ContentValues path, blank
 * accounts/paths are still skipped, and duplicates still replace.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreSnapshotCloudCompiledInsertTest {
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
    fun snapshotCloudFavoritesPathsKeepValuesDefaultsAndReplace() {
        val db = db()
        val root = JSONObject()
            .put(
                "remoteInventories", JSONArray()
                    .put(
                        JSONObject().put("accountUrl", "http://a").put(
                            "files", JSONArray()
                                .put(
                                    JSONObject().put("path", "/d").put("name", "d")
                                        .put("directory", true)
                                )
                                .put(
                                    JSONObject().put("path", "/d/ep.mp4").put("name", "ep.mp4")
                                        .put("size", 42).put("modified", "2026-01-01")
                                        .put("hash", "abc")
                                )
                                .put(
                                    JSONObject().put("path", "/d/ep.mp4").put("name", "ep.mp4")
                                        .put("size", 43).put("modified", "2026-01-02")
                                        .put("hash", "def")
                                )
                                .put(JSONObject().put("path", "").put("name", "skip"))
                        )
                    )
                    .put(
                        JSONObject().put("accountUrl", "").put(
                            "files", JSONArray().put(JSONObject().put("path", "/nope"))
                        )
                    )
            )
            .put(
                "favorites", JSONArray()
                    .put(JSONObject().put("account", "http://a").put("path", "/fav"))
            )
            .put(
                "recent", JSONArray()
                    .put(JSONObject().put("account", "http://a").put("path", "/x").put("opened", 111))
            )
            .put(
                "recentFiles", JSONArray()
                    .put(JSONObject().put("account", "http://a").put("path", "/d/bare.mkv"))
            )

        db.restoreSnapshot(root, setOf("cloud", "favorites", "paths"))

        assertEquals(
            listOf(
                listOf("http://a", "/d", "d", "1", "0", "", "application/octet-stream", ""),
                listOf("http://a", "/d/ep.mp4", "ep.mp4", "0", "43", "2026-01-02", "video/*", "def")
            ),
            rows(
                db,
                "SELECT account_url,path,name,is_dir,size,modified,mime,hash " +
                    "FROM remote_inventory ORDER BY path"
            )
        )
        assertTrue(rows(db, "SELECT scanned FROM remote_inventory").all { it[0].toLong() > 0 })
        assertEquals(
            listOf(listOf("http://a", "/fav", "fav", "folder")),
            rows(db, "SELECT account_url,path,label,kind FROM favorites")
        )
        assertEquals(
            listOf(listOf("http://a", "/x", "111")),
            rows(db, "SELECT account_url,path,opened FROM recent_locations")
        )
        assertEquals(
            listOf(listOf("bare.mkv", "file")),
            rows(db, "SELECT label,kind FROM recent_files WHERE path='/d/bare.mkv'")
        )
    }
}
