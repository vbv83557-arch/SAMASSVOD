package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement inserts in commitRemotePathScan: inventory
 * and fingerprint rows land with the same values (including the empty-string hash canonical main stores),
 * derived mime, algorithms, and REPLACE semantics as the ContentValues
 * path, rows outside the root and the root row itself are preserved, and
 * stale fingerprints under the root are removed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommitRemotePathScanCompiledInsertTest {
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
    fun pathScanPublishesRowsAndFingerprintsPreservingOutsideRoot() {
        val db = db()
        db.saveRemoteInventory(
            "https://a",
            listOf(
                FileItem("root", "/root", true, 0L, "m0"),
                FileItem("old.mp4", "/root/old.mp4", false, 1L, "m1"),
                FileItem("keep.mp4", "/other/keep.mp4", false, 2L, "m2"),
            ),
        )
        db.writableDatabase.execSQL(
            "INSERT INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) " +
                "VALUES('https://a','/root/old.mp4','stale','SAMAVOD-META-SHA256-v1',1)," +
                "('https://a','folder:/root','rootfp','SAMAVOD-FOLDER-META-SHA256-v1',1)," +
                "('https://a','/other/keep.mp4','keepfp','SAMAVOD-META-SHA256-v1',1)",
        )

        val diff = db.commitRemotePathScan(
            "https://a",
            "/root",
            listOf(
                FileItem("new.mp4", "/root/new.mp4", false, 10L, "m3", hash = "hn"),
                FileItem("sub", "/root/sub", true, 0L, "m4"),
            ),
            mapOf("/root" to "fpRoot", "/root/sub" to "fpSub"),
        )

        assertEquals(InventoryDiff(added = 2, modified = 0, deleted = 1), diff)
        assertEquals(
            listOf(
                listOf("/other/keep.mp4", "keep.mp4", "0", "2", "video/*", ""),
                listOf("/root", "root", "1", "0", "application/octet-stream", ""),
                listOf("/root/new.mp4", "new.mp4", "0", "10", "video/*", "hn"),
                listOf("/root/sub", "sub", "1", "0", "application/octet-stream", ""),
            ),
            rows(
                db,
                "SELECT path,name,is_dir,size,mime,hash FROM remote_inventory " +
                    "WHERE account_url='https://a' ORDER BY path",
            ),
        )
        val fingerprints = rows(
            db,
            "SELECT path,algorithm,LENGTH(fingerprint) FROM inventory_fingerprints " +
                "WHERE account_url='https://a' ORDER BY path",
        )
        // Stale /root/old.mp4 fingerprint is gone, /other one is kept, item
        // fingerprints are SHA-256 hex (64 chars), folder ones verbatim.
        assertEquals(
            listOf(
                listOf("/other/keep.mp4", "SAMAVOD-META-SHA256-v1", "6"),
                listOf("/root/new.mp4", "SAMAVOD-META-SHA256-v1", "64"),
                listOf("/root/sub", "SAMAVOD-META-SHA256-v1", "64"),
                listOf("folder:/root", "SAMAVOD-FOLDER-META-SHA256-v1", "6"),
                listOf("folder:/root/sub", "SAMAVOD-FOLDER-META-SHA256-v1", "5"),
            ),
            fingerprints,
        )
        val scanned = rows(db, "SELECT MIN(scanned) FROM remote_inventory WHERE path LIKE '/root/%'")
            .single().single().toLong()
        assertTrue(scanned > 0L)
    }

    @Test
    fun duplicateItemPathReplacesAsBefore() {
        val db = db()
        db.commitRemotePathScan(
            "https://a",
            "/root",
            listOf(
                FileItem("a.mp4", "/root/a.mp4", false, 1L, "m1", hash = "h1"),
                FileItem("a2.mp4", "/root/a.mp4", false, 2L, "m2"),
            ),
            emptyMap(),
        )
        assertEquals(
            listOf(listOf("/root/a.mp4", "a2.mp4", "2", "")),
            rows(db, "SELECT path,name,size,hash FROM remote_inventory ORDER BY path"),
        )
        assertEquals(1, db.fingerprintCount("https://a"))
    }
}
