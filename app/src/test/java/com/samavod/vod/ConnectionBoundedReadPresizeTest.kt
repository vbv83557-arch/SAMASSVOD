package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class ConnectionBoundedReadPresizeTest {
    @Test fun initialCapacityFollowsExpectedLengthWithinCaps() {
        assertEquals(8192, Connection.boundedReadInitialCapacity(-1L, 16L * 1024 * 1024))
        assertEquals(8192, Connection.boundedReadInitialCapacity(0L, 16L * 1024 * 1024))
        assertEquals(32, Connection.boundedReadInitialCapacity(5L, 16L * 1024 * 1024))
        assertEquals(100_000, Connection.boundedReadInitialCapacity(100_000L, 16L * 1024 * 1024))
        // Presize never exceeds the byte cap or the 1 MiB allocation guard.
        assertEquals(500, Connection.boundedReadInitialCapacity(100_000L, 500L))
        assertEquals(1024 * 1024, Connection.boundedReadInitialCapacity(16L * 1024 * 1024, 16L * 1024 * 1024))
    }

    @Test fun readWithExpectedHintReturnsSameBody() {
        val body = "x".repeat(200_000)
        val read = Connection.readBounded(
            ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)),
            16L * 1024 * 1024, Long.MAX_VALUE, Connection.DEFAULT_TOTAL_TIMEOUT_MS,
            expectedBytes = body.length.toLong()
        )
        assertEquals(body, read)
    }

    @Test fun lyingExpectedHintChangesNeitherBodyNorCap() {
        // Header promises far more than arrives: body is still exact.
        assertEquals(
            "hello",
            Connection.readBounded(
                ByteArrayInputStream("hello".toByteArray()), 16L * 1024 * 1024,
                Long.MAX_VALUE, Connection.DEFAULT_TOTAL_TIMEOUT_MS,
                expectedBytes = 16L * 1024 * 1024
            )
        )
        // Header promises less than arrives: the byte cap still rejects.
        assertThrows(IllegalArgumentException::class.java) {
            Connection.readBounded(
                ByteArrayInputStream(ByteArray(10)), 5,
                Long.MAX_VALUE, Connection.DEFAULT_TOTAL_TIMEOUT_MS,
                expectedBytes = 1L
            )
        }
    }
}
