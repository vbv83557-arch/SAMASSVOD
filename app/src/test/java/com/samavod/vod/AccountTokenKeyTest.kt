package com.samavod.vod

import android.content.Context
import javax.crypto.KeyGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AccountTokenKeyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private lateinit var db: ScanDatabase
    private lateinit var vault: SecureStore
    private lateinit var repository: AccountRepository

    @Before
    fun setUp() {
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("vault", Context.MODE_PRIVATE).edit().clear().commit()
        db = ScanDatabase(context)
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        vault = SecureStore(context) { key }
        repository = AccountRepository(db, vault)
    }

    @Test
    fun currentKeyHasFullSha256Shape() {
        val key = AccountTokenKey.current("https://example.com")
        assertTrue(key.startsWith("openlist_v2_"))
        assertEquals(64, key.removePrefix("openlist_v2_").length)
    }

    @Test
    fun normalizationIgnoresCaseDefaultPortAndTrailingSlash() {
        assertEquals(
            AccountTokenKey.current("https://example.com/path"),
            AccountTokenKey.current("HTTPS://EXAMPLE.COM:443/path/")
        )
    }

    @Test
    fun pathCaseRemainsSignificant() {
        assertNotEquals(
            AccountTokenKey.current("https://example.com/Aa"),
            AccountTokenKey.current("https://example.com/aa")
        )
    }

    @Test
    fun knownHashCollisionPairGetsDistinctCurrentKeys() {
        val first = "https://example.com/Aa"
        val second = "https://example.com/BB"
        assertEquals(AccountTokenKey.legacy(first), AccountTokenKey.legacy(second))
        assertNotEquals(AccountTokenKey.current(first), AccountTokenKey.current(second))
    }

    @Test
    fun collidingAccountsKeepSeparateTokens() {
        val first = repository.save("First", "https://example.com/Aa", "token-one")
        val second = repository.save("Second", "https://example.com/BB", "token-two")
        assertEquals(AccountTokenKey.current(first.baseUrl), first.tokenKey)
        assertEquals(AccountTokenKey.current(second.baseUrl), second.tokenKey)
        assertEquals("token-one", repository.token(first))
        assertEquals("token-two", repository.token(second))
    }

    @Test
    fun legacyTokenMigratesOnceAndLegacyEntryIsRemoved() {
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Legacy", "FULL", false)
        vault.put(AccountTokenKey.legacy(url), "legacy-token")
        val account = db.accounts().first { it.baseUrl == url }

        assertEquals("legacy-token", repository.token(account))
        assertEquals("legacy-token", vault.get(AccountTokenKey.current(url)))
        assertEquals(SecureStore.Result.Absent, vault.getResult(AccountTokenKey.legacy(url)))
    }

    @Test
    fun legacyLookupPreservesMixedCaseHostHash() {
        val url = "https://ExAmPlE.com"
        assertEquals("openlist_${url.hashCode()}", AccountTokenKey.legacy(url))
    }

    @Test
    fun emptyCurrentDoesNotReviveLegacy() {
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Empty", "FULL", false)
        vault.put(AccountTokenKey.current(url), "")
        vault.put(AccountTokenKey.legacy(url), "old-token")
        val account = db.accounts().first { it.baseUrl == url }
        assertEquals("", repository.token(account))
    }

    @Test
    fun corruptCurrentDoesNotReviveLegacy() {
        val url = "https://example.com"
        db.saveSource(url, "")
        db.setAccount(url, "Corrupt", "FULL", false)
        context.getSharedPreferences("vault", Context.MODE_PRIVATE).edit()
            .putString(AccountTokenKey.current(url), "%%%")
            .commit()
        vault.put(AccountTokenKey.legacy(url), "old-token")
        val account = db.accounts().first { it.baseUrl == url }
        assertEquals("", repository.token(account))
    }

    @Test
    fun saveAndRemoveCleanBothKeys() {
        val url = "https://example.com"
        vault.put(AccountTokenKey.legacy(url), "old-token")
        val account = repository.save("Account", url, "new-token")
        assertEquals(SecureStore.Result.Absent, vault.getResult(AccountTokenKey.legacy(url)))
        assertEquals("new-token", repository.token(account))

        vault.put(AccountTokenKey.legacy(url), "old-token")
        assertTrue(repository.remove(account))
        assertEquals(SecureStore.Result.Absent, vault.getResult(AccountTokenKey.current(url)))
        assertEquals(SecureStore.Result.Absent, vault.getResult(AccountTokenKey.legacy(url)))
    }

    @Test
    fun saveWithHostCaseAndDefaultPortSpellingReturnsCanonicalAccount() {
        val raw = "HTTPS://EXAMPLE.COM:443/"
        vault.put(AccountTokenKey.legacy(raw.trimEnd('/')), "old-token")
        val account = repository.save("Account", raw, "new-token")
        assertEquals("https://example.com", account.baseUrl)
        assertEquals("new-token", repository.token(account))
        assertEquals(SecureStore.Result.Absent, vault.getResult(AccountTokenKey.legacy(raw.trimEnd('/'))))
        // Re-saving under another spelling updates the same account, no twin.
        val again = repository.save("Account", "https://example.com", "newer-token")
        assertEquals(account.id, again.id)
        assertEquals(1, db.accounts().size)
        assertEquals("newer-token", repository.token(again))
        // A non-default port is a different account.
        repository.save("Other", "https://example.com:8443", "other-token")
        assertEquals(2, db.accounts().size)
    }
}
