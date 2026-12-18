package com.samavod.vod

import android.content.Context
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Item 15, gap 3 (permissions/accounts): the account add/edit/remove flows
 * behind the dialogs, exercised on the JVM. The system permission dialog
 * itself and any live sign-in stay NOT_RUN on a device.
 */
@RunWith(RobolectricTestRunner::class)
class AccountRepositoryTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val vaultPreferences
        get() = context.getSharedPreferences("vault", Context.MODE_PRIVATE)
    private lateinit var key: SecretKey
    private lateinit var database: ScanDatabase
    private lateinit var vault: SecureStore
    private lateinit var repository: AccountRepository
    private val usedUrls = mutableListOf<String>()

    @Before
    fun setUp() {
        vaultPreferences.edit().clear().commit()
        key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        database = ScanDatabase(context)
        vault = SecureStore(context) { key }
        repository = AccountRepository(database, vault)
    }

    @After
    fun tearDown() {
        usedUrls.forEach { runCatching { database.removeAccount(it) } }
        database.close()
    }

    private fun url(host: String): String =
        "https://$host.example".also { usedUrls += it }

    @Test
    fun saveCanonicalisesSpellingAndRoundTripsTheStoredValue() {
        val canonical = url("repo-canonical")
        // A legacy entry under the raw spelling must not survive the save.
        vault.put(AccountTokenKey.legacy("https://REPO-CANONICAL.example:443/"), "old-value")

        val saved = repository.save(
            name = "  Repo Canonical  ",
            url = " https://REPO-CANONICAL.example:443/ ",
            token = "value-1"
        )

        assertEquals(canonical, saved.baseUrl)
        assertEquals("Repo Canonical", saved.name)
        assertEquals(1, repository.all().count { it.baseUrl == canonical })
        assertEquals("value-1", repository.token(saved))
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.legacy("https://REPO-CANONICAL.example:443/"))
        )
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.legacy(canonical))
        )
    }

    @Test
    fun saveRejectsBlankNameAndInsecureUrlWithoutStoringAnything() {
        val blankNameUrl = url("repo-blank-name")
        try {
            repository.save(name = "   ", url = blankNameUrl, token = "value-2")
            fail("blank account name must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
        assertNull(database.account(blankNameUrl))
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.current(blankNameUrl))
        )

        try {
            repository.save(
                name = "Insecure",
                url = "http://repo-insecure.example",
                token = "value-3"
            )
            fail("cleartext non-loopback account URL must be rejected")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
        assertNull(database.account("http://repo-insecure.example"))
    }

    @Test
    fun completedAndTemporaryNamesForceTierAndProtectionOnSave() {
        val completed = repository.save(
            name = "SAMA SA 61",
            url = url("repo-completed"),
            token = "value-4",
            tier = "TEMP",
            protected = false
        )
        assertEquals("FULL", completed.tier)
        assertTrue(completed.protected)

        val temporary = repository.save(
            name = "SAMASA61",
            url = url("repo-temporary"),
            token = "value-5",
            tier = "FULL",
            protected = false
        )
        assertEquals("TEMP", temporary.tier)
        assertFalse(temporary.protected)
    }

    @Test
    fun editingTheActiveAccountKeepsItActiveAndReplacesTheStoredValue() {
        val accountUrl = url("repo-edit-active")
        val saved = repository.save("Before edit", accountUrl, "value-6")
        repository.activate(saved)
        assertTrue(database.account(accountUrl)!!.active)

        val edited = repository.save("After edit", accountUrl, "value-7")

        assertEquals("After edit", edited.name)
        assertTrue(edited.active)
        assertEquals(1, repository.all().count { it.baseUrl == accountUrl })
        assertEquals("value-7", repository.token(edited))
    }

    @Test
    fun legacyStoredValueMigratesToTheCurrentKeyOnFirstRead() {
        val accountUrl = url("repo-legacy-migrate")
        val saved = repository.save("Legacy migrate", accountUrl, "value-8")
        vault.remove(AccountTokenKey.current(accountUrl))
        vault.put(AccountTokenKey.legacy(accountUrl), "legacy-value")

        assertEquals("legacy-value", repository.token(saved))
        assertEquals(
            SecureStore.Result.Value("legacy-value"),
            vault.getResult(AccountTokenKey.current(accountUrl))
        )
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.legacy(accountUrl))
        )
    }

    @Test
    fun corruptCurrentEntryReadsEmptyAndNeverFallsBackToLegacy() {
        val accountUrl = url("repo-corrupt-current")
        val saved = repository.save("Corrupt current", accountUrl, "value-9")
        vault.put(AccountTokenKey.legacy(accountUrl), "legacy-value")
        vaultPreferences.edit()
            .putString(AccountTokenKey.current(accountUrl), "not-base64!")
            .commit()

        assertEquals("", repository.token(saved))
        // The legacy entry is left untouched for diagnosis, not consumed.
        assertEquals(
            SecureStore.Result.Value("legacy-value"),
            vault.getResult(AccountTokenKey.legacy(accountUrl))
        )
    }

    @Test
    fun removeDeletesAccountAndBothStoredKeysAndIsIdempotent() {
        val accountUrl = url("repo-remove")
        val saved = repository.save("Remove me", accountUrl, "value-10")
        vault.put(AccountTokenKey.legacy(accountUrl), "legacy-value")

        assertTrue(repository.remove(saved))
        assertNull(database.account(accountUrl))
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.current(accountUrl))
        )
        assertEquals(
            SecureStore.Result.Absent,
            vault.getResult(AccountTokenKey.legacy(accountUrl))
        )

        assertFalse(repository.remove(saved))
    }
}
