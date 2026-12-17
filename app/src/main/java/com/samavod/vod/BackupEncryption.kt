package com.samavod.vod

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based authenticated encryption for portable backup files.
 * The password-derived key is held only in memory and is never serialized.
 */
internal object BackupEncryption {
    const val FORMAT = "samavod-library-backup-encrypted"
    private const val VERSION = 1
    private const val KDF = "PBKDF2WithHmacSHA256"
    private const val CIPHER = "AES-256-GCM"
    private const val ITERATIONS = 210_000
    private const val MIN_ITERATIONS = 150_000
    private const val MAX_ITERATIONS = 600_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128

    fun isEncrypted(raw: String): Boolean {
        // Fast negative for plain backups, which can be tens of megabytes: the
        // format value can only equal FORMAT if the literal text appears, or if
        // a \u escape builds some of its letters (no other JSON escape yields a
        // letter of FORMAT). With neither present the parse below could only
        // return false, so skip building the whole JSON tree. Any doubt parses.
        if (!raw.contains(FORMAT) && !raw.contains("\\u")) return false
        return try {
            JSONObject(raw).optString("format") == FORMAT
        } catch (_: Exception) {
            false
        }
    }

    fun encrypt(plainText: String, password: String, appVersion: String): String {
        require(password.length >= 8) { "Backup password must contain at least 8 characters." }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val createdAt = System.currentTimeMillis()
        val aad = aad(VERSION, ITERATIONS, appVersion, createdAt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt, ITERATIONS), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(aad)
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("appVersion", appVersion)
            .put("createdAt", createdAt)
            .put("kdf", KDF)
            .put("iterations", ITERATIONS)
            .put("cipher", CIPHER)
            .put("salt", Base64.getEncoder().encodeToString(salt))
            .put("nonce", Base64.getEncoder().encodeToString(nonce))
            .put("ciphertext", Base64.getEncoder().encodeToString(encrypted))
            .toString(2)
    }

    fun decrypt(raw: String, password: String): String {
        require(password.isNotEmpty()) { "Enter the backup password." }
        try {
            val envelope = JSONObject(raw)
            require(envelope.optString("format") == FORMAT) { "This is not an encrypted SAMAVOD backup." }
            val version = envelope.optInt("version", -1)
            require(version == VERSION) { "Unsupported encrypted backup version." }
            require(envelope.optString("kdf") == KDF && envelope.optString("cipher") == CIPHER) {
                "Unsupported encrypted backup algorithms."
            }
            val iterations = envelope.optInt("iterations", -1)
            require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) { "Unsupported password derivation parameters." }
            val salt = Base64.getDecoder().decode(envelope.getString("salt"))
            val nonce = Base64.getDecoder().decode(envelope.getString("nonce"))
            val encrypted = Base64.getDecoder().decode(envelope.getString("ciphertext"))
            require(salt.size == SALT_BYTES && nonce.size == NONCE_BYTES && encrypted.size >= 16) {
                "Encrypted backup envelope is malformed."
            }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(aad(version, iterations, envelope.optString("appVersion"), envelope.optLong("createdAt")))
            return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        } catch (failure: AEADBadTagException) {
            throw IllegalArgumentException("Backup password is incorrect or the encrypted file was modified.", failure)
        } catch (failure: IllegalArgumentException) {
            throw failure
        } catch (failure: Exception) {
            throw IllegalArgumentException("Backup password is incorrect or the encrypted file is invalid.", failure)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val passwordChars = password.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, iterations, 256)
        passwordChars.fill(0.toChar())
        return try {
            val key = SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
            try { SecretKeySpec(key, "AES") } finally { key.fill(0) }
        } finally {
            spec.clearPassword()
        }
    }

    private fun aad(version: Int, iterations: Int, appVersion: String, createdAt: Long): ByteArray =
        "$FORMAT|$version|$KDF|$iterations|$CIPHER|$appVersion|$createdAt".toByteArray(StandardCharsets.UTF_8)
}
