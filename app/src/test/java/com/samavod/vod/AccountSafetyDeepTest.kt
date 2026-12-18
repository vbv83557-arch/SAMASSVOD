package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 18: naming-rule edges of [AccountSafety].
 *
 * AccountSafetyTest pins the plain spellings, but these patterns are the
 * only thing standing between a completed (archival) account and every
 * destructive workflow, and they are regular expressions over free-text
 * names. What counts as whitespace, which digits count, and what a line
 * break does to the match therefore decide whether an account is protected
 * at all. These tests pin those edges exactly as the patterns behave.
 */
class AccountSafetyDeepTest {
    private fun account(name: String, protected: Boolean = false) =
        AccountProfile(1L, name, "http://example.test", "openlist_1", "FULL", protected, false)

    @Test
    fun anyAsciiWhitespaceSeparatesTheCompletedMarker() {
        assertTrue(AccountSafety.isCompleted("SAMA\tSA\t09"))
        assertTrue(AccountSafety.isCompleted("SAMA\nSA 09"))
        assertTrue(AccountSafety.isCompleted("SAMA SA\n09"))
        assertTrue(AccountSafety.isCompleted("SAMA\u000BSA\u000C09"))
    }

    @Test
    fun nonBreakingSpaceIsNotASeparator() {
        // Java's \s is ASCII-only, so a name pasted with NBSP separators is
        // not recognised as completed and gets no naming-rule protection.
        assertFalse(AccountSafety.isCompleted("SAMA\u00A0SA 09"))
        assertFalse(AccountSafety.isCompleted("SAMA SA\u00A009"))
        assertFalse(AccountSafety.isProtected(account("SAMA\u00A0SA 09")))
    }

    @Test
    fun aLineBreakAroundTheMarkerStillDetectsIt() {
        // A completed marker on its own line of a multi-line name counts
        // exactly like the same name on one line, so the account is
        // protected either way.
        assertTrue(AccountSafety.isCompleted("backup SAMA SA 09"))
        assertTrue(AccountSafety.isCompleted("backup\nSAMA SA 09"))
        assertTrue(AccountSafety.isCompleted("SAMA SA 09\nbackup"))
        assertTrue(AccountSafety.isProtected(account("backup\nSAMA SA 09")))
        assertEquals("FULL", AccountSafety.tierFor("backup\nSAMA SA 09", "TEMP"))
        // Completed still wins over temporary across lines, and NBSP
        // still does not complete the marker on any line.
        assertEquals("FULL", AccountSafety.tierFor("SAMASA9\nSAMA SA 09", "TEMP"))
        assertEquals("FULL", AccountSafety.tierFor("SAMA SA 09\nSAMASA9", "TEMP"))
        assertFalse(AccountSafety.isCompleted("backup\nSAMA\u00A0SA 09"))
    }

    @Test
    fun surroundingTextOnTheSameLineStillCounts() {
        assertTrue(AccountSafety.isCompleted("XSAMA SA 09"))
        assertTrue(AccountSafety.isCompleted("SAMA SA 09x"))
        assertTrue(AccountSafety.isCompleted("SAMA SA 09.5"))
        assertTrue(AccountSafety.isTemporary("xSAMASA9y"))
    }

    @Test
    fun onlyAsciiDigitsCompleteTheMarker() {
        // Arabic-Indic digits are not \d, so the marker stays incomplete.
        assertFalse(AccountSafety.isCompleted("SAMA SA \u0660\u0669"))
        assertFalse(AccountSafety.isTemporary("SAMASA\u0669"))
        assertFalse(AccountSafety.isCompleted("SAMA SA +09"))
        assertFalse(AccountSafety.isCompleted("SAMA SA -09"))
    }

    @Test
    fun temporaryMarkerNeedsDigitsImmediatelyAfterTheName() {
        assertTrue(AccountSafety.isTemporary("SAMASA09"))
        assertFalse(AccountSafety.isTemporary("SAMASA 9"))
        assertFalse(AccountSafety.isTemporary("SAMA SA9"))
        assertFalse(AccountSafety.isTemporary("SAMASA"))
        // A trailing line break is trimmed away before matching, and a
        // temporary marker on its own line counts like the completed one.
        assertTrue(AccountSafety.isTemporary("SAMASA9\n"))
        assertTrue(AccountSafety.isTemporary("backup\nSAMASA9"))
        assertTrue(AccountSafety.isTemporary("SAMASA9\nbackup"))
    }

    @Test
    fun completedWinsOverTemporaryWhereverEachAppears() {
        val both = "SAMA SA 09 SAMASA9"
        assertTrue(AccountSafety.isCompleted(both))
        assertTrue(AccountSafety.isTemporary(both))
        assertEquals("FULL", AccountSafety.tierFor(both, "TEMP"))
        assertEquals("FULL", AccountSafety.tierFor("SAMASA9 SAMA SA 09", "TEMP"))
        assertTrue(AccountSafety.isProtected(account(both)))
    }

    @Test
    fun protectionAndFallbackAreExact() {
        assertFalse(
            "a temporary account is not protected by its name alone",
            AccountSafety.isProtected(account("SAMASA9"))
        )
        assertTrue(
            "the stored flag protects even an unmarked or blank name",
            AccountSafety.isProtected(account("", protected = true))
        )
        assertFalse(AccountSafety.isProtected(account("   ")))
        assertEquals(
            "an ordinary name keeps the fallback verbatim, even blank or lowercase",
            "",
            AccountSafety.tierFor("Personal", "")
        )
        assertEquals("full", AccountSafety.tierFor("Personal", "full"))
    }
}
