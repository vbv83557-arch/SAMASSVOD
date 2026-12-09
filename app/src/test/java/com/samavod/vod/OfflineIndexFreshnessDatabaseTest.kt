package com.samavod.vod

import android.content.Context
import org.junit.After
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

            db.clearRemoteIndex(accountA)

            assertTrue(db.remoteInventory(accountA).isEmpty())
            assertTrue(db.remoteInventory(accountB).single().path == "/b.mkv")
            assertTrue(db.lastSuccessfulIndexedScan(accountA) == null)
            assertTrue(db.lastSuccessfulIndexedScan(accountB) != null)
        } finally {
            db.close()
        }
    }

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
