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
 * Guards the compiled-statement insert for the "device" restore loop in
 * restoreSnapshot: local files land with the same values, defaults, skip
 * rules, and REPLACE-on-duplicate-uri semantics as the put() path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreSnapshotDeviceCompiledInsertTest {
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
    fun deviceSnapshotRowsKeepValuesDefaultsAndSkips() {
        val db = db()
        val root = JSONObject().put(
            "localFiles",
            JSONArray()
                .put(
                    JSONObject().put("name", "a.mp4").put("uri", "content://a")
                        .put("size", 10L).put("mime", "video/mp4")
                        .put("modified", 111L).put("hash", "ha"),
                )
                // Duplicate uri replaces the earlier row, as CONFLICT_REPLACE did.
                .put(
                    JSONObject().put("name", "a2.mp4").put("uri", "content://a")
                        .put("size", 20L).put("modified", 222L),
                )
                .put(JSONObject().put("name", "blank").put("uri", "  "))
                .put(JSONObject().put("name", "nulluri").put("uri", "null"))
                .put("not-an-object"),
        )
        db.restoreSnapshot(root, setOf("device"))
        assertEquals(
            listOf(listOf("a2.mp4", "content://a", "20", "application/octet-stream", "222", "")),
            rows(db, "SELECT name,uri,size,mime,modified,hash FROM media ORDER BY uri"),
        )
        val scanned = rows(db, "SELECT scanned FROM media").single().single().toLong()
        assertTrue(scanned > 0L)
    }
}
