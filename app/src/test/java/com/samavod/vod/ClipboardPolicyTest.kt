package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardPolicyTest {

    private fun entry(
        name: String = "a.mkv",
        path: String = "/Movies/a.mkv",
        isDir: Boolean = false,
        size: Long = 10L,
        url: String = "https://cdn.example/a.mkv?sign=secret"
    ) = RemoteEntry(name, path, isDir, size, "2026-01-01", url, 0, " hash ")

    private fun snapshot(
        account: String = " https://list.example ",
        sourcePath: String = "//Movies/",
        operation: String = " move ",
        created: Long = 5_000L,
        items: List<RemoteEntry> = listOf(entry())
    ) = ClipboardSnapshot(account, sourcePath, operation, created, items)

    @Test
    fun clearMoveSpellingStillCutsAndSignedUrlIsDropped() {
        val clip = ClipboardPolicy.canonical(snapshot(), now = 4_000L)!!
        assertEquals("MOVE", clip.operation)
        // Account is trimmed only, never respelled (paste lookup is literal).
        assertEquals("https://list.example", clip.sourceAccount)
        assertEquals("/Movies", clip.sourcePath)
        // Future created is clamped to now, not a paste from tomorrow.
        assertEquals(4_000L, clip.created)
        assertEquals("", clip.items.single().url)
        assertEquals("hash", clip.items.single().hash)
    }

    @Test
    fun unknownOperationOrBlankAccountFailsInertNotCopy() {
        assertNull(ClipboardPolicy.canonical(snapshot(operation = "DELETE")))
        assertNull(ClipboardPolicy.canonical(snapshot(operation = "")))
        assertNull(ClipboardPolicy.canonical(snapshot(account = "  ")))
        assertEquals(
            "COPY",
            ClipboardPolicy.canonical(snapshot(operation = "copy"))!!.operation
        )
    }

    @Test
    fun blankRootAndDuplicateSpelledItemsPasteOnce() {
        val clip = ClipboardPolicy.canonical(
            snapshot(
                items = listOf(
                    entry(name = "", path = "//Movies//a.mkv", size = -3L),
                    entry(path = "/Movies/./a.mkv"),
                    entry(name = "root", path = "/"),
                    entry(name = "blank", path = "  "),
                    entry(name = "Series ", path = "/Movies/Series ", isDir = true)
                )
            )
        )!!
        assertEquals(listOf("/Movies/a.mkv", "/Movies/Series "), clip.items.map { it.path })
        // Blank name falls back to the last segment; size never negative;
        // a padded segment is a real folder name and is kept.
        assertEquals("a.mkv", clip.items.first().name)
        assertEquals(0L, clip.items.first().size)
        assertNull(
            ClipboardPolicy.canonical(snapshot(items = listOf(entry(path = "/"))))
        )
    }
}
