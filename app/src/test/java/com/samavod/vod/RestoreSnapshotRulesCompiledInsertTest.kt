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
 * Guards the compiled-statement insert for restored automation rules in
 * restoreSnapshot: conditional columns absent from the backup (the nullable
 * bounds) land exactly as the ContentValues omission path stored them.
 * Current main additionally allocates fresh ids above every reserved id for
 * missing/null ids (bare 43, nulls 44; reserved max is 42), reassigns
 * priorities size..1 in raw-priority order (full 3, bare 2, nulls 1), and
 * restores a rule enabled only when it passes validation (bare/nulls have
 * no target or condition, so both land disabled).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreSnapshotRulesCompiledInsertTest {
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
    fun restoredRulesKeepValuesDefaultsAndNullBounds() {
        val db = db()
        val root = JSONObject().put(
            "automationRules", JSONArray()
                .put(
                    JSONObject().put("id", 42).put("name", "full").put("extension", "mp4")
                        .put("contains", "ep").put("target", "/dst").put("move", true)
                        .put("enabled", false).put("priority", 3)
                        .put("minSizeBytes", 10).put("maxSizeBytes", 99)
                        .put("modifiedBeforeMillis", 111).put("modifiedAfterMillis", 222)
                        .put("pathPrefix", "/in").put("accountUrl", "https://a")
                        .put("lastRunAtMillis", 333).put("lastResult", "ok")
                )
                .put(JSONObject().put("name", "bare"))
                .put(
                    JSONObject().put("id", JSONObject.NULL).put("name", "nulls")
                        .put("minSizeBytes", JSONObject.NULL)
                        .put("lastRunAtMillis", JSONObject.NULL)
                )
        )

        db.restoreSnapshot(root, setOf("saved"))

        assertEquals(
            listOf(
                listOf(
                    "42", "full", "mp4", "ep", "/dst", "1", "0", "3",
                    "10", "99", "111", "222", "/in", "https://a", "333", "ok"
                ),
                listOf(
                    "44", "nulls", "", "", "", "0", "0", "1",
                    "NULL", "NULL", "NULL", "NULL", "", "", "NULL", ""
                )
            ),
            rows(
                db,
                "SELECT id,name,extension,contains_text,target_path,move,enabled,priority," +
                    "min_size_bytes,max_size_bytes,modified_before,modified_after,path_prefix," +
                    "account_url,last_run_at,last_result FROM automation_rules " +
                    "WHERE name IN ('full','nulls') ORDER BY id"
            )
        )
        val bare = rows(
            db,
            "SELECT id,move,enabled,priority,min_size_bytes,last_run_at " +
                "FROM automation_rules WHERE name='bare'"
        )
        assertEquals(1, bare.size)
        // Allocated above the reserved max (42), before nulls takes 44.
        assertEquals("43", bare[0][0])
        assertEquals(listOf("0", "0", "2", "NULL", "NULL"), bare[0].drop(1))
        assertTrue(rows(db, "SELECT created FROM automation_rules").all { it[0].toLong() > 0 })
    }
}
