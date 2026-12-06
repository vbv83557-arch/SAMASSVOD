package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterCatalogTest {
    @Test
    fun catalogCoversRequiredHelpCenterTopics() {
        val ids = HelpCenterCatalog.guides.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf(
            "intro", "account", "connect", "browse", "download", "operations",
            "duplicates", "offline", "backup", "restore", "accounts", "rules",
            "connection-issues", "faq"
        )))
    }

    @Test
    fun everyGuideHasArabicAndEnglishTitlesPurposesAndNumberedSteps() {
        HelpCenterCatalog.guides.forEach { guide ->
            assertFalse(guide.titleAr.isBlank())
            assertFalse(guide.titleEn.isBlank())
            assertFalse(guide.purposeAr.isBlank())
            assertFalse(guide.purposeEn.isBlank())
            assertTrue(guide.stepsAr.isNotEmpty())
            assertTrue(guide.stepsEn.isNotEmpty())
            assertEquals(guide.stepsAr.size, guide.stepsEn.size)
        }
    }

    @Test
    fun searchFindsArabicAndEnglishContentAcrossGuideFields() {
        assertTrue(HelpCenterCatalog.search("النسخ الاحتياطي").any { it.id == "backup" })
        assertTrue(HelpCenterCatalog.search("download").any { it.id == "download" })
        assertTrue(HelpCenterCatalog.search("expired session").any { it.id == "connection-issues" })
    }

    @Test
    fun emptyAndWhitespaceSearchReturnAllGuidesAndUnknownSearchReturnsNone() {
        assertEquals(HelpCenterCatalog.guides.size, HelpCenterCatalog.search("").size)
        assertEquals(HelpCenterCatalog.guides.size, HelpCenterCatalog.search("   ").size)
        assertTrue(HelpCenterCatalog.search("no-such-topic-123").isEmpty())
    }

    @Test
    fun catalogHasAnExplicitUpdateVersion() {
        assertTrue(HelpCenterCatalog.VERSION.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
