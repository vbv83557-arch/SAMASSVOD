package com.samavod.vod

import android.content.Context
import android.util.Base64
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SecureStoreTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val preferences get() = context.getSharedPreferences("vault", Context.MODE_PRIVATE)
    private lateinit var key: SecretKey
    private lateinit var store: SecureStore

    @Before
    fun setUp() {
        preferences.edit().clear().commit()
        key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        store = SecureStore(context) { key }
    }

    @Test
    fun putAndGetRoundTrip() {
        store.put("token", "secret-value")
        assertEquals(SecureStore.Result.Value("secret-value"), store.getResult("token"))
    }

    @Test
    fun arabicAndEmptyValuesRoundTrip() {
        store.put("arabic", "رمز سري")
        store.put("empty", "")
        assertEquals("رمز سري", store.get("arabic"))
        assertEquals("", store.get("empty"))
    }

    @Test
    fun absentIsDistinctFromCorrupt() {
        assertEquals(SecureStore.Result.Absent, store.getResult("missing"))
        preferences.edit().putString("broken", "not-base64!").commit()
        assertTrue(store.getResult("broken") is SecureStore.Result.Corrupt)
    }

    @Test
    fun removeDeletesEntry() {
        store.put("token", "secret")
        store.remove("token")
        assertEquals(SecureStore.Result.Absent, store.getResult("token"))
        assertTrue(!preferences.contains("token"))
    }

    @Test
    fun replacementUsesFreshIv() {
        store.put("token", "same")
        val first = preferences.getString("token", null)
        store.put("token", "same")
        val second = preferences.getString("token", null)
        assertNotEquals(first, second)
        assertEquals("same", store.get("token"))
    }

    @Test
    fun entriesAreIndependent() {
        store.put("one", "first")
        store.put("two", "second")
        store.remove("one")
        assertEquals(SecureStore.Result.Absent, store.getResult("one"))
        assertEquals("second", store.get("two"))
    }

    @Test
    fun ciphertextCopiedToAnotherNameDoesNotDecrypt() {
        store.put("one", "secret")
        val copied = preferences.getString("one", null)
        preferences.edit().putString("two", copied).commit()
        assertTrue(store.getResult("two") is SecureStore.Result.Corrupt)
    }

    @Test
    fun tamperedCiphertextIsCorrupt() {
        store.put("token", "secret")
        val bytes = Base64.decode(preferences.getString("token", null), Base64.NO_WRAP)
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 1).toByte()
        preferences.edit()
            .putString("token", Base64.encodeToString(bytes, Base64.NO_WRAP))
            .commit()
        assertTrue(store.getResult("token") is SecureStore.Result.Corrupt)
    }

    @Test
    fun garbageTruncatedAndEmptyEntriesAreCorrupt() {
        preferences.edit()
            .putString("garbage", "%%%")
            .putString("truncated", Base64.encodeToString(byteArrayOf(1, 2, 3), Base64.NO_WRAP))
            .putString("empty", "")
            .commit()
        assertTrue(store.getResult("garbage") is SecureStore.Result.Corrupt)
        assertTrue(store.getResult("truncated") is SecureStore.Result.Corrupt)
        assertTrue(store.getResult("empty") is SecureStore.Result.Corrupt)
    }

    @Test
    fun wrongKeyIsCorrupt() {
        store.put("token", "secret")
        val otherKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val otherStore = SecureStore(context) { otherKey }
        assertTrue(otherStore.getResult("token") is SecureStore.Result.Corrupt)
    }

    @Test
    fun legacyEntryWithoutAadIsReadAndMigrated() {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val legacyBytes = cipher.iv + cipher.doFinal("legacy-secret".toByteArray(StandardCharsets.UTF_8))
        preferences.edit()
            .putString("token", Base64.encodeToString(legacyBytes, Base64.NO_WRAP))
            .commit()

        assertEquals("legacy-secret", store.get("token"))

        val migrated = preferences.getString("token", null)
        preferences.edit().putString("copied", migrated).commit()
        assertEquals("legacy-secret", store.get("token"))
        assertTrue(store.getResult("copied") is SecureStore.Result.Corrupt)
    }
}
