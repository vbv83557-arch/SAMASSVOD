package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountSafetyTest {
    private fun account(name: String, protected: Boolean = false) =
        AccountProfile(1L, name, "http://example.test", "openlist_1", "FULL", protected, false)

    @Test fun completedNamesAreDetected() {
        assertTrue(AccountSafety.isCompleted("SAMA SA 09"))
        assertTrue(AccountSafety.isCompleted("sama sa 10"))
        assertTrue(AccountSafety.isCompleted("  SAMA   SA   7 backup "))
    }

    @Test fun nonCompletedNamesAreNotDetected() {
        assertFalse(AccountSafety.isCompleted("SAMASA34"))
        assertFalse(AccountSafety.isCompleted("SAMA SA"))
        assertFalse(AccountSafety.isCompleted(""))
        assertFalse(AccountSafety.isCompleted("Personal"))
    }

    @Test fun temporaryNamesAreDetected() {
        assertTrue(AccountSafety.isTemporary("SAMASA34"))
        assertTrue(AccountSafety.isTemporary("samasa5"))
        assertFalse(AccountSafety.isTemporary("SAMA SA 09"))
        assertFalse(AccountSafety.isTemporary("Personal"))
    }

    @Test fun tierFollowsNamingRules() {
        assertEquals("FULL", AccountSafety.tierFor("SAMA SA 09", "TEMP"))
        assertEquals("TEMP", AccountSafety.tierFor("SAMASA34", "FULL"))
        assertEquals("FULL", AccountSafety.tierFor("Other", "FULL"))
        assertEquals("TEMP", AccountSafety.tierFor("Other", "TEMP"))
    }

    @Test fun completedAccountsAreAlwaysProtected() {
        assertTrue(AccountSafety.isProtected(account("SAMA SA 01")))
        assertTrue(AccountSafety.isProtected(account("Other", protected = true)))
        assertFalse(AccountSafety.isProtected(account("Other")))
    }
}
