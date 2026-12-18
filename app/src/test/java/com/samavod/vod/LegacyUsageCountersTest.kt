package com.samavod.vod

import android.content.Context
import android.util.Base64
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LegacyUsageCountersTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val vaultPreferences
        get() = context.getSharedPreferences("vault", Context.MODE_PRIVATE)
    private val counterPreferences
        get() = context.getSharedPreferences("legacy_usage_v1", Context.MODE_PRIVATE)
    private lateinit var key: SecretKey
    private lateinit var store: SecureStore
    private lateinit var counters: LegacyUsageCounters

    @Before
    fun setUp() {
        context.deleteDatabase("samavod.db")
        vaultPreferences.edit().clear().commit()
        counterPreferences.edit().clear().commit()
        key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        store = SecureStore(context) { key }
        counters = LegacyUsageCounters(context)
    }

    @Test
    fun recordIncrementsCountLastSeenAndSnapshotHasAllSeven() {
        assertEquals(LegacyUsageCounters.EVENTS.toSet(), counters.snapshot().keys)
        assertTrue(counters.snapshot().values.all { it == 0L })

        counters.record(LegacyUsageCounters.NO_AAD_READ)
        counters.record(LegacyUsageCounters.NO_AAD_READ)

        assertEquals(2L, counters.snapshot()[LegacyUsageCounters.NO_AAD_READ])
        assertTrue(
            counterPreferences.getLong(
                "last_seen:${LegacyUsageCounters.NO_AAD_READ}", 0L
            ) > 0L
        )
    }

    @Test
    fun legacyNoAadReadCountsOnceAndMigratedReadDoesNot() {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val legacyBytes =
            cipher.iv + cipher.doFinal("legacy-secret".toByteArray(StandardCharsets.UTF_8))
        vaultPreferences.edit()
            .putString("token", Base64.encodeToString(legacyBytes, Base64.NO_WRAP))
            .commit()

        assertEquals("legacy-secret", store.get("token"))
        assertEquals(1L, counters.snapshot()[LegacyUsageCounters.NO_AAD_READ])

        // Second read uses the AAD-bound entry written by migration.
        assertEquals("legacy-secret", store.get("token"))
        assertEquals(1L, counters.snapshot()[LegacyUsageCounters.NO_AAD_READ])
    }

    @Test
    fun legacyTokenMigrationCountsOnce() {
        val db = ScanDatabase(context)
        val repository = AccountRepository(db, store)
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Legacy", "FULL", false)
        store.put(AccountTokenKey.legacy(url), "legacy-token")
        val account = db.accounts().first { it.baseUrl == url }

        assertEquals("legacy-token", repository.token(account))
        assertEquals(1L, counters.snapshot()[LegacyUsageCounters.TOKEN_MIGRATED])
    }

    @Test
    fun corruptCurrentCountsAndStillReturnsEmpty() {
        val db = ScanDatabase(context)
        val repository = AccountRepository(db, store)
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Corrupt", "FULL", false)
        vaultPreferences.edit()
            .putString(AccountTokenKey.current(url), "%%%")
            .commit()
        store.put(AccountTokenKey.legacy(url), "old-token")
        val account = db.accounts().first { it.baseUrl == url }

        assertEquals("", repository.token(account))
        assertEquals(
            1L,
            counters.snapshot()[LegacyUsageCounters.TOKEN_CORRUPT_CURRENT]
        )
    }

    @Test
    fun corruptLegacyCountsAndAbsentLegacyStaysSilent() {
        val db = ScanDatabase(context)
        val repository = AccountRepository(db, store)
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "CorruptLegacy", "FULL", false)
        val account = db.accounts().first { it.baseUrl == url }

        // No current and no legacy entry: normal new account, no count.
        assertEquals("", repository.token(account))
        assertEquals(
            0L,
            counters.snapshot()[LegacyUsageCounters.TOKEN_CORRUPT_LEGACY]
        )

        // Present but unreadable legacy entry: counted, still "".
        vaultPreferences.edit()
            .putString(AccountTokenKey.legacy(url), "%%%")
            .commit()
        assertEquals("", repository.token(account))
        assertEquals(
            1L,
            counters.snapshot()[LegacyUsageCounters.TOKEN_CORRUPT_LEGACY]
        )
        assertEquals(0L, counters.snapshot()[LegacyUsageCounters.TOKEN_MIGRATED])
        assertEquals(
            0L,
            counters.snapshot()[LegacyUsageCounters.TOKEN_CORRUPT_CURRENT]
        )
    }

    @Test
    fun diagnosticTextReadsZerosAndRecordedEvents() {
        val fresh = counters.diagnosticText()
        assertTrue(fresh.startsWith("legacy_usage_v1\n"))
        assertTrue(fresh.contains("${LegacyUsageCounters.NO_AAD_READ}=0 last_seen=never"))
        assertEquals(LegacyUsageCounters.EVENTS.size + 1, fresh.lines().size)

        counters.record(LegacyUsageCounters.NO_AAD_READ)
        val after = counters.diagnosticText()
        assertTrue(after.contains("${LegacyUsageCounters.NO_AAD_READ}=1 last_seen="))
        assertTrue(!after.contains("${LegacyUsageCounters.NO_AAD_READ}=1 last_seen=never"))
        assertTrue(counters.lastSeenSnapshot().getValue(LegacyUsageCounters.NO_AAD_READ) > 0L)
        assertEquals(
            0L,
            counters.lastSeenSnapshot().getValue(LegacyUsageCounters.CLEANUP_FAILED)
        )
    }

    // Write-failure injection without any production seam: put() calls
    // keyProvider() before encrypting, so a provider that succeeds N
    // times then throws fails the write at the exact call. This covers
    // the catch/counter path, not a disk-full commit() failure itself.
    private class FailAfterKeyProvider(
        private val key: SecretKey,
        private val succeedCalls: Int
    ) : () -> SecretKey {
        private var calls = 0
        override fun invoke(): SecretKey {
            calls++
            if (calls > succeedCalls) {
                throw IllegalStateException("injected write failure")
            }
            return key
        }
    }

    @Test
    fun noAadRewriteFailureReturnsValueAndCounts() {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val legacyBytes =
            cipher.iv + cipher.doFinal("legacy-secret".toByteArray(StandardCharsets.UTF_8))
        val seeded = Base64.encodeToString(legacyBytes, Base64.NO_WRAP)
        vaultPreferences.edit().putString("token", seeded).commit()

        // AAD decrypt (1) fails, no-AAD decrypt (2) succeeds, the
        // migration put (3) is the injected failure.
        val failing = SecureStore(context, FailAfterKeyProvider(key, succeedCalls = 2))
        assertEquals("legacy-secret", failing.get("token"))
        assertEquals(1L, counters.snapshot()[LegacyUsageCounters.NO_AAD_READ])
        assertEquals(
            1L,
            counters.snapshot()[LegacyUsageCounters.NO_AAD_REWRITE_FAILED]
        )
        // Entry untouched: still the no-AAD bytes, retry stays possible.
        assertEquals(seeded, vaultPreferences.getString("token", null))
    }

    @Test
    fun tokenMigrateWriteFailureReturnsLegacyAndCounts() {
        val db = ScanDatabase(context)
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Legacy", "FULL", false)
        store.put(AccountTokenKey.legacy(url), "legacy-token")
        val account = db.accounts().first { it.baseUrl == url }

        // Absent current costs no key call; legacy decrypt (1) succeeds,
        // put of current (2) is the injected failure.
        val failing = SecureStore(context, FailAfterKeyProvider(key, succeedCalls = 1))
        val repository = AccountRepository(db, failing)
        assertEquals("legacy-token", repository.token(account))
        assertEquals(
            1L,
            counters.snapshot()[LegacyUsageCounters.TOKEN_MIGRATE_WRITE_FAILED]
        )
        assertEquals(0L, counters.snapshot()[LegacyUsageCounters.TOKEN_MIGRATED])
        // Legacy entry survives for the next attempt; no current written.
        assertTrue(vaultPreferences.contains(AccountTokenKey.legacy(url)))
        assertTrue(!vaultPreferences.contains(AccountTokenKey.current(url)))
    }

    @Test
    fun counterStorageContainsNoSecretOrUrl() {
        val db = ScanDatabase(context)
        val repository = AccountRepository(db, store)
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Legacy", "FULL", false)
        store.put(AccountTokenKey.legacy(url), "legacy-token-value")
        val account = db.accounts().first { it.baseUrl == url }
        assertEquals("legacy-token-value", repository.token(account))

        val stored = counterPreferences.all
        assertTrue(stored.isNotEmpty())
        assertTrue(stored.values.all { it is Long })
        assertTrue(stored.keys.none { it.contains("legacy-token-value") })
        assertTrue(stored.keys.none { it.contains("example.com") })
    }
}
