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
 * all slices together at closure: HANA-119/PR #320 converted the six
 * throwing sites, HANA-127/PR #322 converted newTask and
 * replaceBackupCollections, and HANA-129 converted the nested
 * restoreSnapshotReplacing/restoreSnapshot pair together as the final
 * slice (per the HANA-122 design). No manual site remains.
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
        // + 2 from the HANA-127 sensitive slice (PR #322)
        // + 2 from the HANA-129 nested restore pair = 22 at closure (20 + removeOrphanFavoritesAndRecent + removeAutomationRule from Haya batch 2).
        assertEquals(23, Regex("""\.transaction\{""").findAll(db).count())
        for (marker in listOf(
            "fun recoverInterruptedScans(){\n        val db=writableDatabase\n        db.transaction{",
            "@Synchronized fun replaceTemporaryScan(account:String,root:String,items:List<FileItem>){\n        val cleanAccount=TemporaryScanPolicy.canonicalAccount(account);if(cleanAccount.isBlank())return\n        val db=writableDatabase;db.transaction{",
            "@Synchronized fun saveRemoteScanPage(runId:Long,path:String,page:Int,total:Int,firstPageFingerprint:String,items:List<FileItem>){\n        val folder=RemoteScanPagePolicy.canonicalFolder(path);val cleanPage=RemoteScanPagePolicy.canonicalPage(page)\n        val db=writableDatabase;db.transaction{",
            "@Synchronized fun resetRemoteScanPages(runId:Long,path:String){val folder=RemoteScanPagePolicy.canonicalFolder(path);val db=writableDatabase;db.transaction{",
            "db.transaction{db.insert(\"remote_scan_checkpoint\"",
            "@Synchronized fun recordRemoteScanFolder(runId:Long,path:String,items:List<FileItem>,children:List<String>,fingerprint:String,retainedFingerprints:Map<String,String>){\n        val folder=RemoteScanPagePolicy.canonicalFolder(path)\n        val db=writableDatabase;db.transaction{",
            "fun activateAccount(url:String){val clean=SourceAccountPolicy.canonicalUrl(url);val db=writableDatabase;db.transaction{",
            "fun clearRecentHistory(){val db=writableDatabase;db.transaction{",
            "fun saveClipboard(account:String,path:String,operation:String,items:List<RemoteEntry>){val db=writableDatabase;db.transaction{",
            "fun replaceRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{"
        )) {
            assertTrue("converted site missing: $marker", db.contains(marker))
        }
    }

    @Test
    fun noManualSitesRemainAtClosure() {
        val db = source()
        // 20 manual sites originally; all 20 are converted at closure
        // (10 here, 6 in HANA-119/PR #320, newTask and
        // replaceBackupCollections in HANA-127/PR #322, and the nested
        // restore pair in HANA-129), so the manual pattern is absent.
        assertEquals(0, Regex("""beginTransaction""").findAll(db).count())
        assertEquals(0, Regex("""setTransactionSuccessful""").findAll(db).count())
        assertEquals(0, Regex("""endTransaction""").findAll(db).count())
        // HANA-129: both nested sites return the transaction lambda
        // value; no return inside either lambda.
        for (marker in listOf(
            "fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        return db.transaction{",
            "            restoreSnapshot(root,groups,preservedAddedAt)\n        }\n    }\n    fun restoreSnapshot(",
            "fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf(\"device\",\"accounts\",\"cloud\",\"favorites\",\"paths\",\"saved\",\"scan\"),preservedAddedAt:Map<String,Long> = emptyMap()):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        fun included(group:String)=group in groups\n        return db.transaction{",
            "            insertedAccountIds\n        }\n    }"
        )) {
            assertTrue("converted nested site missing: $marker", db.contains(marker))
        }
    }
}
