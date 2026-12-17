package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Guards account(url): the same profile accounts() would list, or null. */
@RunWith(RobolectricTestRunner::class)
class ScanDatabaseAccountByUrlTest {
    @Test fun singleLookupMatchesFullListMapping() {
        val database = ScanDatabase(RuntimeEnvironment.getApplication())
        val completedUrl = "https://account-by-url-completed.example"
        val plainUrl = "https://account-by-url-plain.example"
        database.saveSource(completedUrl, "")
        database.setAccount(completedUrl, "SAMA SA 60", "TEMP", false)
        database.saveSource(plainUrl, "")
        database.setAccount(plainUrl, "Plain account", "TEMP", true)
        database.activateAccount(plainUrl)

        val listed = database.accounts()
        assertEquals(listed.first { it.baseUrl == completedUrl }, database.account(completedUrl))
        assertEquals(listed.first { it.baseUrl == plainUrl }, database.account(plainUrl))

        // Completed naming still forces FULL tier and protection, exactly
        // as the full-list mapping did; the plain row keeps its stored
        // tier, protection flag and active flag.
        val completed = database.account(completedUrl)!!
        assertEquals("FULL", completed.tier)
        assertTrue(completed.protected)
        assertFalse(completed.active)
        val plain = database.account(plainUrl)!!
        assertEquals("TEMP", plain.tier)
        assertTrue(plain.protected)
        assertTrue(plain.active)
        database.close()
    }

    @Test fun unknownUrlResolvesToNull() {
        val database = ScanDatabase(RuntimeEnvironment.getApplication())
        assertNull(database.account("https://account-by-url-missing.example"))
        database.close()
    }
}
