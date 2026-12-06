package com.samavod.vod

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanDatabaseMigrationTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun upgradesVersion13To18WithoutLosingExistingScanRowsOrCheckpoint() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL(
            """
            CREATE TABLE scan_runs(
                id INTEGER PRIMARY KEY,
                account_url TEXT NOT NULL,
                mode TEXT NOT NULL,
                started INTEGER NOT NULL,
                finished INTEGER NOT NULL DEFAULT 0,
                item_count INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL,
                error TEXT NOT NULL DEFAULT '',
                added_count INTEGER NOT NULL DEFAULT 0,
                modified_count INTEGER NOT NULL DEFAULT 0,
                deleted_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        legacy.execSQL(
            """
            CREATE TABLE remote_scan_checkpoint(
                run_id INTEGER PRIMARY KEY,
                account_url TEXT NOT NULL,
                mode TEXT NOT NULL,
                root TEXT NOT NULL,
                created INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacy.execSQL(
            "INSERT INTO scan_runs(id,account_url,mode,started,item_count,status) VALUES(7,'https://list.example','FULL',1234,42,'Interrupted')"
        )
        legacy.execSQL(
            "INSERT INTO remote_scan_checkpoint(run_id,account_url,mode,root,created) VALUES(7,'https://list.example','FULL','/media',1235)"
        )
        legacy.version = 13
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(18, upgraded.version)

            upgraded.rawQuery(
                "SELECT account_url,mode,root FROM remote_scan_checkpoint WHERE run_id=7",
                null
            ).use { cursor ->
                assertTrue("Legacy checkpoint must survive the migration", cursor.moveToFirst())
                assertEquals("https://list.example", cursor.getString(0))
                assertEquals("FULL", cursor.getString(1))
                assertEquals("/media", cursor.getString(2))
            }

            upgraded.rawQuery(
                "SELECT item_count,status FROM scan_runs WHERE id=7",
                null
            ).use { cursor ->
                assertTrue("Legacy scan history must survive the migration", cursor.moveToFirst())
                assertEquals(42, cursor.getInt(0))
                assertEquals("Interrupted", cursor.getString(1))
            }

            val checkpointColumns = tableColumns(upgraded, "remote_scan_checkpoint")
            assertTrue(checkpointColumns.containsAll(setOf(
                "active_path", "next_page", "page_total", "first_page_fingerprint"
            )))
            val scanColumns = tableColumns(upgraded, "scan_runs")
            assertTrue(scanColumns.containsAll(setOf(
                "requests_made", "folders_skipped", "requests_avoided", "retry_count", "current_path"
            )))
            assertTrue(tableExists(upgraded, "remote_scan_page_items"))
            assertTrue(tableExists(upgraded, "temporary_scan"))
        } finally {
            helper.close()
        }
    }

    @Test
    fun upgradesVersion16ByCreatingTemporaryScanTable() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.version = 16
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(18, upgraded.version)
            assertTrue(tableExists(upgraded, "temporary_scan"))
            val columns = tableColumns(upgraded, "temporary_scan")
            assertTrue(columns.containsAll(setOf(
                "account_url", "path", "name", "is_dir", "size", "modified", "hash", "root", "created"
            )))
            assertTrue(tableColumns(upgraded, "operation_queue").contains("account_scope_known"))
            assertTrue(tableExists(upgraded, "operation_accounts"))
        } finally {
            helper.close()
        }
    }

    @Test
    fun temporaryScanDoesNotReplaceLastIndexedAccountScan() {
        val helper = ScanDatabase(context)
        try {
            val full = helper.beginScan("https://a.example", "FULL")
            helper.finishScan(full, 12, "Completed")
            val temporary = helper.beginScan("https://a.example", "TEMP")
            helper.finishScan(temporary, 99, "Completed")

            val indexed = helper.lastIndexedScan("https://a.example")!!.split("|")
            assertEquals("FULL", indexed[0])
            assertEquals("12", indexed[2])
            assertEquals("Completed", indexed[3])
        } finally {
            helper.close()
        }
    }

    @Test
    fun migrationBackfillsExplicitAccountMetadataAndKeepsUnknownRowsUnknown() {
        val legacy = context.openOrCreateDatabase("samavod.db", Context.MODE_PRIVATE, null)
        legacy.execSQL(
            "CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '')"
        )
        legacy.execSQL(
            """INSERT INTO operation_queue(id,type,resume_payload) VALUES
                (1,'Download','{"kind":"download","account":"https://a.example"}'),
                (2,'Rename','')"""
        )
        legacy.version = 17
        legacy.close()

        val helper = ScanDatabase(context)
        try {
            val upgraded = helper.writableDatabase
            assertEquals(18, upgraded.version)
            assertEquals(listOf("https://a.example"), helper.operationAccounts(1))
            assertEquals("Download", helper.tasks().first { it.id == 1L }.type)
            assertTrue(helper.operationScopeKnown(1))
            assertTrue(!helper.operationScopeKnown(2))
            assertNull(helper.operationCountForAccount("https://a.example"))
        } finally {
            helper.close()
        }
    }

    private fun tableExists(db: SQLiteDatabase, name: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(name)
        ).use { it.moveToFirst() }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val columns = linkedSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(1)
        }
        return columns
    }
}
