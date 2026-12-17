package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import kotlin.random.Random

class ScanEngineSha256HexTest {
    private fun legacy(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Test fun matchesFreshDigestAndReusesStateAcrossFiles() {
        val buffer = ByteArray(32 * 1024)
        val digest = MessageDigest.getInstance("SHA-256")
        val random = Random(28)
        repeat(200) {
            val bytes = ByteArray(random.nextInt(0, 100_000)) { random.nextInt(256).toByte() }
            assertEquals(
                legacy(bytes),
                sha256Hex(ByteArrayInputStream(bytes), buffer, digest) { false }
            )
        }
    }

    @Test fun failedReadDoesNotLeakIntoNextFile() {
        val buffer = ByteArray(16)
        val digest = MessageDigest.getInstance("SHA-256")
        val failing = object : InputStream() {
            private var sent = false
            override fun read(): Int = throw IOException("boom")
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (sent) throw IOException("boom")
                sent = true
                b[off] = 7
                return 1
            }
        }
        assertThrows(IOException::class.java) { sha256Hex(failing, buffer, digest) { false } }
        val bytes = "next file".toByteArray(Charsets.UTF_8)
        assertEquals(legacy(bytes), sha256Hex(ByteArrayInputStream(bytes), buffer, digest) { false })
    }

    @Test fun cancellationThrowsAndResets() {
        val buffer = ByteArray(16)
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = ByteArray(1000) { 1 }
        assertThrows(InterruptedException::class.java) {
            sha256Hex(ByteArrayInputStream(bytes), buffer, digest) { true }
        }
        assertEquals(legacy(bytes), sha256Hex(ByteArrayInputStream(bytes), buffer, digest) { false })
    }
}
