package com.samavod.vod

import android.content.res.Configuration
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

    @Test fun systemThemeReadsAndroidUiMode() {
        val configuration=Configuration().apply{uiMode=Configuration.UI_MODE_NIGHT_YES}
        assertTrue(SettingsPolicy.isSystemDark(configuration))
        configuration.uiMode=Configuration.UI_MODE_NIGHT_NO
        assertFalse(SettingsPolicy.isSystemDark(configuration))
    }
}
