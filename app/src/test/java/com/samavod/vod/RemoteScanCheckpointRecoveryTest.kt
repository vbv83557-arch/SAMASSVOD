package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanCheckpointRecoveryTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun interruptedScanRetainsItsSavedPageCursorAndCanResume() {
        val db = db()
        val account = "https://scan.example"
        val runId = db.beginScan(account, "FULL")
        val firstPage = listOf(
            FileItem("one.mp4", "/one.mp4", false, 100, "2026-12-01"),
            FileItem("two.mp4", "/two.mp4", false, 200, "2026-12-02")
        )

        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")
        db.beginRemoteScanFolder(runId, "/")
        db.saveRemoteScanPage(runId, "/", 1, 250, "first-page-fingerprint", firstPage)
        db.updateScanProgress(runId, 2, "/")
        db.recoverInterruptedScans()

        val resumable = db.resumableScan()
        assertNotNull("A scan with a durable checkpoint must remain resumable", resumable)
        assertEquals("Interrupted", resumable!!.status)
        assertEquals(runId, resumable.id)
        assertEquals("/", resumable.activePath)
        assertEquals(2, resumable.count)

        val cursor = db.remoteScanPageCursor(runId)
        assertEquals("/", cursor.activePath)
        assertEquals(2, cursor.nextPage)
        assertEquals(250, cursor.total)
        assertEquals("first-page-fingerprint", cursor.firstPageFingerprint)
        assertEquals(firstPage.map { it.path }.toSet(), db.remoteScanPageItems(runId, "/").map { it.path }.toSet())
    }

    @Test
    fun partialInterruptedScanDoesNotReplacePreviouslyCommittedInventory() {
        val db = db()
        val account = "https://scan.example"
        db.saveRemoteInventory(
            account,
            listOf(FileItem("existing.mp4", "/existing.mp4", false, 300, "2026-12-01"))
        )
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")
        db.beginRemoteScanFolder(runId, "/")
        db.saveRemoteScanPage(
            runId,
            "/",
            1,
            500,
            "partial-page",
            listOf(FileItem("partial.mp4", "/partial.mp4", false, 100, "2026-12-02"))
        )
        db.noteScanInterrupted(runId, "Injected partial listing failure")

        assertEquals(listOf("/existing.mp4"), db.remoteInventory(account).map { it.path })
        assertEquals("Interrupted", db.resumableScan()?.status)
        assertEquals(1, db.remoteScanPageItems(runId, "/").size)
    }

    @Test
    fun cancelledScanCanBeClosedWithoutPublishingItsPartialCheckpoint() {
        val db = db()
        val account = "https://scan.example"
        db.saveRemoteInventory(
            account,
            listOf(FileItem("keep.mp4", "/keep.mp4", false, 100, "2026-12-01"))
        )
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")
        db.saveRemoteScanPage(
            runId,
            "/",
            1,
            100,
            "partial",
            listOf(FileItem("not-committed.mp4", "/not-committed.mp4", false, 50, "2026-12-02"))
        )

        db.finishScan(runId, 0, "Cancelled", "Cancelled by user")
        db.clearRemoteScanCheckpoint(runId)

        assertNull(db.resumableScan())
        assertEquals(listOf("/keep.mp4"), db.remoteInventory(account).map { it.path })
        assertTrue(db.remoteScanPageItems(runId, "/").isEmpty())
    }
}
