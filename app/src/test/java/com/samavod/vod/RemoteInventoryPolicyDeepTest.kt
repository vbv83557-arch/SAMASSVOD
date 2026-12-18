package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Item 15 gap 34: deep edges of [RemoteInventoryPolicy] beyond the
 * identity collapse in RemoteInventoryPolicyTest — dot-segment and
 * root paths, name fallback corners, field sanitisation extremes and
 * the FileItem projection. Current behaviour is pinned as-is.
 */
class RemoteInventoryPolicyDeepTest {

    @Test
    fun canonicalPathDotSegmentsAndRoot() {
        assertEquals("/", RemoteInventoryPolicy.canonicalPath("."))
        assertEquals("/", RemoteInventoryPolicy.canonicalPath("./."))
        assertEquals("/", RemoteInventoryPolicy.canonicalPath("/./"))
        assertEquals("/a", RemoteInventoryPolicy.canonicalPath("a/."))
        assertEquals("/a/b/../c", RemoteInventoryPolicy.canonicalPath("a/./b/../c"))
        assertEquals("/..", RemoteInventoryPolicy.canonicalPath(" .. "))
        assertEquals("/.../x", RemoteInventoryPolicy.canonicalPath(".../x"))
        assertEquals("/.hidden/file", RemoteInventoryPolicy.canonicalPath(".hidden/file"))
        // Interior spaces and backslashes are part of the segment as written.
        assertEquals("/My Movies/a b.mkv", RemoteInventoryPolicy.canonicalPath("My Movies/a b.mkv"))
        assertEquals("/a\\b", RemoteInventoryPolicy.canonicalPath("a\\b"))
        assertEquals("/a/ .. /b", RemoteInventoryPolicy.canonicalPath("a/ .. /b"))
        assertEquals("", RemoteInventoryPolicy.canonicalPath(""))
        assertEquals("", RemoteInventoryPolicy.canonicalPath("   "))
    }

    @Test
    fun canonicalNameFallbackCorners() {
        assertEquals("c.mkv", RemoteInventoryPolicy.canonicalName("a/b/ c.mkv ", "/x/c.mkv"))
        assertEquals("spaced.mkv", RemoteInventoryPolicy.canonicalName("  spaced.mkv  ", "/spaced.mkv"))
        assertEquals(".hidden", RemoteInventoryPolicy.canonicalName(".hidden", "/.hidden"))
        assertEquals("..", RemoteInventoryPolicy.canonicalName("..", "/.."))
        // A name that is only separators falls back to the path segment.
        assertEquals("a.mkv", RemoteInventoryPolicy.canonicalName("/", "/Movies/a.mkv"))
        assertEquals("a.mkv", RemoteInventoryPolicy.canonicalName("Movies/ ", "/Movies/a.mkv"))
        assertEquals("a.mkv", RemoteInventoryPolicy.canonicalName("   ", "/Movies/a.mkv"))
        // Root path has no last segment to fall back to.
        assertEquals("", RemoteInventoryPolicy.canonicalName("", "/"))
        // Direct callers passing a trailing slash get no fallback segment;
        // canonical() passes the cleaned path, so stored rows are healed.
        assertEquals("", RemoteInventoryPolicy.canonicalName("", "/Movies/"))
    }

    @Test
    fun canonicalRootEntryAndFieldExtremes() {
        val root = RemoteInventoryPolicy.canonical(
            "https://list.example", "", "/", true, -1L, "  ", "  "
        )!!
        assertEquals("/", root.path)
        assertEquals("", root.name)
        assertEquals(0L, root.size)
        assertEquals("", root.modified)
        assertNull(root.hash)
        assertNull(root.thumbnail)

        val huge = RemoteInventoryPolicy.canonical(
            "https://list.example", "a.mkv", "/a.mkv", false,
            Long.MAX_VALUE, "2026", "  abc  ",
            thumbnail = "  https://cdn.example/a.jpg  "
        )!!
        assertEquals(Long.MAX_VALUE, huge.size)
        assertEquals("abc", huge.hash)
        // Unsigned absolute thumbnail survives, trimmed.
        assertEquals("https://cdn.example/a.jpg", huge.thumbnail)

        val droppedThumb = RemoteInventoryPolicy.canonical(
            "https://list.example", "a.mkv", "/a.mkv", false, 1L, "", null,
            thumbnail = "file:///etc/passwd"
        )!!
        assertNull(droppedThumb.thumbnail)
    }

    @Test
    fun canonicalFromFileItemAndProjection() {
        val item = FileItem(
            name = "", path = "//Movies//a.mkv", isDirectory = false,
            size = -9L, modified = " 2026 ", type = 2,
            hash = " h ", rawUrl = "https://cdn.example/a.mkv?sign=x",
            thumbnail = "https://cdn.example/a.jpg"
        )
        val entry = RemoteInventoryPolicy.canonical("https://list.example/", item)!!
        assertEquals("https://list.example", entry.account)
        assertEquals("/Movies/a.mkv", entry.path)
        assertEquals("a.mkv", entry.name)
        assertEquals(0L, entry.size)
        assertEquals("2026", entry.modified)
        assertEquals("h", entry.hash)

        // Projection back to FileItem keeps identity fields and drops the
        // signed raw URL and the listing type (defaults, never persisted).
        val projected = entry.toFileItem()
        assertEquals("a.mkv", projected.name)
        assertEquals("/Movies/a.mkv", projected.path)
        assertEquals(false, projected.isDirectory)
        assertEquals(0L, projected.size)
        assertEquals("2026", projected.modified)
        assertEquals(0, projected.type)
        assertEquals("h", projected.hash)
        assertNull(projected.rawUrl)
        assertEquals("https://cdn.example/a.jpg", projected.thumbnail)
    }

    @Test
    fun blankAccountOrPathStillDropped() {
        assertNull(RemoteInventoryPolicy.canonical("", "a.mkv", "/a.mkv", false, 1L, "", null))
        assertNull(
            RemoteInventoryPolicy.canonical(
                "https://list.example", "a.mkv", "", false, 1L, "", null
            )
        )
        // A dot-only path is the account root, not a blank identity.
        val dotRoot = RemoteInventoryPolicy.canonical(
            "https://list.example", "", ".", true, 0L, "", null
        )!!
        assertEquals("/", dotRoot.path)
    }
}
