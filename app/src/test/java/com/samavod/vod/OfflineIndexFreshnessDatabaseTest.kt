package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineIndexFreshnessDatabaseTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun completedIndexedScanIsRecognizedPerAccount() {
        val db = ScanDatabase(context)
        try {
            val run = db.beginScan("https://a.example", "FULL")
            db.finishScan(run, 12, "Completed")

            assertTrue(db.hasSuccessfulIndexedScan("https://a.example"))
            assertFalse(db.hasSuccessfulIndexedScan("https://b.example"))
        } finally {
            db.close()
        }
    }

    @Test
    fun temporaryScanDoesNotCountAsSuccessfulOfflineIndexSync() {
        val db = ScanDatabase(context)
        try {
            val run = db.beginScan("https://a.example", "TEMP")
            db.finishScan(run, 12, "Completed")

            assertFalse(db.hasSuccessfulIndexedScan("https://a.example"))
        } finally {
            db.close()
        }
    }

    @Test
    fun failedRefreshDoesNotEraseEvidenceOfPreviousSuccessfulIndex() {
        val db = ScanDatabase(context)
        try {
            val successful = db.beginScan("https://a.example", "FULL")
            db.finishScan(successful, 12, "Completed")
            val failed = db.beginScan("https://a.example", "FULL")
            db.finishScan(failed, 0, "Failed", "network unavailable")

            assertTrue(db.hasSuccessfulIndexedScan("https://a.example"))
            assertTrue(db.lastIndexedScan("https://a.example").orEmpty().contains("|Failed|"))
        } finally {
            db.close()
        }
    }
    @Test
    fun lastSuccessfulIndexedScanIsRetainedAfterLaterFailureAndExcludesTemporaryRuns() {
        val db = ScanDatabase(context)
        try {
            val successful = db.beginScan("https://a.example", "FULL")
            db.finishScan(successful, 12, "Completed")
            val successfulSnapshot = db.lastSuccessfulIndexedScan("https://a.example")
            assertTrue(successfulSnapshot != null)
            assertTrue(successfulSnapshot!!.first > 0L)
            assertTrue(successfulSnapshot.second == 12)

            val temporary = db.beginScan("https://a.example", "TEMP")
            db.finishScan(temporary, 99, "Completed")
            val failed = db.beginScan("https://a.example", "FULL")
            db.finishScan(failed, 0, "Failed", "network unavailable")

            assertTrue(db.lastSuccessfulIndexedScan("https://a.example") == successfulSnapshot)
            assertTrue(db.lastSuccessfulIndexedScan("https://b.example") == null)
        } finally {
            db.close()
        }
    }

    @Test
    fun clearingOneAccountIndexDoesNotDeleteAnotherAccountOrScanHistory() {
        val db = ScanDatabase(context)
        try {
            val accountA = "https://a.example"
            val accountB = "https://b.example"
            val first = db.beginScan(accountA, "FULL")
            db.finishScan(first, 1, "Completed")
            val second = db.beginScan(accountB, "FULL")
            db.finishScan(second, 1, "Completed")
            db.saveRemoteInventory(accountA, listOf(FileItem("a.mkv", "/a.mkv", false, 10, "2026-01-01")))
            db.saveRemoteInventory(accountB, listOf(FileItem("b.mkv", "/b.mkv", false, 20, "2026-01-01")))

            val checkpointA = db.beginScan(accountA, "FULL")
            db.beginRemoteScanCheckpoint(checkpointA, accountA, "FULL", "/a")
            db.recordRemoteScanFolder(checkpointA, "/a", listOf(FileItem("a-part.mkv", "/a/a-part.mkv", false, 1, "2026-01-01")), listOf("/a/child"), "fp-a", emptyMap())
            db.saveRemoteScanPage(checkpointA, "/a", 1, 1, "page-a", listOf(FileItem("a-page.mkv", "/a/a-page.mkv", false, 2, "2026-01-01")))
            val checkpointB = db.beginScan(accountB, "FULL")
            db.beginRemoteScanCheckpoint(checkpointB, accountB, "FULL", "/b")
            db.recordRemoteScanFolder(checkpointB, "/b", listOf(FileItem("b-part.mkv", "/b/b-part.mkv", false, 1, "2026-01-01")), listOf("/b/child"), "fp-b", emptyMap())
            db.saveRemoteScanPage(checkpointB, "/b", 1, 1, "page-b", listOf(FileItem("b-page.mkv", "/b/b-page.mkv", false, 2, "2026-01-01")))
            db.replaceTemporaryScan(accountA, "/a", listOf(FileItem("a-temp.mkv", "/a/a-temp.mkv", false, 3, "2026-01-01")))
            db.replaceTemporaryScan(accountB, "/b", listOf(FileItem("b-temp.mkv", "/b/b-temp.mkv", false, 4, "2026-01-01")))
            db.writableDatabase.execSQL("INSERT INTO scan_stage(account_url,path,name,is_dir,size,modified,mime,hash,scanned) VALUES(?,?,?,?,?,?,?,?,?)", arrayOf(accountA, "/a/stage", "stage", 0, 5, "2026-01-01", "video/mp4", "", 1))
            db.writableDatabase.execSQL("INSERT INTO scan_stage(account_url,path,name,is_dir,size,modified,mime,hash,scanned) VALUES(?,?,?,?,?,?,?,?,?)", arrayOf(accountB, "/b/stage", "stage", 0, 5, "2026-01-01", "video/mp4", "", 1))
            db.writableDatabase.execSQL("INSERT INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)", arrayOf(accountA, "/a/fp", "fp-a", "test", 1))
            db.writableDatabase.execSQL("INSERT INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)", arrayOf(accountB, "/b/fp", "fp-b", "test", 1))
            db.finishScan(checkpointA, 1, "Completed")

            db.clearRemoteIndex(accountA)

            assertTrue(db.remoteInventory(accountA).isEmpty())
            assertTrue(db.remoteInventory(accountB).single().path == "/b.mkv")
            assertTrue(db.lastSuccessfulIndexedScan(accountA) == null)
            assertTrue(db.lastSuccessfulIndexedScan(accountB) != null)
            assertTrue(db.resumableScan()?.account == accountB)
            listOf("scan_stage", "inventory_fingerprints", "temporary_scan").forEach{table->
                assertEquals(0, countRows(db, table, "account_url=?", arrayOf(accountA)))
                assertEquals(1, countRows(db, table, "account_url=?", arrayOf(accountB)))
            }
            listOf("remote_scan_pending", "remote_scan_visited", "remote_scan_page_items", "remote_scan_items", "remote_scan_fingerprints", "remote_scan_checkpoint").forEach{table->
                assertEquals(0, countRows(db, table, "run_id=?", arrayOf(checkpointA.toString())))
                assertTrue(countRows(db, table, "run_id=?", arrayOf(checkpointB.toString())) > 0)
            }
            assertEquals(0, countRows(db, "scan_runs", "account_url=?", arrayOf(accountA)))
        } finally {
            db.close()
        }
    }

    @Test
    fun runningTemporaryScanBlocksClearUntilCancelledAndPreservesAccountIsolation() {
        val db = ScanDatabase(context)
        try {
            val accountA = "https://a.example"
            val accountB = "https://b.example"
            db.saveRemoteInventory(accountA, listOf(FileItem("a.mkv", "/a.mkv", false, 10, "2026-01-01")))
            db.saveRemoteInventory(accountB, listOf(FileItem("b.mkv", "/b.mkv", false, 20, "2026-01-01")))
            val completedB = db.beginScan(accountB, "FULL")
            db.finishScan(completedB, 1, "Completed")

            val temporaryA = db.beginScan(accountA, "TEMP")
            db.beginRemoteScanCheckpoint(temporaryA, accountA, "TEMP", "/a")
            db.recordRemoteScanFolder(temporaryA, "/a", listOf(FileItem("part.mkv", "/a/part.mkv", false, 1, "2026-01-01")), listOf("/a/child"), "fp-a", emptyMap())
            db.saveRemoteScanPage(temporaryA, "/a", 1, 1, "page-a", listOf(FileItem("page.mkv", "/a/page.mkv", false, 2, "2026-01-01")))
            db.replaceTemporaryScan(accountA, "/a", listOf(FileItem("temp.mkv", "/a/temp.mkv", false, 3, "2026-01-01")))

            assertTrue(db.hasActiveScan(accountA))
            var rejected = false
            try {
                db.clearRemoteIndex(accountA)
            } catch (error: IllegalStateException) {
                rejected = true
            }
            assertTrue(rejected)
            assertEquals(1, db.remoteCount(accountA))
            assertEquals(1, countRows(db, "temporary_scan", "account_url=?", arrayOf(accountA)))
            assertTrue(countRows(db, "remote_scan_page_items", "run_id=?", arrayOf(temporaryA.toString())) > 0)
            assertEquals(1, countRows(db, "scan_runs", "account_url=?", arrayOf(accountA)))
            assertEquals(1, db.remoteCount(accountB))

            db.finishScan(temporaryA, 0, "Cancelled")
            assertFalse(db.hasActiveScan(accountA))
            db.clearRemoteIndex(accountA)

            assertEquals(0, db.remoteCount(accountA))
            listOf("temporary_scan", "scan_stage", "inventory_fingerprints").forEach{table->
                assertEquals(0, countRows(db, table, "account_url=?", arrayOf(accountA)))
            }
            assertEquals(0, countRows(db, "remote_scan_page_items", "run_id=?", arrayOf(temporaryA.toString())))
            assertEquals(0, countRows(db, "remote_scan_checkpoint", "run_id=?", arrayOf(temporaryA.toString())))
            assertEquals(0, countRows(db, "scan_runs", "account_url=?", arrayOf(accountA)))
            assertEquals(1, db.remoteCount(accountB))
            assertEquals(1, countRows(db, "scan_runs", "account_url=?", arrayOf(accountB)))
        } finally {
            db.close()
        }
    }

    private fun countRows(db:ScanDatabase, table:String, where:String, args:Array<String>):Int = db.readableDatabase.rawQuery("SELECT COUNT(*) FROM $table WHERE $where", args).use{if(it.moveToFirst())it.getInt(0)else 0}

    @Test
    fun repeatedReindexKeepsLatestSuccessfulSnapshotAndExcludesTemporaryRefresh() {
        val db = ScanDatabase(context)
        try {
            val first = db.beginScan("https://a.example", "FULL")
            db.finishScan(first, 1, "Completed")
            val initial = db.lastSuccessfulIndexedScan("https://a.example")
            val temporary = db.beginScan("https://a.example", "TEMP")
            db.finishScan(temporary, 99, "Completed")
            val second = db.beginScan("https://a.example", "UPDATE")
            db.finishScan(second, 2, "Completed")

            assertTrue(db.lastSuccessfulIndexedScan("https://a.example")!!.first >= initial!!.first)
            assertTrue(db.lastSuccessfulIndexedScan("https://a.example")!!.second == 2)
            assertTrue(db.lastIndexedScan("https://a.example").orEmpty().startsWith("UPDATE|"))
        } finally {
            db.close()
        }
    }
}
