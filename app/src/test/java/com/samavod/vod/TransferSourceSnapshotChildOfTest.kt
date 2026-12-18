package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 21 (named extension after the six in map 262):
 * [TransferSourceSnapshotPolicy.childOf] is the live mapping that
 * turns each source listing into the snapshot CrossAccountTransfer
 * compares before a move may delete the source folder, yet no test
 * called it directly -- the existing tests hand-built Child values
 * and covered directoryChanged/isProvablyUnchanged only. A regression
 * in this mapping (a size dropped, a name folded differently) either
 * deletes a source that changed while copying or retains every move.
 */
class TransferSourceSnapshotChildOfTest {
    private fun item(
        name: String = "movie.mkv",
        path: String = "/Movies/movie.mkv",
        isDirectory: Boolean = false,
        size: Long = 100,
        modified: String = "2026-01-01",
        hash: String? = "abc"
    ) = FileItem(name, path, isDirectory, size, modified, hash = hash)

    @Test
    fun childOfLowercasesTheNameWithRootRulesOnly() {
        assertEquals(
            TransferSourceSnapshotPolicy.Child("movie.mkv", false, 100),
            TransferSourceSnapshotPolicy.childOf(item(name = "MoViE.MKV"))
        )
        // Locale.ROOT folding: capital I becomes dotted i, never the
        // Turkish dotless form, whatever the device locale is.
        assertEquals(
            "i.mkv",
            TransferSourceSnapshotPolicy.childOf(item(name = "I.MKV")).name
        )
        assertEquals(
            "ä.mkv",
            TransferSourceSnapshotPolicy.childOf(item(name = "Ä.MKV")).name
        )
    }

    @Test
    fun childOfDoesNotTrimOrCollapseTheName() {
        // Only case folds: padding and inner spacing stay part of the
        // identity, so a padded re-listing reads as changed and the
        // move retains the source (the safe direction).
        val clean = TransferSourceSnapshotPolicy.childOf(item())
        val padded = TransferSourceSnapshotPolicy.childOf(item(name = " movie.mkv "))
        assertEquals(" movie.mkv ", padded.name)
        assertTrue(
            TransferSourceSnapshotPolicy.directoryChanged(
                listOf(clean), listOf(padded)
            )
        )
        assertFalse(
            TransferSourceSnapshotPolicy.isProvablyUnchanged(
                listOf(clean), false, listOf(padded), false
            )
        )
    }

    @Test
    fun childOfKeepsFileSizeExactlyAndZeroesDirectorySize() {
        assertEquals(0L, TransferSourceSnapshotPolicy.childOf(item(size = 0)).size)
        assertEquals(
            Long.MAX_VALUE,
            TransferSourceSnapshotPolicy.childOf(item(size = Long.MAX_VALUE)).size
        )
        // No flooring: a negative listed size is carried as-is, so it
        // still differs from every non-negative re-listing.
        assertEquals(-1L, TransferSourceSnapshotPolicy.childOf(item(size = -1)).size)
        // A directory's listed size is meaningless and always reads 0,
        // positive or negative, so it can never fake a change.
        assertEquals(
            TransferSourceSnapshotPolicy.Child("sub", true, 0),
            TransferSourceSnapshotPolicy.childOf(
                item(name = "Sub", isDirectory = true, size = 999)
            )
        )
        assertEquals(
            0L,
            TransferSourceSnapshotPolicy.childOf(
                item(name = "sub", isDirectory = true, size = -5)
            ).size
        )
    }

    @Test
    fun childOfDistinguishesKindAtTheSameNameAndSize() {
        val file = TransferSourceSnapshotPolicy.childOf(item(name = "sub", size = 0))
        val folder = TransferSourceSnapshotPolicy.childOf(
            item(name = "sub", isDirectory = true, size = 0)
        )
        assertTrue(
            TransferSourceSnapshotPolicy.directoryChanged(
                listOf(file), listOf(folder)
            )
        )
    }

    @Test
    fun caseOnlyRenameReadsAsUnchanged() {
        // Documented as-is: the snapshot folds case, so a child
        // renamed only in case while copying still proves unchanged.
        // (The live copy loop separately refuses case-variant
        // siblings before copying; the snapshot alone does not.)
        val before = listOf(TransferSourceSnapshotPolicy.childOf(item(name = "Movie.mkv")))
        val after = listOf(TransferSourceSnapshotPolicy.childOf(item(name = "MOVIE.MKV")))
        assertTrue(
            TransferSourceSnapshotPolicy.isProvablyUnchanged(
                before, false, after, false
            )
        )
    }

    @Test
    fun caseVariantSiblingsCollapseAndCannotProveUnchanged() {
        // Two real children differing only in case map to the same
        // Child, and duplicate names can never prove a match -- even
        // against an identical re-listing of themselves.
        val dup = listOf(
            TransferSourceSnapshotPolicy.childOf(item(name = "A.mkv")),
            TransferSourceSnapshotPolicy.childOf(item(name = "a.mkv"))
        )
        assertEquals(dup[0], dup[1])
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(dup, dup))
        assertFalse(
            TransferSourceSnapshotPolicy.isProvablyUnchanged(dup, false, dup, false)
        )
    }

    @Test
    fun replacementWithSameNameAndSizeReadsAsUnchanged() {
        // Documented as-is, not fixed here: childOf carries only
        // name/kind/size, so a file replaced while copying by another
        // with the same name and size -- different path spelling,
        // modified time, and hash -- still proves "unchanged", and a
        // move may then delete a source version never fully copied.
        val before = listOf(TransferSourceSnapshotPolicy.childOf(item()))
        val after = listOf(
            TransferSourceSnapshotPolicy.childOf(
                item(
                    path = "/Elsewhere/movie.mkv",
                    modified = "2026-12-18",
                    hash = "different"
                )
            )
        )
        assertEquals(before, after)
        assertTrue(
            TransferSourceSnapshotPolicy.isProvablyUnchanged(
                before, false, after, false
            )
        )
    }

    @Test
    fun resizedFileThroughChildOfIsChanged() {
        val before = listOf(TransferSourceSnapshotPolicy.childOf(item(size = 100)))
        val after = listOf(TransferSourceSnapshotPolicy.childOf(item(size = 101)))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(before, after))
        assertFalse(
            TransferSourceSnapshotPolicy.isProvablyUnchanged(
                before, false, after, false
            )
        )
    }
}
