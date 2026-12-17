package com.samavod.vod

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class ConnectionDownloadCapTest {
    private fun copy(data: ByteArray, maxBytes: Long?): ByteArrayOutputStream {
        val out = ByteArrayOutputStream()
        Connection.copyCancellable(ByteArrayInputStream(data), out, null, maxBytes)
        return out
    }

    @Test fun withoutCapEverythingIsCopied() {
        val data = ByteArray(100_000) { (it % 251).toByte() }
        assertArrayEquals(data, copy(data, null).toByteArray())
    }

    @Test fun withinCapIsCopied() {
        val data = "hello".toByteArray()
        assertArrayEquals(data, copy(data, 100).toByteArray())
    }

    @Test fun exactlyAtCapIsCopied() {
        val data = ByteArray(64) { it.toByte() }
        assertArrayEquals(data, copy(data, 64).toByteArray())
    }

    @Test fun emptyInputWithinCapIsCopied() {
        assertEquals(0, copy(ByteArray(0), 1).size())
    }

    @Test fun exceedingCapThrowsAndDestinationNeverExceedsCap() {
        val out = ByteArrayOutputStream()
        val error = assertThrows(IllegalStateException::class.java) {
            Connection.copyCancellable(
                ByteArrayInputStream(ByteArray(100)), out, null, 10
            )
        }
        assertTrue(error.message.orEmpty().contains("10"))
        assertTrue(out.size() <= 10)
    }

    @Test fun exceedingCapAcrossChunksThrows() {
        // Larger than the internal 128 KiB buffer, so the cap is crossed
        // part-way through the stream rather than in the first chunk.
        val out = ByteArrayOutputStream()
        assertThrows(IllegalStateException::class.java) {
            Connection.copyCancellable(
                ByteArrayInputStream(ByteArray(200_000)), out, null, 40_000
            )
        }
        assertTrue(out.size() <= 40_000)
    }

    @Test fun nonPositiveCapIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { copy(ByteArray(1), 0) }
        assertThrows(IllegalArgumentException::class.java) { copy(ByteArray(1), -1) }
        // Rejected even when there is nothing to copy.
        assertThrows(IllegalArgumentException::class.java) { copy(ByteArray(0), 0) }
    }

    @Test fun downloadRejectsNonPositiveCapBeforeNetworkAccess() {
        val config = ConnectionConfig("https://files.example.com")
        assertThrows(IllegalArgumentException::class.java) {
            Connection.download(
                config,
                "https://files.example.com/d/file.mkv?sign=abc123",
                ByteArrayOutputStream(),
                null,
                0
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.download(
                config,
                "https://files.example.com/d/file.mkv",
                ByteArrayOutputStream(),
                null,
                -5
            )
        }
    }
}
