package com.samavod.vod

import java.io.ByteArrayInputStream
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Batch 4 task 8: Connection.upload owns the caller's input stream (callers
 * hand over a freshly opened ContentResolver stream and never close it), so
 * it must close it even when validation or cancellation fails before the
 * copy starts.
 */
class ConnectionUploadStreamCloseTest {

    private class TrackingInput(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var closed = false
        override fun close() {
            closed = true
            super.close()
        }
    }

    @Test
    fun invalidBaseUrlStillClosesInput() {
        val input = TrackingInput(byteArrayOf(1, 2, 3))
        try {
            Connection.upload(
                ConnectionConfig("http://files.example.com", "token"),
                "/upload.bin",
                input,
                3
            )
            fail("Expected IllegalArgumentException for cleartext remote base")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
        assertTrue("input must be closed on validation failure", input.closed)
    }

    @Test
    fun preCancelledUploadStillClosesInput() {
        val input = TrackingInput(byteArrayOf(1, 2, 3))
        val cancellation = RequestCancellation().apply { cancel() }
        try {
            Connection.upload(
                ConnectionConfig("https://files.example.com", "token"),
                "/upload.bin",
                input,
                3,
                cancellation = cancellation
            )
            fail("Expected InterruptedException for pre-cancelled upload")
        } catch (expected: InterruptedException) {
            // expected
        }
        assertTrue("input must be closed on cancellation", input.closed)
    }
}
