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
 * Guards the single-statement child enqueue in recordRemoteScanFolder:
 * unvisited children enter pending once, in order; visited, already-pending
 * and repeated children never re-enter.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanChildEnqueueTest {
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
    fun childrenEnqueueOnceInOrderAndVisitedNeverReturn() {
        val db = db()
        val account = "https://scan.example"
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")

        // "/" itself is visited by this record; the repeated "/a" dedupes.
        db.recordRemoteScanFolder(
            runId, "/", emptyList(), listOf("/a", "/b", "/a", "/"), "fp-root", emptyMap()
        )
        assertEquals("/a", db.nextRemoteScanFolder(runId))

        // "/b" is already pending, so only "/c" is appended after it.
        db.recordRemoteScanFolder(
            runId, "/a", emptyList(), listOf("/b", "/c"), "fp-a", emptyMap()
        )
        assertEquals("/b", db.nextRemoteScanFolder(runId))

        // "/a" was visited and must not come back; "/c" stays next.
        db.recordRemoteScanFolder(
            runId, "/b", emptyList(), listOf("/a"), "fp-b", emptyMap()
        )
        assertEquals("/c", db.nextRemoteScanFolder(runId))

        db.recordRemoteScanFolder(
            runId, "/c", emptyList(), emptyList(), "fp-c", emptyMap()
        )
        assertNull(db.nextRemoteScanFolder(runId))
    }
}
