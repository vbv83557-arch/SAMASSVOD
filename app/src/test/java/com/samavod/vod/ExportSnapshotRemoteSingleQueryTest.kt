package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Guards the single ordered scan behind exportSnapshot's remoteInventories:
 * accounts appear in account order, files in path order within each account,
 * and every exported field (including a NULL hash becoming "") matches what
 * the old DISTINCT plus per-account remoteInventory queries produced.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExportSnapshotRemoteSingleQueryTest {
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
    fun remoteInventoriesAreGroupedByAccountAndPathWithSameFields() {
        val db = db()
        // Insert out of order and interleaved across accounts on purpose.
        db.saveRemoteInventory(
            "https://b.example",
            listOf(
                FileItem("z.mp4", "/z.mp4", false, 30L, "2026-01-03", hash = "hz"),
                FileItem("a.mp4", "/a.mp4", false, 10L, "2026-01-01")
            )
        )
        db.saveRemoteInventory(
            "https://a.example",
            listOf(
                FileItem("dir", "/dir", true, 0L, "2026-01-02", hash = "hd"),
                FileItem("m.mp4", "/dir/m.mp4", false, 20L, "2026-01-04", hash = "hm")
            )
        )

        val cloud = db.exportSnapshot().getJSONArray("remoteInventories")
        assertEquals(2, cloud.length())

        val first = cloud.getJSONObject(0)
        assertEquals("https://a.example", first.getString("accountUrl"))
        val firstFiles = first.getJSONArray("files")
        assertEquals(2, firstFiles.length())
        assertEquals("/dir", firstFiles.getJSONObject(0).getString("path"))
        assertTrue(firstFiles.getJSONObject(0).getBoolean("directory"))
        assertEquals("hd", firstFiles.getJSONObject(0).getString("hash"))
        assertEquals("/dir/m.mp4", firstFiles.getJSONObject(1).getString("path"))
        assertFalse(firstFiles.getJSONObject(1).getBoolean("directory"))
        assertEquals(20L, firstFiles.getJSONObject(1).getLong("size"))
        assertEquals("2026-01-04", firstFiles.getJSONObject(1).getString("modified"))

        val second = cloud.getJSONObject(1)
        assertEquals("https://b.example", second.getString("accountUrl"))
        val secondFiles = second.getJSONArray("files")
        assertEquals(2, secondFiles.length())
        assertEquals("/a.mp4", secondFiles.getJSONObject(0).getString("path"))
        // A NULL hash was exported as "" by the old path and still is.
        assertEquals("", secondFiles.getJSONObject(0).getString("hash"))
        assertEquals("/z.mp4", secondFiles.getJSONObject(1).getString("path"))
        assertEquals("hz", secondFiles.getJSONObject(1).getString("hash"))
    }

    @Test
    fun emptyInventoryExportsEmptyRemoteInventories() {
        val db = db()
        assertEquals(0, db.exportSnapshot().getJSONArray("remoteInventories").length())
    }
}
