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
            "connection-issues", "faq", "dashboard", "upload-manage", "scan",
            "movies", "analytics", "compare", "favorites", "settings"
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
    fun everyGuideIsFullyBilingualWithPairedWarnings() {
        val ids = HelpCenterCatalog.guides.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        HelpCenterCatalog.guides.forEach { guide ->
            assertFalse(guide.whenAr.isBlank()); assertFalse(guide.whenEn.isBlank())
            assertFalse(guide.exampleAr.isBlank()); assertFalse(guide.exampleEn.isBlank())
            assertEquals(guide.warningAr.isBlank(), guide.warningEn.isBlank())
            assertTrue(guide.titleAr.any { it in '\u0600'..'\u06FF' })
            assertTrue(guide.titleEn.any { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }

    @Test
    fun relatedGuidesAndIconsResolveForEveryGuide() {
        HelpCenterCatalog.guides.forEach { guide ->
            assertTrue(HelpCenterCatalog.related(guide).isNotEmpty())
            assertFalse(HelpCenterCatalog.icon(guide).isBlank())
        }
    }

    @Test
    fun searchFindsNewCoverageTopicsInBothLanguages() {
        assertTrue(HelpCenterCatalog.search("الأفلام").any { it.id == "movies" })
        assertTrue(HelpCenterCatalog.search("settings").any { it.id == "settings" })
        assertTrue(HelpCenterCatalog.search("مقارنة").any { it.id == "compare" })
        assertTrue(HelpCenterCatalog.search("favorites").any { it.id == "favorites" })
    }

    @Test
    fun catalogHasAnExplicitUpdateVersion() {
        assertTrue(HelpCenterCatalog.VERSION.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
