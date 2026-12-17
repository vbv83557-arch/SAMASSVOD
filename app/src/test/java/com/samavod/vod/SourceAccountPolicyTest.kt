package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SourceAccountPolicyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun rawSource(
        db: ScanDatabase, url: String, name: String, tier: String,
        protected: Int, active: Int
    ) {
        db.writableDatabase.insert("sources", null, ContentValues().apply {
            put("url", url); put("token", ""); put("path", "/")
            put("synced", 0); put("account_name", name); put("tier", tier)
            put("protected", protected); put("active", active)
        })
    }

    @Test
    fun resavingExistingAccountKeepsIdProtectionAndActive() {
        val db = ScanDatabase(context); database = db
        db.saveSource("https://example.com", "")
        db.setAccount("https://example.com", "Main", "FULL", true)
        db.activateAccount("https://example.com")
        val before = db.accounts().single()
        // Editing the account re-saves the source with another spelling.
        db.saveSource(" https://example.com/ ", "", "/Movies/")
        val after = db.accounts().single()
        assertEquals(before.id, after.id)
        assertTrue(after.protected)
        assertTrue(after.active)
        assertEquals("Main", after.name)
    }

    @Test
    fun storedSpellingsCollapseAndTierAndNameHeal() {
        val db = ScanDatabase(context); database = db
        rawSource(db, " https://example.com/ ", "  ", " temp ", 0, 0)
        rawSource(db, "https://example.com", "Temp Box", "TEMP", 1, 1)
        rawSource(db, "not-a-url", "Junk", "FULL", 0, 0)
        val accounts = db.accounts()
        assertEquals(1, accounts.size)
        assertEquals("https://example.com", accounts.single().baseUrl)
        assertEquals("TEMP", accounts.single().tier)
        assertTrue(accounts.single().protected)
        assertTrue(accounts.single().active)
        assertEquals(listOf("https://example.com" to ""), db.sources())
    }

    @Test
    fun activateWithPaddedSpellingAndUnknownKeepsActive() {
        val db = ScanDatabase(context); database = db
        db.saveSource("https://a.example.com", "")
        db.saveSource("https://b.example.com", "")
        db.activateAccount(" https://b.example.com/ ")
        assertEquals(
            "https://b.example.com",
            db.accounts().single { it.active }.baseUrl
        )
        // Activating a missing account must not clear the current one.
        db.activateAccount("https://missing.example.com")
        assertEquals(
            "https://b.example.com",
            db.accounts().single { it.active }.baseUrl
        )
        assertTrue(db.removeAccount(" https://a.example.com/ "))
        assertFalse(db.removeAccount("https://a.example.com"))
    }

    @Test
    fun hostCaseAndDefaultPortSpellingIsSameAccount() {
        val db = ScanDatabase(context); database = db
        db.saveSource("https://example.com", "")
        db.setAccount("https://example.com", "Main", "FULL", true)
        db.activateAccount("https://example.com")
        val before = db.accounts().single()
        // Re-adding under another spelling must not twin the source
        // row or split the active flag (favorites/inventory already
        // recognised this spelling as the same account).
        db.saveSource("https://Example.COM:443/", "")
        val after = db.accounts().single()
        assertEquals(before.id, after.id)
        assertEquals("https://example.com", after.baseUrl)
        assertTrue(after.protected)
        assertTrue(after.active)
        assertEquals("Main", after.name)
        // set/activate/remove reach the row from either spelling.
        db.setAccount("HTTPS://EXAMPLE.com:443", "Renamed", "FULL", true)
        assertEquals("Renamed", db.accounts().single().name)
        db.activateAccount("https://example.com:443/")
        assertTrue(db.accounts().single().active)
        assertTrue(db.removeAccount("https://EXAMPLE.COM/"))
        assertTrue(db.accounts().isEmpty())
        // A non-default port stays a different account.
        db.saveSource("https://example.com:8443", "")
        db.saveSource("https://example.com", "")
        assertEquals(2, db.accounts().size)
    }

    @Test
    fun policyCanonicalForms() {
        assertEquals("https://example.com", SourceAccountPolicy.canonicalUrl(" https://example.com/// "))
        assertEquals("https://example.com", SourceAccountPolicy.canonicalUrl("HTTPS://Example.COM:443/"))
        assertEquals("http://example.com", SourceAccountPolicy.canonicalUrl("http://EXAMPLE.com:80/"))
        assertEquals("https://example.com:8443/base", SourceAccountPolicy.canonicalUrl("https://EXAMPLE.com:8443/base/"))
        assertFalse(SourceAccountPolicy.isValidUrl("example.com"))
        assertFalse(SourceAccountPolicy.isValidUrl("https://exa mple.com"))
        assertEquals("example.com", SourceAccountPolicy.canonicalName(" ", "https://example.com/x"))
        assertEquals("FULL", SourceAccountPolicy.canonicalTier("Box", "weird"))
        assertEquals("TEMP", SourceAccountPolicy.canonicalTier("Box", " temp "))
        assertEquals("/", SourceAccountPolicy.canonicalPath(" "))
        assertEquals("/Movies", SourceAccountPolicy.canonicalPath("//Movies//"))
    }
}
