package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the batched deletes in clearRemoteIndex: every checkpoint child
 * row for the account's scan runs and for checkpoint-only run ids is
 * removed, the account's inventory/stage/fingerprints/temporary rows and
 * scan runs are removed, other accounts are untouched, and the active
 * scan guard still refuses before deleting anything.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClearRemoteIndexBatchDeleteTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun count(db: ScanDatabase, sql: String): Int =
        db.readableDatabase.rawQuery(sql, null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    private fun seedRun(db: ScanDatabase, runId: Long, account: String, status: String, finished: Long) {
        val w = db.writableDatabase
        w.execSQL(
            "INSERT INTO scan_runs(id,account_url,mode,started,finished,item_count,status,error) " +
                "VALUES($runId,'$account','FULL',1,$finished,0,'$status','')"
        )
        seedCheckpointChildren(db, runId, account)
    }

    private fun seedCheckpointChildren(db: ScanDatabase, runId: Long, account: String) {
        val w = db.writableDatabase
        w.execSQL(
            "INSERT INTO remote_scan_checkpoint(run_id,account_url,mode,root,created) " +
                "VALUES($runId,'$account','FULL','/',1)"
        )
        w.execSQL("INSERT INTO remote_scan_pending(run_id,path) VALUES($runId,'/pending')")
        w.execSQL("INSERT INTO remote_scan_visited(run_id,path) VALUES($runId,'/visited')")
        w.execSQL(
            "INSERT INTO remote_scan_page_items(run_id,folder_path,page_num,item_path,name,is_dir,size,modified,mime,hash) " +
                "VALUES($runId,'/',1,'/page.mp4','page.mp4',0,1,'2026-12-01','video/*',NULL)"
        )
        w.execSQL(
            "INSERT INTO remote_scan_items(run_id,path,name,is_dir,size,modified,mime,hash) " +
                "VALUES($runId,'/item.mp4','item.mp4',0,1,'2026-12-01','video/*',NULL)"
        )
        w.execSQL(
            "INSERT INTO remote_scan_fingerprints(run_id,path,fingerprint) " +
                "VALUES($runId,'folder:/','fp')"
        )
    }

    @Test
    fun batchedDeleteClearsAccountRunsAndCheckpointOnlyRunsOnly() {
        val db = db()
        val account = "https://account.example"
        val other = "https://other.example"
        seedRun(db, 11, account, "Completed", 2)
        seedRun(db, 12, account, "Failed", 2)
        // Checkpoint-only run id: no scan_runs row, recorded for the account.
        seedCheckpointChildren(db, 900, account)
        seedRun(db, 21, other, "Completed", 2)
        db.saveRemoteInventory(account, listOf(FileItem("a.mp4", "/a.mp4", false, 1, "2026-12-01")))
        db.saveRemoteInventory(other, listOf(FileItem("b.mp4", "/b.mp4", false, 1, "2026-12-01")))
        db.replaceTemporaryScan(account, "/", listOf(FileItem("t.mp4", "/t.mp4", false, 1, "2026-12-01")))
        db.commitRemoteScan(account, listOf(FileItem("a.mp4", "/a.mp4", false, 1, "2026-12-01")), replace = false)

        db.clearRemoteIndex(account)

        for (table in listOf(
            "remote_scan_pending", "remote_scan_visited", "remote_scan_page_items",
            "remote_scan_items", "remote_scan_fingerprints", "remote_scan_checkpoint"
        )) {
            assertEquals("$table account rows", 0, count(db, "SELECT COUNT(*) FROM $table WHERE run_id IN (11,12,900)"))
            assertEquals("$table other rows", 1, count(db, "SELECT COUNT(*) FROM $table WHERE run_id=21"))
        }
        assertEquals(0, count(db, "SELECT COUNT(*) FROM scan_runs WHERE account_url='$account'"))
        assertEquals(1, count(db, "SELECT COUNT(*) FROM scan_runs WHERE account_url='$other'"))
        assertEquals(0, db.remoteCount(account))
        assertEquals(1, db.remoteCount(other))
        assertEquals(0, db.fingerprintCount(account))
        assertEquals(emptyList<FileItem>(), db.temporaryScan(account))
    }

    @Test
    fun activeScanGuardRefusesBeforeDeleting() {
        val db = db()
        val account = "https://account.example"
        seedRun(db, 31, account, "Running", 0)
        db.saveRemoteInventory(account, listOf(FileItem("a.mp4", "/a.mp4", false, 1, "2026-12-01")))

        assertThrows(IllegalStateException::class.java) { db.clearRemoteIndex(account) }

        assertEquals(1, db.remoteCount(account))
        assertEquals(1, count(db, "SELECT COUNT(*) FROM remote_scan_checkpoint WHERE run_id=31"))
        assertEquals(1, count(db, "SELECT COUNT(*) FROM scan_runs WHERE id=31"))
    }
}
