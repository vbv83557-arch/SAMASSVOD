package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-119: guard for the second ScanDatabase transaction-KTX slice.
 *
 * The six throwing/checking sites from the HANA-116 audit
 * (completeRetriedTask, saveRemoteInventory, commitRemoteScan,
 * commitRemotePathScan, rollbackRestoredAccounts and clearRemoteIndex)
 * were converted from the manual
 * beginTransaction/try/setTransactionSuccessful/finally/endTransaction form
 * to the core-ktx transaction { } form. That extension defaults to an
 * exclusive transaction, marks it successful only when the body returns
 * normally, and always ends it, so a throw or a failed check() still
 * rolls back exactly as before. No converted body contains a non-local
 * return; the InventoryDiff returns stay after the transaction closes.
 *
 * Rebased over the merged HANA-117 slice (PR #318) in HANA-125, so
 * counts now assert both slices together; markers stay keyed by
 * function name.
 * HANA-129 converted the nested restoreSnapshotReplacing/restoreSnapshot
 * pair together as the final slice (per the HANA-122 design), built over
 * main before PR #322 (HANA-127: newTask and replaceBackupCollections)
 * merges, so those two sites are still manual here; once #322 and this
 * slice are both merged the closure counts are 20 converted and 0 manual.
 */
class ScanDbTransactionKtxSlice2GuardTest {

    private fun source(): String {
        val relative = "app/src/main/java/com/samavod/vod/ScanDatabase.kt"
        val candidates = listOf(File(relative), File(relative.removePrefix("app/")))
        val file = candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relative from ${File(".").absolutePath}")
                .let { candidates.first() }
        return file.readText()
    }

    @Test
    fun sixThrowingSitesUseTransactionKtx() {
        val db = source()
        assertTrue(db.contains("import androidx.core.database.sqlite.transaction"))
        // All slices on this branch: 10 (HANA-117) + 6 here + 2 (HANA-129
        // nested restore pair) = 18 converted, and only newTask and
        // replaceBackupCollections (PR #322) remain manual. Closure after
        // #322 merges: 20 converted, 0 manual.
        assertEquals(18, Regex("""\.transaction\{""").findAll(db).count())
        assertEquals(2, Regex("""beginTransaction""").findAll(db).count())
        assertEquals(2, Regex("""setTransactionSuccessful""").findAll(db).count())
        assertEquals(2, Regex("""endTransaction""").findAll(db).count())
        for (marker in listOf(
            "fun completeRetriedTask(retryId:Long,originId:Long,total:Int){\n        val database=writableDatabase\n        database.transaction{",
            "fun saveRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{",
            "var deleted=0;db.transaction{db.delete(\"scan_stage\"",
            "fun commitRemotePathScan(",
            "val now=System.currentTimeMillis()\n        db.transaction{\n            db.delete(\n                \"remote_inventory\",",
            "fun rollbackRestoredAccounts(snapshot:List<AccountRestoreState>,insertedAccountIds:Set<Long>){\n        val db=writableDatabase\n        db.transaction{",
            "fun clearRemoteIndex(account:String){\n        val db=writableDatabase\n        db.transaction{"
        )) {
            assertTrue("converted site missing: $marker", db.contains(marker))
        }
        // Manual forms of the six converted sites are gone.
        for (marker in listOf(
            "database.beginTransaction()\n        try{\n            val retryUpdated",
            "fun saveRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.beginTransaction()",
            "var deleted=0;db.beginTransaction()",
            "fun rollbackRestoredAccounts(snapshot:List<AccountRestoreState>,insertedAccountIds:Set<Long>){\n        val db=writableDatabase\n        db.beginTransaction()",
            "fun clearRemoteIndex(account:String){\n        val db=writableDatabase\n        db.beginTransaction()"
        )) {
            assertFalse("manual site remains: $marker", db.contains(marker))
        }
    }

    @Test
    fun throwAndCheckBehaviorMarkersStay() {
        val db = source()
        // Rollback triggers inside the converted bodies are unchanged.
        for (marker in listOf(
            "check(retryUpdated==1)",
            "check(originUpdated==1)",
            "throw IllegalStateException(\"Failed to restore remote inventory row:",
            "throw IllegalStateException(\"Failed to publish Path Scan inventory row:",
            "throw IllegalStateException(\"Failed to restore local account state for",
            "throw IllegalStateException(\"Cannot delete an index while a scan is active\")",
            // Returns stay after the transaction closes, never inside it.
            "db.delete(\"scan_stage\",\"account_url=?\",arrayOf(account))};return InventoryDiff(added,changed,deleted)}",
            "        }\n        return InventoryDiff(added,modified,deleted)"
        )) {
            assertTrue("behavior marker missing: $marker", db.contains(marker))
        }
    }

    @Test
    fun nestedPairConvertedAndSensitivePairStaysUntouched() {
        val db = source()
        // HANA-129: both nested sites return the transaction lambda value
        // (restoreSnapshot(...) / insertedAccountIds as the last
        // expression, no return inside either lambda), preserving the
        // begin/end nesting order and rollback semantics.
        for (marker in listOf(
            "fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        return db.transaction{",
            "            restoreSnapshot(root,groups)\n        }\n    }\n    fun restoreSnapshot(",
            "fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf(\"device\",\"accounts\",\"cloud\",\"favorites\",\"paths\",\"saved\",\"scan\")):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        fun included(group:String)=group in groups\n        return db.transaction{",
            "            insertedAccountIds\n        }\n    }"
        )) {
            assertTrue("converted nested site missing: $marker", db.contains(marker))
        }
        // Manual forms of the nested pair are gone.
        for (marker in listOf(
            "fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        db.beginTransaction()",
            "fun included(group:String)=group in groups\n        db.beginTransaction()"
        )) {
            assertFalse("manual nested site remains: $marker", db.contains(marker))
        }
        // newTask and replaceBackupCollections stay manual on this
        // branch's base; PR #322 (HANA-127) converts them.
        for (marker in listOf(
            "fun newTask(type:String",
            "database.beginTransaction();try{val now=System.currentTimeMillis();val id=database.insert(\"operation_queue\"",
            "fun replaceBackupCollections(root:JSONObject,groups:Set<String>):Set<Long>{\n        val db=writableDatabase\n        val insertedAccountIds=linkedSetOf<Long>()\n        db.beginTransaction()"
        )) {
            assertTrue("sensitive site changed: $marker", db.contains(marker))
        }
    }
}
