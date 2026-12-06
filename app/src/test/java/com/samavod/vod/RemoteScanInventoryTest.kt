package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanInventoryTest {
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
    fun fullReplacementReportsAddedModifiedDeletedAndKeepsOtherAccountsIsolated() {
        val db = db()
        db.saveRemoteInventory(
            "https://account-a.example",
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 100, "2026-12-01"),
                FileItem("remove.mp4", "/remove.mp4", false, 200, "2026-12-01")
            )
        )
        db.saveRemoteInventory(
            "https://account-b.example",
            listOf(FileItem("private.mp4", "/private.mp4", false, 300, "2026-12-01"))
        )

        val diff = db.commitRemoteScan(
            "https://account-a.example",
            listOf(
                FileItem("keep.mp4", "/keep.mp4", false, 150, "2026-12-02"),
                FileItem("new.mp4", "/new.mp4", false, 50, "2026-12-02")
            ),
            replace = true
        )

        assertEquals(1, diff.added)
        assertEquals(1, diff.modified)
        assertEquals(1, diff.deleted)
        assertEquals(setOf("/keep.mp4", "/new.mp4"), db.remoteInventory("https://account-a.example").map { it.path }.toSet())
        assertEquals(listOf("/private.mp4"), db.remoteInventory("https://account-b.example").map { it.path })
    }

    @Test
    fun incrementalCommitAddsRowsWithoutDeletingUnseenInventory() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(FileItem("existing.mp4", "/existing.mp4", false, 100, "2026-12-01"))
        )

        val diff = db.commitRemoteScan(
            "https://account.example",
            listOf(FileItem("new.mp4", "/new.mp4", false, 50, "2026-12-02")),
            replace = false
        )

        assertEquals(1, diff.added)
        assertEquals(0, diff.modified)
        assertEquals(0, diff.deleted)
        assertEquals(setOf("/existing.mp4", "/new.mp4"), db.remoteInventory("https://account.example").map { it.path }.toSet())
    }
}
