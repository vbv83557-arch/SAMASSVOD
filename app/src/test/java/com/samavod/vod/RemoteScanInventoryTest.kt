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

    @Test
    fun remoteInventoryKeepsHashAndAllFieldsWithoutMimeColumn() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("movie.mp4", "/movie.mp4", false, 123L, "2026-12-02", hash = "abc123"),
                FileItem("folder", "/folder", true, 0L, "", hash = null)
            )
        )
        val rows = db.remoteInventory("https://account.example").associateBy { it.path }
        assertEquals("movie.mp4", rows["/movie.mp4"]?.name)
        assertEquals(123L, rows["/movie.mp4"]?.size)
        assertEquals("2026-12-02", rows["/movie.mp4"]?.modified)
        assertEquals("abc123", rows["/movie.mp4"]?.hash)
        assertEquals(true, rows["/folder"]?.isDirectory)
        assertEquals(null, rows["/folder"]?.hash)
    }

    @Test
    fun recentRemoteVideosKeepsHashAndExcludesNonVideo() {
        val db = db()
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("clip.mkv", "/clip.mkv", false, 10L, "2026-12-02", hash = "h1"),
                FileItem("notes.txt", "/notes.txt", false, 5L, "2026-12-02", hash = "h2")
            )
        )
        val rows = db.recentRemoteVideos("https://account.example")
        assertEquals(listOf("/clip.mkv"), rows.map { it.path })
        assertEquals("h1", rows.single().hash)
    }

    @Test
    fun unsignedThumbnailSurvivesIndexRoundTripButSignedOneIsDropped() {
        val db = db()
        db.commitRemoteScan(
            "https://account.example",
            listOf(
                FileItem("poster.mp4", "/poster.mp4", false, 100, "2026-12-01",
                    thumbnail = "https://image.example/poster.jpg"),
                FileItem("signed.mp4", "/signed.mp4", false, 100, "2026-12-01",
                    thumbnail = "https://account.example/d/signed.mp4?sign=secret"),
                FileItem("relative.mp4", "/relative.mp4", false, 100, "2026-12-01",
                    thumbnail = "/thumbs/relative.jpg")
            ),
            replace = true
        )
        val byPath = db.remoteInventory("https://account.example").associateBy { it.path }
        assertEquals("https://image.example/poster.jpg", byPath["/poster.mp4"]?.thumbnail)
        assertNull(byPath["/signed.mp4"]?.thumbnail)
        assertEquals("/thumbs/relative.jpg", byPath["/relative.mp4"]?.thumbnail)
        assertEquals(
            "https://image.example/poster.jpg",
            db.recentRemoteVideos("https://account.example")
                .first { it.path == "/poster.mp4" }.thumbnail
        )
    }
}
