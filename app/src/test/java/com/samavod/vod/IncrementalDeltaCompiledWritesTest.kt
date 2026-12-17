package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the compiled-statement delta writes used by incremental restore:
 * putAll replaces by uri with the same values as put, removeAll deletes only
 * the listed uris (duplicates and missing uris are harmless), and
 * removeRemoteInventoryAll deletes only the listed (account,path) rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IncrementalDeltaCompiledWritesTest {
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
    fun putAllReplacesByUriAndRemoveAllDeletesOnlyListed() {
        val db = db()
        db.put("old.mp4", "content://old", 1L, "video/mp4", 100L, "hold")
        db.putAll(
            listOf(
                MediaItem(0L, "new.mp4", "content://old", 2L, "video/mp4", 200L, "hnew"),
                MediaItem(0L, "keep.mp4", "content://keep", 3L, "video/mp4", 300L, "hkeep"),
                // Duplicate uri in one delta: the later row wins, as with put.
                MediaItem(0L, "keep2.mp4", "content://keep", 4L, "video/mp4", 400L, "hkeep2")
            )
        )
        val items = db.items().associateBy { it.uri }
        assertEquals(2, items.size)
        assertEquals("new.mp4", items.getValue("content://old").name)
        assertEquals(2L, items.getValue("content://old").size)
        assertEquals("hnew", items.getValue("content://old").hash)
        assertEquals("keep2.mp4", items.getValue("content://keep").name)

        db.removeAll(listOf("content://old", "content://old", "content://missing", ""))
        assertEquals(listOf("content://keep"), db.items().map { it.uri })

        // Empty deltas compile nothing and change nothing.
        db.putAll(emptyList())
        db.removeAll(emptyList())
        assertEquals(1, db.items().size)
    }

    @Test
    fun removeRemoteInventoryAllDeletesOnlyListedAccountPaths() {
        val db = db()
        db.saveRemoteInventory(
            "https://a.example",
            listOf(
                FileItem("x.mp4", "/x.mp4", false, 10L, "2026-01-01"),
                FileItem("y.mp4", "/y.mp4", false, 20L, "2026-01-01")
            )
        )
        db.saveRemoteInventory(
            "https://b.example",
            listOf(FileItem("x.mp4", "/x.mp4", false, 30L, "2026-01-01"))
        )

        db.removeRemoteInventoryAll(
            listOf(
                "https://a.example" to "/x.mp4",
                "https://a.example" to "/x.mp4",
                "https://a.example" to "/missing.mp4",
                "" to ""
            )
        )
        assertEquals(listOf("/y.mp4"), db.remoteInventory("https://a.example").map { it.path })
        assertEquals(listOf("/x.mp4"), db.remoteInventory("https://b.example").map { it.path })

        db.removeRemoteInventoryAll(emptyList())
        assertTrue(db.remoteInventory("https://b.example").isNotEmpty())
    }
}
