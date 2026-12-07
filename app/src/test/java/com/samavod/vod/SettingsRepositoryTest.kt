package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsRepositoryTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() {
        prefs.edit().clear().commit()
    }

    @After fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    @Test fun readsBackwardCompatibleDefaults() {
        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals("ar", settings.language)
        assertEquals(1f, settings.textScale, 0f)
        assertEquals(1f, settings.iconScale, 0f)
        assertEquals(100, settings.pageSize)
        assertTrue(settings.animationsEnabled)
        assertFalse(settings.highContrast)
        assertFalse(settings.gridView)
        assertEquals("name", settings.sortOrder)
        assertFalse(settings.sortDescending)
        assertTrue(settings.showFileSize)
        assertTrue(settings.showFileModified)
        assertFalse(settings.operationNotifications)
    }

    @Test fun legacyDarkPreferenceIsUsedUntilThemeModeIsSelected() {
        prefs.edit().putBoolean(SettingsRepository.KEY_DARK, false).commit()
        assertEquals(ThemeMode.LIGHT, SettingsRepository(context).themeMode())
    }

    @Test fun settingsPersistAcrossRepositoryRecreationAndAreNormalized() {
        val repository = SettingsRepository(context)
        repository.setThemeMode(ThemeMode.SYSTEM, systemDark = true)
        repository.setLanguage("EN")
        repository.setTextScale(8f)
        repository.setIconScale(Float.NaN)
        repository.setPageSize(10)
        repository.setAnimationsEnabled(false)
        repository.setHighContrast(true)
        repository.setSortOrder("not-supported")
        repository.setSortDescending(true)
        repository.setGridView(true)
        repository.setShowFileSize(false)
        repository.setShowFileModified(false)
        repository.setOperationNotifications(true)

        // A fresh repository instance models a new Activity reading persisted preferences.
        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals("en", settings.language)
        assertEquals(1.3f, settings.textScale, 0f)
        assertEquals(1f, settings.iconScale, 0f)
        assertEquals(50, settings.pageSize)
        assertFalse(settings.animationsEnabled)
        assertTrue(settings.highContrast)
        assertTrue(settings.gridView)
        assertEquals("name", settings.sortOrder)
        assertTrue(settings.sortDescending)
        assertFalse(settings.showFileSize)
        assertFalse(settings.showFileModified)
        assertTrue(settings.operationNotifications)
        assertTrue(prefs.getBoolean(SettingsRepository.KEY_DARK, false))
    }

    @Test fun invalidPersistedValuesFallBackToSafeDefaults() {
        prefs.edit()
            .putString(SettingsRepository.KEY_THEME_MODE, "unsupported")
            .putBoolean(SettingsRepository.KEY_DARK, false)
            .putString(SettingsRepository.KEY_LANGUAGE, "fr")
            .putFloat(SettingsRepository.KEY_TEXT_SCALE, Float.NaN)
            .putFloat(SettingsRepository.KEY_ICON_SCALE, Float.POSITIVE_INFINITY)
            .putInt(SettingsRepository.KEY_PAGE_SIZE, 500)
            .putString(SettingsRepository.KEY_SORT_ORDER, "unsupported")
            .commit()

        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals("ar", settings.language)
        assertEquals(1f, settings.textScale, 0f)
        assertEquals(1f, settings.iconScale, 0f)
        assertEquals(200, settings.pageSize)
        assertEquals("name", settings.sortOrder)
    }
}
