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
 * the slices merged on main plus HANA-129 (the nested
 * restoreSnapshotReplacing/restoreSnapshot pair converted together as
 * the final slice, per the HANA-122 design). This branch is built over
 * main before PR #322 (HANA-127: newTask and replaceBackupCollections)
 * merges, so those two sites are still manual here; once #322 and this
 * slice are both merged the closure counts are 20 converted and 0
 * manual, and the guard counts must be updated to that closure.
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
        // + 2 from the HANA-129 nested restore pair. Closure after PR #322
        // (HANA-127) also merges: 20.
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
        // throwing sites in HANA-119 (PR #320), and the nested restore
        // pair in HANA-129, so only newTask and replaceBackupCollections
        // (PR #322, not yet merged into this branch's base) remain manual.
        // Closure after #322 merges: 0 of each.
        assertEquals(2, Regex("""beginTransaction""").findAll(db).count())
        assertEquals(2, Regex("""setTransactionSuccessful""").findAll(db).count())
        assertEquals(2, Regex("""endTransaction""").findAll(db).count())
        for (marker in listOf(
            "database.beginTransaction();try{val now=System.currentTimeMillis();val id=database.insert(\"operation_queue\"",
            "fun replaceBackupCollections(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        db.beginTransaction()",
            // HANA-129: the nested pair returns the transaction lambda
            // value; no return inside either lambda.
            "fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        return db.transaction{",
            "            restoreSnapshot(root,groups)\n        }\n    }\n    fun restoreSnapshot(",
            "fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf(\"device\",\"accounts\",\"cloud\",\"favorites\",\"paths\",\"saved\",\"scan\")):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        fun included(group:String)=group in groups\n        return db.transaction{",
            "            insertedAccountIds\n        }\n    }"
        )) {
            assertTrue("site marker changed: $marker", db.contains(marker))
        }
    }
}
