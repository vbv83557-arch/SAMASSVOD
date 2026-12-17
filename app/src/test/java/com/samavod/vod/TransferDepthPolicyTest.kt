package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferDepthPolicyTest {

    @Test fun topLevelAndBoundaryDepthsAreAllowed() {
        assertTrue(TransferDepthPolicy.entryDepthAllowed(0))
        assertTrue(TransferDepthPolicy.entryDepthAllowed(TransferDepthPolicy.MAX_ENTRY_DEPTH))
        TransferDepthPolicy.requireEntryDepth(0, "Series")
        TransferDepthPolicy.requireEntryDepth(TransferDepthPolicy.MAX_ENTRY_DEPTH, "Season 1")
    }

    @Test fun depthBeyondCapIsRejectedWithSourceRetained() {
        assertFalse(TransferDepthPolicy.entryDepthAllowed(TransferDepthPolicy.MAX_ENTRY_DEPTH + 1))
        val error = assertThrows(IllegalArgumentException::class.java) {
            TransferDepthPolicy.requireEntryDepth(TransferDepthPolicy.MAX_ENTRY_DEPTH + 1, "episode.mkv")
        }
        assertTrue(error.message.orEmpty().contains("source item was retained"))
    }

    @Test fun negativeDepthIsRejected() {
        assertFalse(TransferDepthPolicy.entryDepthAllowed(-1))
        assertThrows(IllegalArgumentException::class.java) {
            TransferDepthPolicy.requireEntryDepth(-1, "episode.mkv")
        }
    }

    @Test fun missingAncestorDepthIsBounded() {
        TransferDepthPolicy.requireMissingAncestorDepth(0, "/Archive")
        TransferDepthPolicy.requireMissingAncestorDepth(
            TransferDepthPolicy.MAX_MISSING_ANCESTOR_DEPTH, "/Archive/Series")
        assertThrows(IllegalArgumentException::class.java) {
            TransferDepthPolicy.requireMissingAncestorDepth(
                TransferDepthPolicy.MAX_MISSING_ANCESTOR_DEPTH + 1, "/Archive/Series")
        }
    }
}
