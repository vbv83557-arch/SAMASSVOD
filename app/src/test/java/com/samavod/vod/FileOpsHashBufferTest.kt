package com.samavod.vod

import java.io.ByteArrayInputStream
import java.io.InputStream
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

class FileOpsHashBufferTest {

    /** Records the largest read length the hash loop ever requests. */
    private class RecordingInputStream(data: ByteArray) : InputStream() {
        private val delegate = ByteArrayInputStream(data)
        var maxRequested = 0
            private set
        var reads = 0
            private set

        override fun read(): Int = delegate.read()

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length > maxRequested) maxRequested = length
            reads++
            return delegate.read(buffer, offset, length)
        }
    }

    private fun expectedHex(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data)
            .joinToString("") { byte -> "%02x".format(byte) }

    @Test fun knownDigestsMatch() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            fileOpsSha256Hex(ByteArrayInputStream(ByteArray(0)))
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            fileOpsSha256Hex(ByteArrayInputStream("abc".toByteArray()))
        )
    }

    @Test fun largeInputUses128KiBReadsAndMatchesDigest() {
        val data = ByteArray(128 * 1024 * 2 + 123) { (it % 251).toByte() }
        val input = RecordingInputStream(data)
        assertEquals(expectedHex(data), fileOpsSha256Hex(input))
        assertEquals(128 * 1024, input.maxRequested)
        // Two full chunks, one tail, one end-of-stream probe.
        assertEquals(4, input.reads)
    }

    @Test fun exactBufferMultipleMatchesDigest() {
        val data = ByteArray(128 * 1024) { 7 }
        assertEquals(expectedHex(data), fileOpsSha256Hex(ByteArrayInputStream(data)))
    }
}
