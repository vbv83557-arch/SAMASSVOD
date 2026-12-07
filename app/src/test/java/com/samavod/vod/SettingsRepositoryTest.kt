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
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE)

    @Before fun resetPreferences() {
        prefs.edit().clear().commit()
    }

    @After fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    @Test fun readsBackwardCompatibleDefaults() {
        val settings=SettingsRepository(context).read()
        assertEquals(ThemeMode.DARK,settings.themeMode)
        assertEquals("ar",settings.language)
        assertEquals(1f,settings.textScale,0f)
        assertEquals(1f,settings.iconScale,0f)
        assertEquals(100,settings.pageSize)
        assertTrue(settings.animationsEnabled)
        assertFalse(settings.gridView)
        assertEquals("name",settings.sortOrder)
        assertTrue(settings.showFileSize)
        assertTrue(settings.showFileModified)
    }

    @Test fun legacyDarkPreferenceIsUsedUntilThemeModeIsSelected() {
        prefs.edit().putBoolean(SettingsRepository.KEY_DARK,false).commit()
        assertEquals(ThemeMode.LIGHT,SettingsRepository(context).themeMode())
    }

    @Test fun settingsArePersistedAndNormalized() {
        val repository=SettingsRepository(context)
        repository.setThemeMode(ThemeMode.SYSTEM,systemDark=true)
        repository.setLanguage("EN")
        repository.setTextScale(8f)
        repository.setIconScale(Float.NaN)
        repository.setPageSize(10)
        repository.setSortOrder("not-supported")
        repository.setGridView(true)
        repository.setShowFileSize(false)
        repository.setShowFileModified(false)
        repository.setOperationNotifications(true)
        repository.setAutoBackupAfterFull(true)
        val settings=SettingsRepository(context).read()
        assertEquals(ThemeMode.SYSTEM,settings.themeMode)
        assertEquals("en",settings.language)
        assertEquals(1.3f,settings.textScale,0f)
        assertEquals(1f,settings.iconScale,0f)
        assertEquals(50,settings.pageSize)
        assertEquals("name",settings.sortOrder)
        assertTrue(settings.gridView)
        assertFalse(settings.showFileSize)
        assertFalse(settings.showFileModified)
        assertTrue(settings.operationNotifications)
        assertTrue(settings.autoBackupAfterFull)
        assertTrue(prefs.getBoolean(SettingsRepository.KEY_DARK,false))
    }
}
