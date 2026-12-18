package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Deep edges of the clipboard canonical form beyond ClipboardPolicyTest:
 * a cut must never silently become a copy (or the reverse) on odd
 * spellings read back after process death, and the signed raw URL must
 * be dropped for every item shape, not only the plain one.
 */
class ClipboardPolicyDeepTest {

    private fun entry(
        name: String = "a.mkv",
        path: String = "/Movies/a.mkv",
        isDir: Boolean = false,
        size: Long = 10L,
        modified: String = "2026-01-01",
        url: String = "https://cdn.example/a.mkv?sign=secret",
        hash: String? = " hash "
    ) = RemoteEntry(name, path, isDir, size, modified, url, 0, hash)

    private fun snapshot(
        account: String = "https://list.example",
        sourcePath: String = "/Movies",
        operation: String = "COPY",
        created: Long = 1_000L,
        items: List<RemoteEntry> = listOf(entry())
    ) = ClipboardSnapshot(account, sourcePath, operation, created, items)

    @Test
    fun operationPaddingAndCaseNeverFlipCutAndCopy() {
        assertEquals(
            "MOVE",
            ClipboardPolicy.canonical(snapshot(operation = "\tMoVe\n"))!!.operation
        )
        assertEquals(
            "COPY",
            ClipboardPolicy.canonical(snapshot(operation = " copy "))!!.operation
        )
        // Anything that is not exactly COPY or MOVE fails inert: a
        // near-miss spelling must not paste as the other operation.
        for (bad in listOf("CO PY", "MOVEE", "CUT", "MOVE/COPY", "copyy")) {
            assertNull(bad, ClipboardPolicy.canonical(snapshot(operation = bad)))
        }
    }

    @Test
    fun createdIsClampedIntoThePastOnly() {
        assertEquals(0L, ClipboardPolicy.canonical(snapshot(created = -5L), now = 4_000L)!!.created)
        assertEquals(4_000L, ClipboardPolicy.canonical(snapshot(created = 4_000L), now = 4_000L)!!.created)
        assertEquals(1_000L, ClipboardPolicy.canonical(snapshot(created = 1_000L), now = 4_000L)!!.created)
    }

    @Test
    fun sourcePathBlankBecomesRootAndRelativeStaysRelative() {
        assertEquals("/", ClipboardPolicy.canonical(snapshot(sourcePath = "  "))!!.sourcePath)
        assertEquals("/", ClipboardPolicy.canonical(snapshot(sourcePath = "/"))!!.sourcePath)
        assertEquals(
            "Movies/Series",
            ClipboardPolicy.canonical(snapshot(sourcePath = "Movies//Series/"))!!.sourcePath
        )
        assertEquals(
            "/Movies/Series",
            ClipboardPolicy.canonical(snapshot(sourcePath = "//Movies/./Series"))!!.sourcePath
        )
    }

    @Test
    fun itemPathsKeepRelativeAndDotDotSpellingsAsWritten() {
        val clip = ClipboardPolicy.canonical(
            snapshot(
                items = listOf(
                    entry(name = "a.mkv", path = "Movies/a.mkv"),
                    entry(name = "b.mkv", path = "./Movies/b.mkv"),
                    entry(name = "c.mkv", path = "/Movies/../c.mkv")
                )
            )
        )!!
        // ".." is kept exactly as written, as in
        // ScanDatabase.normalizedEntryPath; only "." segments and
        // repeated slashes collapse.
        assertEquals(
            listOf("Movies/a.mkv", "Movies/b.mkv", "/Movies/../c.mkv"),
            clip.items.map { it.path }
        )
    }

    @Test
    fun blankishFieldsFallBackWithoutInventingData() {
        val clip = ClipboardPolicy.canonical(
            snapshot(
                items = listOf(
                    entry(name = "   ", modified = " 2026-01-02 ", hash = "  "),
                    entry(name = " padded.mkv ", path = "/Movies/padded.mkv", hash = null)
                )
            )
        )!!
        // Whitespace-only name falls back to the last path segment; a
        // padded real name is kept verbatim.
        assertEquals("a.mkv", clip.items[0].name)
        assertEquals(" padded.mkv ", clip.items[1].name)
        assertEquals("2026-01-02", clip.items[0].modified)
        assertNull(clip.items[0].hash)
        assertNull(clip.items[1].hash)
    }

    @Test
    fun duplicatePathsKeepFirstAndCaseVariantsBothSurvive() {
        val clip = ClipboardPolicy.canonical(
            snapshot(
                items = listOf(
                    entry(name = "first.mkv", path = "/Movies/A.mkv", size = 1L),
                    entry(name = "second.mkv", path = "//Movies//A.mkv", size = 2L),
                    entry(name = "lower.mkv", path = "/Movies/a.mkv", size = 3L)
                )
            )
        )!!
        // Path identity is case-sensitive: A.mkv and a.mkv are two
        // different files and both paste; the respelled duplicate of
        // the first is dropped, keeping the first entry's data.
        assertEquals(listOf("/Movies/A.mkv", "/Movies/a.mkv"), clip.items.map { it.path })
        assertEquals("first.mkv", clip.items[0].name)
        assertEquals(1L, clip.items[0].size)
    }

    @Test
    fun signedUrlIsDroppedForDirectoriesAndAccountIsOnlyTrimmed() {
        val clip = ClipboardPolicy.canonical(
            snapshot(
                account = "  https://list.example/base  ",
                items = listOf(
                    entry(name = "Series", path = "/Movies/Series", isDir = true),
                    entry()
                )
            )
        )!!
        // Inner spelling is untouched: the paste lookup compares the
        // account literally, so only outer padding is removed.
        assertEquals("https://list.example/base", clip.sourceAccount)
        assertEquals(listOf("", ""), clip.items.map { it.url })
    }

    @Test
    fun normalizePathEdges() {
        assertEquals("", ClipboardPolicy.normalizePath(""))
        assertEquals("", ClipboardPolicy.normalizePath("   "))
        assertEquals("/", ClipboardPolicy.normalizePath("//"))
        assertEquals("/", ClipboardPolicy.normalizePath("/./"))
        assertEquals("a/b", ClipboardPolicy.normalizePath("a/./b"))
        assertEquals("a/b", ClipboardPolicy.normalizePath("a//b/"))
        assertEquals("/a", ClipboardPolicy.normalizePath("  /a"))
        // A trailing space can be part of the last segment's real name.
        assertEquals("/a/b ", ClipboardPolicy.normalizePath("/a/b "))
        // Backslash is not a separator in this path identity.
        assertEquals("/a\\b", ClipboardPolicy.normalizePath("/a\\b"))
    }
}
