package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferReplaceIdentityPolicyTest {
    private fun item(
        name: String = "movie.mkv",
        isDirectory: Boolean = false,
        size: Long = 1024,
        modified: String = "2026-12-16T10:00:00Z",
        hash: String? = null,
    ) = FileItem(name, "/dest/$name", isDirectory, size, modified, hash = hash)

    @Test fun unchangedDestinationIsTheConfirmedItem() {
        assertTrue(TransferReplaceIdentityPolicy.isSameConfirmedItem(item(), item()))
    }

    @Test fun vanishedDestinationIsNotTheConfirmedItem() {
        assertFalse(TransferReplaceIdentityPolicy.isSameConfirmedItem(item(), null))
    }

    @Test fun swappedFileWithDifferentSizeOrModifiedIsRejected() {
        assertFalse(TransferReplaceIdentityPolicy.isSameConfirmedItem(item(), item(size = 9999)))
        assertFalse(
            TransferReplaceIdentityPolicy.isSameConfirmedItem(
                item(), item(modified = "2026-12-16T10:05:00Z")))
    }

    @Test fun kindOrCaseChangeIsRejected() {
        assertFalse(TransferReplaceIdentityPolicy.isSameConfirmedItem(item(), item(isDirectory = true)))
        assertFalse(TransferReplaceIdentityPolicy.isSameConfirmedItem(item(), item(name = "Movie.mkv")))
    }

    @Test fun hashMismatchIsRejectedButMissingHashDoesNotBlock() {
        assertFalse(
            TransferReplaceIdentityPolicy.isSameConfirmedItem(
                item(hash = "abc123"), item(hash = "def456")))
        assertTrue(
            TransferReplaceIdentityPolicy.isSameConfirmedItem(
                item(hash = "ABC123"), item(hash = "abc123")))
        assertTrue(
            TransferReplaceIdentityPolicy.isSameConfirmedItem(
                item(hash = "abc123"), item(hash = null)))
    }
}
