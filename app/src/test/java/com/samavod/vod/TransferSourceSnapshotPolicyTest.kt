package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prompt 13: a move may delete the source only when it provably did not change while copying. */
class TransferSourceSnapshotPolicyTest {
    private fun child(name: String, dir: Boolean = false, size: Long = 10) =
        TransferSourceSnapshotPolicy.Child(name, dir, if (dir) 0 else size)

    @Test fun identicalFreshListingsAreProvablyUnchanged() {
        val before = listOf(child("a.mkv"), child("sub", dir = true))
        assertTrue(TransferSourceSnapshotPolicy.isProvablyUnchanged(before, false, before.reversed(), false))
    }

    @Test fun addedRemovedResizedOrRetypedChildIsChanged() {
        val before = listOf(child("a.mkv"))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(before, before + child("late.mkv")))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(before, emptyList()))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(before, listOf(child("a.mkv", size = 11))))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(before, listOf(child("a.mkv", dir = true))))
    }

    @Test fun staleListingNeverProvesUnchanged() {
        val listing = listOf(child("a.mkv"))
        assertFalse(TransferSourceSnapshotPolicy.isProvablyUnchanged(listing, true, listing, false))
        assertFalse(TransferSourceSnapshotPolicy.isProvablyUnchanged(listing, false, listing, true))
    }

    @Test fun duplicateNamesCannotProveUnchangedAndFileSizeChangeIsDetected() {
        val dup = listOf(child("a.mkv"), child("a.mkv"))
        assertTrue(TransferSourceSnapshotPolicy.directoryChanged(dup, dup))
        assertTrue(TransferSourceSnapshotPolicy.fileChanged(10, 11))
        assertFalse(TransferSourceSnapshotPolicy.fileChanged(10, 10))
    }
}
