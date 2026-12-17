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
 * Guards the compiled-statement inserts for the fixed-column "saved" restore
 * loops in replaceBackupCollections: commands, rule item results, and
 * workflows land with the same values and defaults as the ContentValues path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreSavedCompiledInsertTest {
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
    fun savedRestoreRowsKeepValuesAndDefaults() {
        val db = db()
        val root = JSONObject()
            .put(
                "savedBatchCommands", JSONArray()
                    .put(JSONObject().put("name", "rename").put("mode", 2).put("first", "a").put("second", "b"))
                    .put(JSONObject().put("name", "bare"))
            )
            .put(
                "automationRules", JSONArray()
                    .put(JSONObject().put("id", 7).put("name", "r").put("target", "/dst"))
            )
            .put(
                "automationRuleItemResults", JSONArray()
                    .put(
                        JSONObject().put("ruleId", 7).put("operationId", 9)
                            .put("itemPath", "/x.mp4").put("status", "Done").put("updatedAt", 1234)
                    )
            )
            .put(
                "batchWorkflows", JSONArray()
                    .put(
                        JSONObject().put("name", "flow").put("extension", "mp4")
                            .put("contains", "ep").put("renameMode", 1)
                            .put("first", "f").put("second", "s")
                            .put("action", "MOVE").put("target", "/dst")
                    )
                    .put(JSONObject().put("name", "defaults"))
            )

        db.replaceBackupCollections(root, setOf("saved"))

        assertEquals(
            listOf(listOf("rename", "2", "a", "b"), listOf("bare", "0", "", "")),
            rows(db, "SELECT name,mode,first_arg,second_arg FROM saved_batch_commands ORDER BY id")
        )
        assertEquals(
            listOf(listOf("7", "9", "/x.mp4", "Done", "", "1234")),
            rows(db, "SELECT rule_id,operation_id,item_path,status,error,updated_at FROM automation_rule_item_results")
        )
        assertEquals(
            listOf(
                listOf("flow", "mp4", "ep", "1", "f", "s", "MOVE", "/dst"),
                listOf("defaults", "", "", "-1", "", "", "NONE", "")
            ),
            rows(
                db,
                "SELECT name,extension,contains_text,rename_mode,first_arg,second_arg,action,target_path " +
                    "FROM batch_workflows ORDER BY id"
            )
        )
        assertTrue(
            rows(db, "SELECT created FROM saved_batch_commands").all { it[0].toLong() > 0 }
        )
    }
}
