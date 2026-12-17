package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferSourceRecheckPolicyTest {
    private val original = FileItem("movie.mkv", "/movie.mkv", false, 4, "2026-12-16T10:00:00Z")

    @Test fun unchangedSourceMayBeDeleted() {
        assertTrue(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy()))
    }

    @Test fun sameSizeReplacementWithNewerStampIsRetained() {
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy(modified = "2026-12-16T10:05:00Z")))
    }

    @Test fun missingOrUnverifiableSourceIsRetained() {
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, null))
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy(modified = "")))
    }

    @Test fun renamedResizedOrDirectorySourceIsRetained() {
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy(name = "Movie.mkv")))
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy(size = 5)))
        assertFalse(TransferSourceRecheckPolicy.isSameCopiedFile(original, original.copy(isDirectory = true)))
    }

    @Test fun serversWithoutStampsFallBackToNameTypeAndSize() {
        val unstamped = original.copy(modified = "")
        assertTrue(TransferSourceRecheckPolicy.isSameCopiedFile(unstamped, unstamped.copy()))
    }
}
