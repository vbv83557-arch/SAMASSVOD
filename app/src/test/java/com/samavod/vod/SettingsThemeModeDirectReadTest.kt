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
class SettingsThemeModeDirectReadTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun defaultsAndLegacyFlagMatchFullRead() {
        val repository = SettingsRepository(context)
        assertEquals(ThemeMode.DARK, repository.themeMode())
        assertTrue(repository.isDarkTheme(context))
        prefs.edit().putBoolean(SettingsRepository.KEY_DARK, false).commit()
        assertEquals(ThemeMode.LIGHT, repository.themeMode())
        assertFalse(repository.isDarkTheme(context))
        assertEquals(repository.themeMode(), repository.read().themeMode)
    }

    @Test fun storedModesAndDirectWritesAreReflected() {
        val repository = SettingsRepository(context)
        repository.setThemeMode(ThemeMode.LIGHT, systemDark = true)
        assertEquals(ThemeMode.LIGHT, repository.themeMode())
        // A restore writes prefs directly, bypassing setThemeMode; the direct
        // read must reflect it immediately (no caching).
        prefs.edit().putString(SettingsRepository.KEY_THEME_MODE, "dark").commit()
        assertEquals(ThemeMode.DARK, repository.themeMode())
        prefs.edit().putString(SettingsRepository.KEY_THEME_MODE, " SYSTEM ").commit()
        assertEquals(ThemeMode.SYSTEM, repository.themeMode())
    }

    @Test fun wrongTypedValuesKeepReadFallbacks() {
        prefs.edit()
            .putInt(SettingsRepository.KEY_THEME_MODE, 7)
            .putString(SettingsRepository.KEY_DARK, "no")
            .commit()
        val repository = SettingsRepository(context)
        // Non-String mode parses as absent; non-Boolean legacy flag defaults
        // to dark, exactly as the old `as?` checks in read() behaved.
        assertEquals(ThemeMode.DARK, repository.themeMode())
        assertEquals(repository.themeMode(), repository.read().themeMode)
        prefs.edit()
            .putString(SettingsRepository.KEY_THEME_MODE, "unknown")
            .putBoolean(SettingsRepository.KEY_DARK, false)
            .commit()
        assertEquals(ThemeMode.LIGHT, repository.themeMode())
    }
}
