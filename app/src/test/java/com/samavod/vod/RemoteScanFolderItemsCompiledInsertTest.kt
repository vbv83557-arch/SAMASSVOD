package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement item insert in recordRemoteScanFolder: rows
 * land with the same values, a repeated path replaces, a null hash stays
 * null, and the folder bookkeeping (visited, children, fingerprints) is
 * unchanged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanFolderItemsCompiledInsertTest {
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
    fun folderItemsReplaceOnRepeatAndKeepNullHash() {
        val db = db()
        val account = "https://scan.example"
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")

        db.recordRemoteScanFolder(
            runId, "/",
            listOf(
                FileItem("one.mp4", "/one.mp4", false, 100, "2026-12-01", hash = "abc"),
                FileItem("sub", "/sub", true, 0, "2026-12-02"),
                // Same run + path as the first row: replaces it.
                FileItem("one.mp4", "/one.mp4", false, 250, "2026-12-03")
            ),
            listOf("/sub"),
            "fp-root",
            mapOf("/old" to "fp-old")
        )

        val items = db.remoteScanCheckpointItems(runId)
        assertEquals(2, items.size)
        assertEquals(2, db.remoteScanCheckpointCount(runId))
        val one = items.first { it.path == "/one.mp4" }
        assertEquals(250L, one.size)
        assertEquals("2026-12-03", one.modified)
        assertNull(one.hash)
        val sub = items.first { it.path == "/sub" }
        assertEquals(true, sub.isDirectory)
        assertNull(sub.hash)

        // Unvisited child is queued next; fingerprints are kept as before.
        assertEquals("/sub", db.nextRemoteScanFolder(runId))
        assertEquals(
            mapOf("/" to "fp-root", "/old" to "fp-old"),
            db.remoteScanCheckpointFingerprints(runId)
        )
    }
}
