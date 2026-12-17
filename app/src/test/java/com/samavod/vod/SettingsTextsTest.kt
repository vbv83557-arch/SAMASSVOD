package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTextsTest {
    @Test fun choiceLabelsFollowAppLanguageAndEnum() {
        assertEquals("النظام", SettingsTexts.dateFormatLabel(true, DateFormatPreference.SYSTEM))
        assertEquals("رقمي (2026-12-16)", SettingsTexts.dateFormatLabel(true, DateFormatPreference.ISO))
        assertEquals("Relative (an hour ago)", SettingsTexts.dateFormatLabel(false, DateFormatPreference.RELATIVE))
        assertEquals("أي شبكة", SettingsTexts.downloadNetworkLabel(true, DownloadNetworkPolicy.ANY))
        assertEquals(
            "Wi-Fi & unmetered only",
            SettingsTexts.downloadNetworkLabel(false, DownloadNetworkPolicy.UNMETERED_ONLY)
        )
    }

    @Test fun cacheLifetimePresetsStayInsidePolicyAndUseArabicPlurals() {
        assertTrue(SettingsTexts.cacheLifetimeOptionsMinutes.all {
            it in SettingsPolicy.MIN_CACHE_TTL_MINUTES..SettingsPolicy.MAX_CACHE_TTL_MINUTES
        })
        assertEquals(
            listOf("دقيقتان", "15 دقيقة", "ساعة", "6 ساعات", "24 ساعة"),
            SettingsTexts.cacheLifetimeOptionsMinutes.map { SettingsTexts.cacheLifetimeLabel(true, it) }
        )
        assertEquals(
            listOf("2 minutes", "15 minutes", "1 hour", "6 hours", "24 hours"),
            SettingsTexts.cacheLifetimeOptionsMinutes.map { SettingsTexts.cacheLifetimeLabel(false, it) }
        )
        // Out-of-range values are clamped by policy before wording.
        assertEquals("دقيقة واحدة", SettingsTexts.cacheLifetimeLabel(true, 0))
        assertEquals("24 ساعة", SettingsTexts.cacheLifetimeLabel(true, 99999))
    }

    @Test fun cacheWordingIsUnifiedAndVersionLineIsLocalized() {
        val arabicCache = listOf(
            SettingsTexts.cacheEnabled(true),
            SettingsTexts.cacheSize(true, "1 MB"),
            SettingsTexts.clearCacheDescription(true),
            SettingsTexts.clearCacheButton(true),
            SettingsTexts.clearCacheConfirm(true),
            SettingsTexts.cacheCleared(true)
        )
        assertTrue(arabicCache.all { it.contains("ذاكرة التخزين المؤقت") })
        assertFalse(arabicCache.any { it.contains("Cache") })
        assertEquals("الإصدار 3.3  •  البناء 42", SettingsTexts.versionLine(true, "3.3", 42))
        assertEquals("Version 3.3  •  Build 42", SettingsTexts.versionLine(false, "3.3", 42))
    }

    @Test fun privacyAndNotificationWordingExistsInBothLanguages() {
        assertEquals("حفظ سجل آخر الملفات", SettingsTexts.recentHistory(true))
        assertEquals("Diagnostic logs", SettingsTexts.diagnosticLogs(false))
        assertTrue(SettingsTexts.confirmBeforeDeleteOffWarning(true).contains("لا يمكن التراجع"))
        assertTrue(SettingsTexts.confirmBeforeDeleteOffWarning(false).contains("cannot be undone"))
        assertTrue(SettingsTexts.confirmBeforeDeleteDescription(true).contains("دائمًا"))
        assertTrue(SettingsTexts.confirmBeforeDeleteDescription(false).contains("always ask"))
        assertEquals("إشعار عند الفشل", SettingsTexts.notificationFailure(true))
        assertEquals(
            "Enable operation notifications first to adjust these options.",
            SettingsTexts.notificationsMasterOffHint(false)
        )
    }
}
