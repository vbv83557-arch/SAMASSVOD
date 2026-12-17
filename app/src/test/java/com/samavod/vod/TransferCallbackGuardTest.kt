package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TransferCallbackGuardTest {
    @Test fun normalCallbackRuns() {
        var calls = 0
        TransferCallbackGuard.run { calls++ }
        assertEquals(1, calls)
    }

    @Test fun throwingCallbackIsSwallowed() {
        // Must not escape: the transfer outcome is decided by the copy, not
        // by whether the progress/status observer happened to throw.
        TransferCallbackGuard.run { throw IllegalStateException("ui gone") }
        TransferCallbackGuard.run { throw InterruptedException("observer") }
    }

    @Test fun laterCallbacksStillRunAfterOneThrows() {
        val seen = mutableListOf<String>()
        TransferCallbackGuard.run { throw RuntimeException("first") }
        TransferCallbackGuard.run { seen += "second" }
        assertEquals(listOf("second"), seen)
    }

    @Test fun vmErrorsStillPropagate() {
        assertThrows(OutOfMemoryError::class.java) {
            TransferCallbackGuard.run { throw OutOfMemoryError("oom") }
        }
    }
}
