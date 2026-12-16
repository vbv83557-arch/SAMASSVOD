package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-117: guard for the first ScanDatabase transaction-KTX slice.
 *
 * The ten small safe sites from the HANA-116 audit (recoverInterruptedScans,
 * replaceTemporaryScan, saveRemoteScanPage, resetRemoteScanPages, the
 * transaction part of beginRemoteScanCheckpoint, recordRemoteScanFolder,
 * activateAccount, clearRecentHistory, saveClipboard and
 * replaceRemoteInventory) were converted from the manual
 * beginTransaction/try/setTransactionSuccessful/finally/endTransaction form
 * to the core-ktx transaction { } form. That extension defaults to an
 * exclusive transaction, marks it successful only when the body returns
 * normally, and always ends it, so rollback on exception is unchanged.
 * No converted body contains a non-local return. Counts below reflect
 * all slices together (HANA-119/PR #320 converted the six throwing
 * sites, and HANA-127 converted newTask and replaceBackupCollections);
 * only the nested restoreSnapshotReplacing/restoreSnapshot pair from
 * HANA-116 remains manual, deliberately untouched until its own slice.
 */
class ScanDbTransactionKtxSliceGuardTest {

    private fun source(): String {
        val relative = "app/src/main/java/com/samavod/vod/ScanDatabase.kt"
        val candidates = listOf(File(relative), File(relative.removePrefix("app/")))
        val file = candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relative from ${File(".").absolutePath}")
                .let { candidates.first() }
        return file.readText()
    }

    @Test
    fun convertedSitesUseTransactionKtx() {
        val db = source()
        assertTrue(db.contains("import androidx.core.database.sqlite.transaction"))
        // 10 from this slice + 6 from the HANA-119 second slice (PR #320)
        // + 2 from the HANA-127 sensitive slice.
        assertEquals(18, Regex("""\.transaction\{""").findAll(db).count())
        for (marker in listOf(
            "fun recoverInterruptedScans(){\n        val db=writableDatabase\n        db.transaction{",
            "fun replaceTemporaryScan(account:String,root:String,items:List<FileItem>){val db=writableDatabase;db.transaction{",
            "fun saveRemoteScanPage(runId:Long,path:String,page:Int,total:Int,firstPageFingerprint:String,items:List<FileItem>){\n        val db=writableDatabase;db.transaction{",
            "fun resetRemoteScanPages(runId:Long,path:String){val db=writableDatabase;db.transaction{",
            "db.transaction{db.insert(\"remote_scan_checkpoint\"",
            "fun recordRemoteScanFolder(runId:Long,path:String,items:List<FileItem>,children:List<String>,fingerprint:String,retainedFingerprints:Map<String,String>){\n        val db=writableDatabase;db.transaction{",
            "fun activateAccount(url:String){writableDatabase.transaction{",
            "fun clearRecentHistory(){val db=writableDatabase;db.transaction{",
            "fun saveClipboard(account:String,path:String,operation:String,items:List<RemoteEntry>){val db=writableDatabase;db.transaction{",
            "fun replaceRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{"
        )) {
            assertTrue("converted site missing: $marker", db.contains(marker))
        }
    }

    @Test
    fun remainingManualSitesStayUntouched() {
        val db = source()
        // 20 manual sites originally; 10 converted here, the six
        // throwing sites in HANA-119 (PR #320), and newTask plus
        // replaceBackupCollections in HANA-127, so only the nested
        // restoreSnapshotReplacing/restoreSnapshot pair remains manual.
        assertEquals(2, Regex("""beginTransaction""").findAll(db).count())
        assertEquals(2, Regex("""setTransactionSuccessful""").findAll(db).count())
        assertEquals(2, Regex("""endTransaction""").findAll(db).count())
        for (marker in listOf(
            "fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        db.beginTransaction()",
            "fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf(\"device\",\"accounts\",\"cloud\",\"favorites\",\"paths\",\"saved\",\"scan\")):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        fun included(group:String)=group in groups\n        db.beginTransaction()"
        )) {
            assertTrue("untouched site changed: $marker", db.contains(marker))
        }
    }
}
