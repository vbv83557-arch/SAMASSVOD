package com.samavod.vod

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureStore internal constructor(
    private val context: Context,
    private val keyProvider: () -> SecretKey
) {
    constructor(context: Context) : this(context, { androidKeyStoreKey() })

    /** Measurement-only legacy counters; exposed for [AccountRepository]. */
    internal val legacyUsage: LegacyUsageCounters = LegacyUsageCounters(context)

    sealed interface Result {
        data object Absent : Result
        data class Value(val value: String) : Result
        data class Corrupt(val reason: String) : Result
    }

    private val preferences get() = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun put(name: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
        cipher.updateAAD(aad(name))
        val bytes = cipher.iv + cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        check(
            preferences.edit()
                .putString(name, Base64.encodeToString(bytes, Base64.NO_WRAP))
                .commit()
        ) { "SecureStore could not persist entry" }
    }

    fun getResult(name: String): Result {
        val encoded = preferences.getString(name, null) ?: return Result.Absent
        val bytes = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (error: Exception) {
            return Result.Corrupt(error.javaClass.simpleName)
        }
        if (bytes.size <= IV_SIZE) return Result.Corrupt("entry too short")

        return try {
            Result.Value(decrypt(name, bytes, useAad = true))
        } catch (aadError: Exception) {
            try {
                val legacyValue = decrypt(name, bytes, useAad = false)
                legacyUsage.record(LegacyUsageCounters.NO_AAD_READ)
                // Entries written before AAD binding are migrated in place on
                // first successful read. Migration is best-effort: returning
                // the verified legacy value is safer than losing a credential
                // because the rewrite failed.
                runCatching { put(name, legacyValue) }.onFailure {
                    legacyUsage.record(LegacyUsageCounters.NO_AAD_REWRITE_FAILED)
                }
                Result.Value(legacyValue)
            } catch (_: Exception) {
                Result.Corrupt(aadError.javaClass.simpleName)
            }
        }
    }

    fun get(name: String): String? = (getResult(name) as? Result.Value)?.value

    fun remove(name: String) {
        check(preferences.edit().remove(name).commit()) {
            "SecureStore could not remove entry"
        }
    }

    private fun decrypt(name: String, bytes: ByteArray, useAad: Boolean): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            keyProvider(),
            GCMParameterSpec(TAG_BITS, bytes.copyOfRange(0, IV_SIZE))
        )
        if (useAad) cipher.updateAAD(aad(name))
        return String(
            cipher.doFinal(bytes.copyOfRange(IV_SIZE, bytes.size)),
            StandardCharsets.UTF_8
        )
    }

    private fun aad(name: String): ByteArray =
        "samavod-secure-store-v2:$name".toByteArray(StandardCharsets.UTF_8)

    companion object {
        private const val PREFERENCES_NAME = "vault"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val TAG_BITS = 128
        private const val KEY_ALIAS = "samavod.aes"

        private fun androidKeyStoreKey(): SecretKey {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
            return KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
            ).apply {
                init(
                    KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .build()
                )
            }.generateKey()
        }
    }
}
