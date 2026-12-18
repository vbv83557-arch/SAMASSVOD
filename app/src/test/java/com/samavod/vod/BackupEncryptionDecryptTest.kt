package com.samavod.vod

import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Item 15 gap 8 (extension beyond the six gaps named in map 262):
 * encrypted-backup decryption integrity. Only envelope detection was
 * covered before; a wrong password, a tampered ciphertext, or a tampered
 * authenticated header must fail loudly instead of restoring garbage.
 * Real file picking and restore on a device stay NOT_RUN.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupEncryptionDecryptTest {

    private val password = "correct horse battery"
    private val plain = """{"format":"samavod-library-backup","note":"نسخة احتياطية"}"""

    private fun envelope(): JSONObject =
        JSONObject(BackupEncryption.encrypt(plain, password, "3.3"))

    @Test
    fun roundTripRestoresExactPlaintextAndEnvelopeIsWellFormed() {
        val encrypted = BackupEncryption.encrypt(plain, password, "3.3")
        val json = JSONObject(encrypted)

        assertEquals(BackupEncryption.FORMAT, json.getString("format"))
        assertEquals(1, json.getInt("version"))
        assertEquals("PBKDF2WithHmacSHA256", json.getString("kdf"))
        assertEquals("AES-256-GCM", json.getString("cipher"))
        assertTrue(json.getInt("iterations") in 150_000..600_000)
        assertEquals(16, Base64.getDecoder().decode(json.getString("salt")).size)
        assertEquals(12, Base64.getDecoder().decode(json.getString("nonce")).size)
        assertFalse("ciphertext must not leak the plaintext", encrypted.contains("نسخة احتياطية"))
        assertEquals(plain, BackupEncryption.decrypt(encrypted, password))

        // Random salt and nonce: encrypting the same backup twice differs.
        val again = BackupEncryption.encrypt(plain, password, "3.3")
        assertFalse(encrypted == again)
        assertEquals(plain, BackupEncryption.decrypt(again, password))
    }

    @Test
    fun wrongOrEmptyPasswordIsRejected() {
        val encrypted = BackupEncryption.encrypt(plain, password, "3.3")
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "wrong password entirely")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.encrypt(plain, "short", "3.3")
        }
    }

    @Test
    fun tamperedCiphertextOrAuthenticatedHeaderIsRejected() {
        val tamperedCipher = envelope().apply {
            val bytes = Base64.getDecoder().decode(getString("ciphertext"))
            bytes[0] = (bytes[0].toInt() xor 1).toByte()
            put("ciphertext", Base64.getEncoder().encodeToString(bytes))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(tamperedCipher.toString(), password)
        }

        // appVersion and createdAt are bound as additional authenticated data.
        val tamperedVersion = envelope().put("appVersion", "9.9")
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(tamperedVersion.toString(), password)
        }
        val tamperedTime = envelope().apply {
            put("createdAt", getLong("createdAt") + 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(tamperedTime.toString(), password)
        }
    }

    @Test
    fun unsupportedOrMalformedEnvelopeIsRejectedBeforeRestore() {
        val cases = listOf(
            envelope().put("format", "samavod-library-backup"),
            envelope().put("version", 2),
            envelope().put("kdf", "PBKDF2WithHmacSHA1"),
            envelope().put("cipher", "AES-128-GCM"),
            envelope().put("iterations", 149_999),
            envelope().put("iterations", 600_001),
            envelope().put("salt", Base64.getEncoder().encodeToString(ByteArray(8))),
            envelope().put("nonce", Base64.getEncoder().encodeToString(ByteArray(16))),
            envelope().put("ciphertext", Base64.getEncoder().encodeToString(ByteArray(8))),
            envelope().apply { remove("salt") }
        )
        for ((index, bad) in cases.withIndex()) {
            assertThrows("malformed envelope case $index must be rejected",
                IllegalArgumentException::class.java) {
                BackupEncryption.decrypt(bad.toString(), password)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt("not json", password)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(plain, password)
        }
    }
}
