package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPolicyTest {
    @Test fun legacyThemePreferenceIsPreservedWhenNoModeExists() {
        assertEquals(ThemeMode.DARK,ThemeMode.parse(null,legacyDark=true))
        assertEquals(ThemeMode.LIGHT,ThemeMode.parse(null,legacyDark=false))
    }

    @Test fun explicitThemeModeWinsOverLegacyValue() {
        assertEquals(ThemeMode.SYSTEM,ThemeMode.parse("system",legacyDark=false))
        assertEquals(ThemeMode.LIGHT,ThemeMode.parse("light",legacyDark=true))
        assertEquals(ThemeMode.DARK,ThemeMode.parse("dark",legacyDark=false))
    }

    @Test fun unsupportedThemeValuesFallBackToLegacyPreference() {
        assertEquals(ThemeMode.DARK,ThemeMode.parse("unexpected",legacyDark=true))
        assertEquals(ThemeMode.LIGHT,ThemeMode.parse("unexpected",legacyDark=false))
    }

    @Test fun languageIsRestrictedToSupportedLocales() {
        assertEquals("en",SettingsPolicy.language("EN"))
        assertEquals("ar",SettingsPolicy.language("fr"))
        assertEquals("ar",SettingsPolicy.language(null))
    }

    @Test fun displayScalesAndPageSizeAreBounded() {
        assertEquals(1f,SettingsPolicy.textScale(Float.NaN),0f)
        assertEquals(1.3f,SettingsPolicy.textScale(2f),0f)
        assertEquals(0.8f,SettingsPolicy.iconScale(0.1f),0f)
        assertEquals(50,SettingsPolicy.pageSize(1))
        assertEquals(200,SettingsPolicy.pageSize(500))
    }

    @Test fun fileSortOrderUsesOnlySupportedSortKeys() {
        assertEquals("date",SettingsPolicy.sortOrder("date"))
        assertEquals("name",SettingsPolicy.sortOrder("unknown"))
        assertEquals("name",SettingsPolicy.sortOrder(null))
    }

    @Test fun storedStringsAreTrimmedAndCaseNormalized() {
        assertEquals(ThemeMode.SYSTEM,ThemeMode.parse(" SYSTEM ",legacyDark=false))
        assertEquals("en",SettingsPolicy.language(" EN "))
        assertEquals("date",SettingsPolicy.sortOrder(" DATE "))
    }

    @Test fun dateAndDownloadPoliciesRejectUnsupportedValues() {
        assertEquals(DateFormatPreference.ISO,SettingsPolicy.dateFormat(" ISO "))
        assertEquals(DateFormatPreference.RELATIVE,SettingsPolicy.dateFormat("relative"))
        assertEquals(DateFormatPreference.SYSTEM,SettingsPolicy.dateFormat("dd/MM/yyyy"))
        assertEquals(DateFormatPreference.SYSTEM,SettingsPolicy.dateFormat(null))
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY,
            SettingsPolicy.downloadNetworkPolicy("UNMETERED_ONLY"))
        // Unknown stored values fail closed; only absent/blank/explicit
        // "any" keep the historical unrestricted default.
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY,SettingsPolicy.downloadNetworkPolicy("wifi"))
        assertEquals(DownloadNetworkPolicy.ANY,SettingsPolicy.downloadNetworkPolicy(" any "))
        assertEquals(DownloadNetworkPolicy.ANY,SettingsPolicy.downloadNetworkPolicy(""))
        assertEquals(DownloadNetworkPolicy.ANY,SettingsPolicy.downloadNetworkPolicy(null))
    }

    @Test fun cacheAndBackgroundIntervalsAreBoundedToSupportedValues() {
        assertEquals(1,SettingsPolicy.cacheTtlMinutes(0))
        assertEquals(2,SettingsPolicy.cacheTtlMinutes(2))
        assertEquals(24*60,SettingsPolicy.cacheTtlMinutes(Int.MAX_VALUE))
        assertEquals(60_000L,SettingsPolicy.cacheTtlMillis(Long.MIN_VALUE))
        assertEquals(24L*60*60*1000,SettingsPolicy.cacheTtlMillis(Long.MAX_VALUE))
        assertEquals(0L,SettingsPolicy.scheduledBackupIntervalMillis(123L))
        assertEquals(SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS,
            SettingsPolicy.scheduledBackupIntervalMillis(SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS))
        assertEquals(SettingsPolicy.WEEKLY_BACKUP_INTERVAL_MILLIS,
            SettingsPolicy.scheduledBackupIntervalMillis(SettingsPolicy.WEEKLY_BACKUP_INTERVAL_MILLIS))
    }

    @Test fun operationNotificationCategoriesRespectMasterSwitch() {
        assertFalse(SettingsPolicy.shouldNotifyOperation("Completed",false,true,true,true))
        assertTrue(SettingsPolicy.shouldNotifyOperation("Running",true,true,false,false))
        assertFalse(SettingsPolicy.shouldNotifyOperation("Paused",true,false,true,true))
        assertTrue(SettingsPolicy.shouldNotifyOperation("Completed",true,false,true,false))
        assertTrue(SettingsPolicy.shouldNotifyOperation("Cancelled",true,false,true,false))
        assertFalse(SettingsPolicy.shouldNotifyOperation("Failed",true,true,true,false))
        assertTrue(SettingsPolicy.shouldNotifyOperation("Failed",true,false,false,true))
    }

    @Test fun systemThemeReadsAndroidUiMode() {
        assertTrue(SettingsPolicy.isSystemDark(0x20))
        assertFalse(SettingsPolicy.isSystemDark(0x10))
    }
}
