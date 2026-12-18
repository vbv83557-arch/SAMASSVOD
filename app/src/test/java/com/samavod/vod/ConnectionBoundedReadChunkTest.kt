package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.SocketTimeoutException

class ConnectionBoundedReadChunkTest {
    private class RecordingInputStream(bytes: ByteArray) : InputStream() {
        private val delegate = ByteArrayInputStream(bytes)
        val requested = mutableListOf<Int>()
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            requested += length
            return delegate.read(buffer, offset, length)
        }
        override fun read(): Int = delegate.read()
    }

    @Test fun chunkGrowsOnlyAfterBodyProvesLarge() {
        assertEquals(32 * 1024, Connection.boundedReadChunkSize(0L))
        assertEquals(32 * 1024, Connection.boundedReadChunkSize(256L * 1024L - 1L))
        assertEquals(128 * 1024, Connection.boundedReadChunkSize(256L * 1024L))
    }

    @Test fun largeBodyUsesFewerLargerReadsWithSameContent() {
        val body = "x".repeat(1024 * 1024)
        val input = RecordingInputStream(body.toByteArray(Charsets.UTF_8))
        val read = Connection.readBounded(input, 16L * 1024 * 1024)
        assertEquals(body, read)
        assertEquals(128 * 1024, input.requested.max())
        // 8 x 32 KiB to reach 256 KiB, then 6 x 128 KiB, then the EOF read.
        assertEquals(15, input.requested.size)
    }

    @Test fun smallBodyKeepsHistoricalChunkAndLimitsStillApply() {
        val input = RecordingInputStream("hello".toByteArray(Charsets.UTF_8))
        assertEquals("hello", Connection.readBounded(input, 1024L))
        assertTrue(input.requested.all { it == 32 * 1024 })
        assertThrows(IllegalArgumentException::class.java) {
            Connection.readBounded(ByteArrayInputStream(ByteArray(600 * 1024)), 512L * 1024L)
        }
        assertThrows(SocketTimeoutException::class.java) {
            Connection.readBounded(
                ByteArrayInputStream("hello".toByteArray(Charsets.UTF_8)),
                maxBytes = 1024L,
                deadlineNanos = 500L,
                totalTimeoutMs = 1000L,
                clock = { 500L },
            )
        }
    }
}
