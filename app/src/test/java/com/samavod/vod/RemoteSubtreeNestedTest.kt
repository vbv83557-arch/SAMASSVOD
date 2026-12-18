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

/** P0-04: remoteSubtree nested check without a remainder string per row. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteSubtreeNestedTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun nestedMeansASlashRemainsAfterThePrefix() {
        assertFalse(remoteSubtreeIsNested("/Movies/a.mkv", "/Movies/"))
        assertFalse(remoteSubtreeIsNested("/Movies/Sub", "/Movies/"))
        assertTrue(remoteSubtreeIsNested("/Movies/Sub/b.mkv", "/Movies/"))
        assertFalse(remoteSubtreeIsNested("/a.mkv", "/"))
        assertTrue(remoteSubtreeIsNested("/Sub/b.mkv", "/"))
        assertFalse(remoteSubtreeIsNested("", "/Movies/"))
        // Outside the prefix the old removePrefix meaning is kept verbatim.
        assertTrue(remoteSubtreeIsNested("/Other/x.mkv", "/Movies/"))
        assertFalse(remoteSubtreeIsNested("plain", "/Movies/"))
    }

    @Test
    fun subtreeReturnsOnlyNestedRowsWithHashIntact() {
        val db = ScanDatabase(context).also { database = it }
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("a.mkv", "/Movies/a.mkv", false, 100, "2026-12-01", hash = "aaa"),
                FileItem("Sub", "/Movies/Sub", true, 0, "2026-12-01"),
                FileItem("b.mkv", "/Movies/Sub/b.mkv", false, 200, "2026-12-01", hash = "bbb"),
                FileItem("c.mkv", "/Other/c.mkv", false, 300, "2026-12-01", hash = "ccc")
            )
        )
        val subtree = db.remoteSubtree("https://account.example", "/Movies")
        assertEquals(listOf("/Movies/Sub/b.mkv"), subtree.map { it.path })
        assertEquals("bbb", subtree.single().hash)
        assertEquals(200L, subtree.single().size)
    }

    @Test
    fun rootSubtreeKeepsTheSameDirectChildExclusion() {
        val db = ScanDatabase(context).also { database = it }
        db.saveRemoteInventory(
            "https://account.example",
            listOf(
                FileItem("a.mkv", "/a.mkv", false, 100, "2026-12-01"),
                FileItem("b.mkv", "/Sub/b.mkv", false, 200, "2026-12-01")
            )
        )
        assertEquals(
            listOf("/Sub/b.mkv"),
            db.remoteSubtree("https://account.example", "/").map { it.path }
        )
    }
}
