package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement fingerprint insert in recordRemoteScanFolder:
 * the current folder and every retained fingerprint land with the same
 * values, and a retained entry for the current path still wins, as before.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanFingerprintsCompiledInsertTest {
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
    fun fingerprintsKeepValuesAndRetainedWinsForCurrentPath() {
        val db = db()
        val account = "https://scan.example"
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")

        db.recordRemoteScanFolder(
            runId, "/",
            listOf(FileItem("one.mp4", "/one.mp4", false, 100, "2026-12-01")),
            listOf("/sub"),
            "fp-current",
            mapOf("/old" to "fp-old", "/" to "fp-retained-wins", "/sub" to "fp-sub")
        )

        assertEquals(
            mapOf("/" to "fp-retained-wins", "/old" to "fp-old", "/sub" to "fp-sub"),
            db.remoteScanCheckpointFingerprints(runId)
        )
        assertEquals("/sub", db.nextRemoteScanFolder(runId))
    }
}
