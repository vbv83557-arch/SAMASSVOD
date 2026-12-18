package com.samavod.vod

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LargeCopyBufferTest {
    /** Records the largest read length the copy loop ever requests. */
    private class RecordingInputStream(data: ByteArray) : InputStream() {
        private val delegate = ByteArrayInputStream(data)
        var maxRequested = 0
            private set

        override fun read(): Int = delegate.read()

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length > maxRequested) maxRequested = length
            return delegate.read(buffer, offset, length)
        }
    }

    @Test fun copiesMoreThanOneBufferByteForByte() {
        val data = ByteArray(SafDownload.COPY_BUFFER_BYTES * 2 + 123) { (it % 251).toByte() }
        val input = RecordingInputStream(data)
        val output = ByteArrayOutputStream()
        val copied = SafDownload.copyLarge(input, output)
        assertEquals(data.size.toLong(), copied)
        assertArrayEquals(data, output.toByteArray())
        // The loop must request the large buffer, not copyTo's 8 KiB default.
        assertEquals(SafDownload.COPY_BUFFER_BYTES, input.maxRequested)
        assertTrue(SafDownload.COPY_BUFFER_BYTES > 8 * 1024)
    }

    @Test fun emptyAndExactMultipleInputsCopyExactly() {
        val emptyOut = ByteArrayOutputStream()
        assertEquals(0L, SafDownload.copyLarge(ByteArrayInputStream(ByteArray(0)), emptyOut))
        assertEquals(0, emptyOut.size())

        val exact = ByteArray(SafDownload.COPY_BUFFER_BYTES) { 7 }
        val exactOut = ByteArrayOutputStream()
        assertEquals(
            exact.size.toLong(),
            SafDownload.copyLarge(ByteArrayInputStream(exact), exactOut)
        )
        assertArrayEquals(exact, exactOut.toByteArray())
    }

    @Test fun smallInputIsUnchanged() {
        val data = "samavod".toByteArray()
        val output = ByteArrayOutputStream()
        assertEquals(data.size.toLong(), SafDownload.copyLarge(ByteArrayInputStream(data), output))
        assertArrayEquals(data, output.toByteArray())
    }
}
