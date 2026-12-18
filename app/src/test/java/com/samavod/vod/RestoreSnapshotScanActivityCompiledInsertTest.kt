package com.samavod.vod

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement inserts for the "activity" and "scan"
 * restore loops in restoreSnapshot: operations, fingerprints, and scan runs
 * land with the same values, defaults, REPLACE behavior, and blank-run skip
 * as the ContentValues path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreSnapshotScanActivityCompiledInsertTest {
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
    fun activityAndScanSnapshotRowsKeepValuesDefaultsAndSkips() {
        val db = db()
        val root = JSONObject()
            .put(
                "activity", JSONArray()
                    .put(JSONObject().put("action", "copy").put("detail", "/a.mp4").put("time", 555))
                    .put(JSONObject().put("action", "bare").put("time", 556))
            )
            .put(
                "fingerprints", JSONArray()
                    .put(
                        JSONObject().put("account", "http://a").put("path", "/d")
                            .put("fingerprint", "old").put("created", 100)
                    )
                    .put(
                        JSONObject().put("account", "http://a").put("path", "/d")
                            .put("fingerprint", "new").put("created", 200)
                    )
            )
            .put(
                "scanRuns", JSONArray()
                    .put(
                        JSONObject().put("account", "http://a").put("mode", "SMART")
                            .put("started", 10).put("finished", 20).put("items", 3)
                            .put("added", 1).put("modified", 2).put("deleted", 4)
                    )
                    .put(JSONObject().put("account", "").put("mode", "SMART"))
                    .put(JSONObject().put("account", "http://a").put("mode", "FULL"))
            )

        db.restoreSnapshot(root, setOf("activity", "scan"))

        assertEquals(
            listOf(listOf("copy", "/a.mp4", "555"), listOf("bare", "", "556")),
            rows(db, "SELECT action,detail,time FROM operations ORDER BY id")
        )
        assertEquals(
            listOf(listOf("http://a", "/d", "new", "SAMAVOD-META-SHA256-v1", "200")),
            rows(db, "SELECT account_url,path,fingerprint,algorithm,created FROM inventory_fingerprints")
        )
        assertEquals(
            listOf(
                listOf("http://a", "SMART", "10", "20", "3", "Completed", "", "1", "2", "4"),
                listOf("http://a", "FULL", "0", "0", "0", "Completed", "", "0", "0", "0")
            ),
            rows(
                db,
                "SELECT account_url,mode,started,finished,item_count,status,error," +
                    "added_count,modified_count,deleted_count FROM scan_runs ORDER BY id"
            )
        )
    }
}
