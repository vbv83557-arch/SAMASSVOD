package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gap 23 (named extension after map 262's six): the direct
 * [RemoteScanPagePolicy] canonicalisation a resumed folder trusts
 * for its already-fetched pages. The existing page tests reach it
 * only through ScanDatabase rows; no test called these functions
 * directly, so the blank-active-path/root distinction, the cursor
 * floors, and the item field sanitising were pinned only by the
 * database round-trip.
 */
class RemoteScanPageCanonicalDeepTest {

    @Test
    fun blankActivePathStaysBlankWhileRootSpellingsBecomeRoot() {
        // No active folder is not the root folder: blank must stay
        // blank or a resume would treat "nothing in progress" as a
        // saved root page.
        assertEquals("", RemoteScanPagePolicy.canonicalActivePath(""))
        assertEquals("", RemoteScanPagePolicy.canonicalActivePath("   "))
        assertEquals("/", RemoteScanPagePolicy.canonicalActivePath("/"))
        assertEquals("/", RemoteScanPagePolicy.canonicalActivePath("//"))
        assertEquals("/", RemoteScanPagePolicy.canonicalActivePath("/./"))
        assertEquals(
            "/Movies",
            RemoteScanPagePolicy.canonicalActivePath("Movies/")
        )
        assertEquals(
            "/Movies/a",
            RemoteScanPagePolicy.canonicalActivePath("//Movies//a//")
        )
        // The folder form has no blank state: blank and "." are root.
        assertEquals("/", RemoteScanPagePolicy.canonicalFolder(""))
        assertEquals("/", RemoteScanPagePolicy.canonicalFolder("  "))
        assertEquals("/", RemoteScanPagePolicy.canonicalFolder("."))
    }

    @Test
    fun pageTotalAndFingerprintAreFlooredAndTrimmed() {
        assertEquals(1, RemoteScanPagePolicy.canonicalPage(0))
        assertEquals(1, RemoteScanPagePolicy.canonicalPage(-7))
        assertEquals(1, RemoteScanPagePolicy.canonicalPage(Int.MIN_VALUE))
        assertEquals(1, RemoteScanPagePolicy.canonicalPage(1))
        assertEquals(2, RemoteScanPagePolicy.canonicalPage(2))
        assertEquals(0, RemoteScanPagePolicy.canonicalTotal(-1))
        assertEquals(0, RemoteScanPagePolicy.canonicalTotal(0))
        assertEquals(250, RemoteScanPagePolicy.canonicalTotal(250))
        assertEquals(
            "fp-1",
            RemoteScanPagePolicy.canonicalFingerprint("  fp-1  ")
        )
        assertEquals("", RemoteScanPagePolicy.canonicalFingerprint("   "))
        // Only the edges are trimmed; an inner space stays part of
        // the fingerprint and will simply never match a computed one.
        assertEquals(
            "a b",
            RemoteScanPagePolicy.canonicalFingerprint(" a b ")
        )
    }

    @Test
    fun canonicalItemDropsBlankPathAndSanitisesFields() {
        val item = RemoteScanPagePolicy.canonical(
            FileItem(
                "", "//Movies//a.mkv", false, -9L, " 2026 ",
                hash = "  ",
                thumbnail = "https://cdn.example/a.jpg?sign=secret"
            )
        )!!
        assertEquals("a.mkv", item.name)
        assertEquals("/Movies/a.mkv", item.path)
        assertEquals(0L, item.size)
        assertEquals("2026", item.modified)
        assertNull(item.hash)
        // A signed thumbnail is never persisted with the saved page.
        assertNull(item.thumbnail)
        assertNull(
            RemoteScanPagePolicy.canonical(
                "x.mkv", "   ", false, 1L, "", null, null
            )
        )
        assertNull(
            RemoteScanPagePolicy.canonical(
                FileItem("x.mkv", "", false, 1L, "")
            )
        )
    }

    @Test
    fun canonicalItemNameFallsBackToLastPathSegment() {
        // A name carrying its own slash keeps only the last segment.
        assertEquals(
            "b.mkv",
            RemoteScanPagePolicy.canonical(
                "other/b.mkv", "/Movies/b.mkv", false, 1L, "", null, null
            )!!.name
        )
        assertEquals(
            "spaced name.mkv",
            RemoteScanPagePolicy.canonical(
                "  spaced name.mkv  ", "/Movies/x.mkv",
                false, 1L, "", null, null
            )!!.name
        )
        assertEquals(
            "c.mkv",
            RemoteScanPagePolicy.canonical(
                "/", "/Movies/c.mkv", false, 1L, "", null, null
            )!!.name
        )
        assertEquals(
            "Movies",
            RemoteScanPagePolicy.canonical(
                "", "/Movies/", true, 0L, "", null, null
            )!!.name
        )
    }

    @Test
    fun canonicalItemDropsTypeAndRawUrlAndKeepsSafeThumbnail() {
        val item = RemoteScanPagePolicy.canonical(
            FileItem(
                "a.mkv", "/Movies/a.mkv", false, 10L, "2026",
                type = 7, hash = " abc ",
                rawUrl = "https://cdn.example/a.mkv?sign=secret",
                thumbnail = " /thumbs/a.jpg "
            )
        )!!
        assertEquals("abc", item.hash)
        assertEquals("/thumbs/a.jpg", item.thumbnail)
        // Pinned as-is: the saved-page form rebuilds the item, so a
        // live type and raw URL do not survive a save/resume cycle.
        assertEquals(0, item.type)
        assertNull(item.rawUrl)
        // A protocol-relative thumbnail is not persistable either.
        assertNull(
            RemoteScanPagePolicy.canonical(
                "a.mkv", "/Movies/a.mkv", false, 1L, "", null,
                "//cdn.example/a.jpg"
            )!!.thumbnail
        )
    }

    @Test
    fun dotDotIsKeptAndFolderCaseIsPreserved() {
        // ".." is never resolved into a different folder, so this
        // spelling stays a different saved page from "/Series".
        assertEquals(
            "/Movies/../Series",
            RemoteScanPagePolicy.canonicalFolder("/Movies/../Series")
        )
        assertNotEquals(
            RemoteScanPagePolicy.canonicalFolder("/Movies/../Series"),
            RemoteScanPagePolicy.canonicalFolder("/Series")
        )
        assertNotEquals(
            RemoteScanPagePolicy.canonicalFolder("/movies"),
            RemoteScanPagePolicy.canonicalFolder("/Movies")
        )
        assertEquals(
            "/Movies",
            RemoteScanPagePolicy.canonicalActivePath("/Movies/.")
        )
        // Pinned as-is: a "." item path canonicalises to the root
        // with an empty name, rather than being dropped as blank.
        val dot = RemoteScanPagePolicy.canonical(
            "", ".", true, 5L, "", null, null
        )!!
        assertEquals("/", dot.path)
        assertEquals("", dot.name)
        assertTrue(dot.isDirectory)
        assertEquals(5L, dot.size)
    }
}
