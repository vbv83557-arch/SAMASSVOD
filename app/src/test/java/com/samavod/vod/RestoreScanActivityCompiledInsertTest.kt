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
 * Guards the compiled-statement inserts for the "scan" and "activity"
 * restore loops in replaceBackupCollections: fingerprints replace on
 * conflict, and scan runs / activity rows keep values and defaults.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreScanActivityCompiledInsertTest {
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
    fun scanAndActivityRestoreRowsKeepValuesDefaultsAndReplace() {
        val db = db()
        val root = JSONObject()
            .put(
                "fingerprints", JSONArray()
                    .put(
                        JSONObject().put("account", "https://a.example").put("path", "/f.mp4")
                            .put("fingerprint", "old").put("created", 100)
                    )
                    .put(
                        JSONObject().put("account", "https://a.example").put("path", "/f.mp4")
                            .put("fingerprint", "new").put("algorithm", "ALG").put("created", 200)
                    )
            )
            .put(
                "scanRuns", JSONArray()
                    .put(
                        JSONObject().put("account", "https://a.example").put("mode", "Full")
                            .put("started", 10).put("finished", 20).put("items", 3)
                            .put("added", 1).put("modified", 2).put("deleted", 0)
                    )
            )
            .put(
                "activity", JSONArray()
                    .put(JSONObject().put("action", "Copy").put("detail", "/f.mp4").put("time", 42))
                    .put(JSONObject().put("action", "Move"))
            )

        db.replaceBackupCollections(root, setOf("scan", "activity"))

        assertEquals(
            listOf(listOf("https://a.example", "/f.mp4", "new", "ALG", "200")),
            rows(db, "SELECT account_url,path,fingerprint,algorithm,created FROM inventory_fingerprints")
        )
        assertEquals(
            listOf(listOf("https://a.example", "Full", "10", "20", "3", "Completed", "", "1", "2", "0")),
            rows(
                db,
                "SELECT account_url,mode,started,finished,item_count,status,error," +
                    "added_count,modified_count,deleted_count FROM scan_runs"
            )
        )
        val activity = rows(db, "SELECT action,detail,time FROM operations ORDER BY id")
        assertEquals(listOf("Copy", "/f.mp4", "42"), activity[0])
        assertEquals(listOf("Move", ""), activity[1].take(2))
    }
}
