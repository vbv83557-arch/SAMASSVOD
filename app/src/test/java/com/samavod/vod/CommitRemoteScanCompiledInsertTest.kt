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
 * Guards the compiled-statement inserts in commitRemoteScan: staged rows
 * publish to remote_inventory with the same values (including the
 * empty-string hash canonical main stores), derived mime, single scanned stamp, and REPLACE semantics as
 * the ContentValues path; item and folder fingerprints land with their
 * original algorithms; the diff counts and other accounts are unchanged;
 * and scan_stage is empty afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommitRemoteScanCompiledInsertTest {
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
    fun compiledStageAndFingerprintInsertsPublishSameRows() {
        val db = db()
        val account = "https://account.example"
        db.saveRemoteInventory(
            account,
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 100, "2026-12-01", hash = "old"),
                FileItem("gone.mp4", "/gone.mp4", false, 200, "2026-12-01")
            )
        )
        db.saveRemoteInventory(
            "https://other.example",
            listOf(FileItem("private.mp4", "/private.mp4", false, 300, "2026-12-01"))
        )

        val diff = db.commitRemoteScan(
            account,
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 150, "2026-12-02", hash = null),
                FileItem("new.srt", "/new.srt", false, 50, "2026-12-02", hash = "abc"),
                FileItem("new.srt", "/new.srt", false, 60, "2026-12-03", hash = "def")
            ),
            replace = true,
            folderFingerprints = mapOf("/" to "folder-fp")
        )

        // Canonical main collapses the duplicate path (last wins)
        // before counting, so it counts as added once.
        assertEquals(1, diff.added)
        assertEquals(1, diff.modified)
        assertEquals(1, diff.deleted)
        val inventory = rows(
            db,
            "SELECT path,name,is_dir,size,modified,mime,hash FROM remote_inventory " +
                "WHERE account_url='$account' ORDER BY path"
        )
        assertEquals(
            listOf(
                listOf("/keep.mp4", "keep.mp4", "0", "150", "2026-12-02", "video/*", ""),
                listOf("/new.srt", "new.srt", "0", "60", "2026-12-03", "text/*", "def")
            ),
            inventory
        )
        assertEquals(
            listOf("/private.mp4"),
            db.remoteInventory("https://other.example").map { it.path }
        )
        val fingerprints = rows(
            db,
            "SELECT path,algorithm,LENGTH(fingerprint) FROM inventory_fingerprints " +
                "WHERE account_url='$account' ORDER BY path"
        )
        assertEquals(
            listOf(
                listOf("/keep.mp4", "SAMAVOD-META-SHA256-v1", "64"),
                listOf("/new.srt", "SAMAVOD-META-SHA256-v1", "64"),
                listOf("folder:/", "SAMAVOD-FOLDER-META-SHA256-v1", "9")
            ),
            fingerprints
        )
        assertEquals("folder-fp", db.folderFingerprint(account, "/"))
        assertTrue(
            rows(db, "SELECT COUNT(*) FROM scan_stage").single().single() == "0"
        )
        assertTrue(
            rows(
                db,
                "SELECT COUNT(DISTINCT scanned) FROM remote_inventory WHERE account_url='$account'"
            ).single().single() == "1"
        )
    }

    @Test
    fun emptyCommitKeepsIncrementalInventoryAndClearsFingerprints() {
        val db = db()
        val account = "https://account.example"
        db.commitRemoteScan(
            account,
            listOf(FileItem("a.mp4", "/a.mp4", false, 10, "2026-12-01")),
            replace = false,
            folderFingerprints = mapOf("/" to "fp")
        )
        assertEquals(2, db.fingerprintCount(account))

        val diff = db.commitRemoteScan(account, emptyList(), replace = false)

        assertEquals(0, diff.added)
        assertEquals(0, diff.modified)
        assertEquals(0, diff.deleted)
        assertEquals(listOf("/a.mp4"), db.remoteInventory(account).map { it.path })
        assertEquals(0, db.fingerprintCount(account))
    }
}
