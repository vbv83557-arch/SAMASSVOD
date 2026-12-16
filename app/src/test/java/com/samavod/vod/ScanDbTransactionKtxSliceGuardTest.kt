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
 * No converted body contains a non-local return. The remaining ten manual
 * sites (the six throwing sites and the four return-sensitive sites from
 * HANA-116) are deliberately untouched by this slice.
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
        assertEquals(10, Regex("""\.transaction\{""").findAll(db).count())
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
        // 20 manual sites before this slice, 10 converted, 10 remain.
        assertEquals(10, Regex("""beginTransaction""").findAll(db).count())
        assertEquals(10, Regex("""setTransactionSuccessful""").findAll(db).count())
        assertEquals(10, Regex("""endTransaction""").findAll(db).count())
        // The four return-sensitive sites and representative throwing sites
        // from HANA-116 still use the manual form in this slice.
        for (marker in listOf(
            "database.beginTransaction();try{val now=System.currentTimeMillis();val id=database.insert(\"operation_queue\"",
            "db.beginTransaction();try{items.forEach{item->if(db.insertWithOnConflict(\"remote_inventory\"",
            "db.beginTransaction();try{db.delete(\"scan_stage\""
        )) {
            assertTrue("untouched site changed: $marker", db.contains(marker))
        }
    }
}
