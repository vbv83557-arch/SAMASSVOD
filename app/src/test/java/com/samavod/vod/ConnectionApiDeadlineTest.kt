package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.SocketTimeoutException

class ConnectionApiDeadlineTest {

    /** Stream that yields one byte per read, so the fake clock can cross the deadline mid-body. */
    private class DripInputStream(private val bytes: ByteArray) : InputStream() {
        private var index = 0
        override fun read(): Int = if (index < bytes.size) bytes[index++].toInt() and 0xFF else -1
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (index >= bytes.size) return -1
            buffer[offset] = bytes[index++]
            return 1
        }
    }

    @Test fun deadlineExpiresWhileReadingResponse() {
        // Clock advances 600ms per check against a 1000ms deadline: the read starts
        // in time but the deadline passes while the body is still arriving.
        var now = 0L
        val clock = { now += 600_000_000L; now }
        val error = assertThrows(SocketTimeoutException::class.java) {
            Connection.readBounded(
                DripInputStream("hello".toByteArray()),
                maxBytes = 1024,
                deadlineNanos = 1_000_000_000L,
                totalTimeoutMs = 1000,
                clock = clock,
            )
        }
        assertTrue(error.message!!.contains("1000"))
    }

    @Test fun deadlineAlreadyPassedBeforeReading() {
        assertThrows(SocketTimeoutException::class.java) {
            Connection.readBounded(
                ByteArrayInputStream("hello".toByteArray()),
                maxBytes = 1024,
                deadlineNanos = 500L,
                totalTimeoutMs = 1000,
                clock = { 500L },
            )
        }
    }

    @Test fun readsFullyWhenDeadlineNotReached() {
        var now = 0L
        val clock = { now += 1_000_000L; now }
        assertEquals(
            "hello",
            Connection.readBounded(
                DripInputStream("hello".toByteArray()),
                maxBytes = 1024,
                deadlineNanos = 1_000_000_000L,
                totalTimeoutMs = 1000,
                clock = clock,
            ),
        )
    }

    @Test fun requireBeforeDeadlineBoundary() {
        Connection.requireBeforeDeadline(deadlineNanos = 100L, totalTimeoutMs = 60_000, nowNanos = 99L)
        assertThrows(SocketTimeoutException::class.java) {
            Connection.requireBeforeDeadline(deadlineNanos = 100L, totalTimeoutMs = 60_000, nowNanos = 100L)
        }
    }

    @Test fun remainingMsIsPositiveAndCappedByDeadline() {
        assertEquals(1500L, Connection.remainingMs(deadlineNanos = 2_000_000_000L, totalTimeoutMs = 2000, nowNanos = 500_000_000L))
        // Sub-millisecond remainder must not become 0 (which means "no timeout" for sockets).
        assertEquals(1L, Connection.remainingMs(deadlineNanos = 1_000_000L, totalTimeoutMs = 2000, nowNanos = 999_999L))
    }

    @Test fun deadlineFromNowSaturatesInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, Connection.deadlineFromNow(Long.MAX_VALUE, nowNanos = 123L))
        assertEquals(1_000_000_123L, Connection.deadlineFromNow(1000, nowNanos = 123L))
    }

    @Test fun requestRejectsNonPositiveTotalTimeoutBeforeAnyNetworkUse() {
        val config = ConnectionConfig("https://example.invalid")
        assertThrows(IllegalArgumentException::class.java) {
            Connection.request(config, "/api/me", totalTimeoutMs = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.request(config, "/api/me", totalTimeoutMs = -1)
        }
    }

    @Test fun defaultTotalTimeoutIsSixtySeconds() {
        assertEquals(60_000L, Connection.DEFAULT_TOTAL_TIMEOUT_MS)
    }
}
