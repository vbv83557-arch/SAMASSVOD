package com.samavod.vod

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Guards the 128 KiB whole-file copy chunk in [Connection.copyCancellable]. */
class ConnectionCopyBufferTest {
    private class RecordingInputStream(data: ByteArray) : InputStream() {
        private val delegate = ByteArrayInputStream(data)
        var maxRequestedLength = 0
            private set
        var readCalls = 0
            private set

        override fun read(): Int = delegate.read()

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            readCalls++
            if (length > maxRequestedLength) maxRequestedLength = length
            return delegate.read(buffer, offset, length)
        }
    }

    @Test fun copyRequestsLargeChunksAndPreservesBytes() {
        val data = ByteArray(300_000) { (it % 251).toByte() }
        val input = RecordingInputStream(data)
        val out = ByteArrayOutputStream()
        Connection.copyCancellable(input, out, null, null)
        assertArrayEquals(data, out.toByteArray())
        assertEquals(128 * 1024, Connection.COPY_BUFFER_BYTES)
        assertEquals(Connection.COPY_BUFFER_BYTES, input.maxRequestedLength)
        // 300,000 bytes in 128 KiB chunks: 3 data reads plus the EOF read.
        assertEquals(4, input.readCalls)
    }

    @Test fun emptyAndExactChunkInputsAreCopied() {
        val empty = ByteArrayOutputStream()
        Connection.copyCancellable(ByteArrayInputStream(ByteArray(0)), empty, null, null)
        assertEquals(0, empty.size())
        val exact = ByteArray(Connection.COPY_BUFFER_BYTES) { (it % 253).toByte() }
        val out = ByteArrayOutputStream()
        Connection.copyCancellable(ByteArrayInputStream(exact), out, null, null)
        assertArrayEquals(exact, out.toByteArray())
    }

    @Test fun capAndCancellationStillApplyPerChunk() {
        val capped = ByteArrayOutputStream()
        assertThrows(IllegalStateException::class.java) {
            Connection.copyCancellable(
                ByteArrayInputStream(ByteArray(200_000)), capped, null, 150_000
            )
        }
        assertTrue(capped.size() <= 150_000)

        val cancellation = RequestCancellation()
        cancellation.cancel()
        assertThrows(InterruptedException::class.java) {
            Connection.copyCancellable(
                ByteArrayInputStream(ByteArray(10)), ByteArrayOutputStream(), cancellation, null
            )
        }
    }
}
