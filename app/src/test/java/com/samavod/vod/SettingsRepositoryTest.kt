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
        assertEquals(DateFormatPreference.SYSTEM, settings.dateFormat)
        assertTrue(settings.foldersFirst)
        assertTrue(settings.cacheEnabled)
        assertEquals(2, settings.cacheTtlMinutes)
        assertEquals(DownloadNetworkPolicy.ANY, settings.downloadNetworkPolicy)
        assertTrue(settings.operationNotificationProgress)
        assertTrue(settings.operationNotificationCompletion)
        assertTrue(settings.operationNotificationFailure)
        assertEquals(0L, settings.scheduledBackupIntervalMillis)
        assertFalse(settings.autoBackupAfterFullScan)
        assertTrue(settings.recentHistoryEnabled)
        assertTrue(settings.diagnosticLoggingEnabled)
        assertTrue(settings.confirmBeforeDelete)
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
        repository.setDateFormat(DateFormatPreference.RELATIVE)
        repository.setFoldersFirst(false)
        repository.setCacheEnabled(false)
        repository.setCacheTtlMinutes(999_999)
        repository.setDownloadNetworkPolicy(DownloadNetworkPolicy.UNMETERED_ONLY)
        repository.setOperationNotificationProgress(false)
        repository.setOperationNotificationCompletion(false)
        repository.setOperationNotificationFailure(false)
        repository.setAutoBackupAfterFullScan(true)
        repository.setRecentHistoryEnabled(false)
        repository.setDiagnosticLoggingEnabled(false)
        repository.setConfirmBeforeDelete(false)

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
        assertEquals(DateFormatPreference.RELATIVE, settings.dateFormat)
        assertFalse(settings.foldersFirst)
        assertFalse(settings.cacheEnabled)
        assertEquals(24*60, settings.cacheTtlMinutes)
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, settings.downloadNetworkPolicy)
        assertFalse(settings.operationNotificationProgress)
        assertFalse(settings.operationNotificationCompletion)
        assertFalse(settings.operationNotificationFailure)
        assertTrue(settings.autoBackupAfterFullScan)
        assertFalse(settings.recentHistoryEnabled)
        assertFalse(settings.diagnosticLoggingEnabled)
        assertFalse(settings.confirmBeforeDelete)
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
            .putString(SettingsRepository.KEY_DATE_FORMAT, "unsupported")
            .putInt(SettingsRepository.KEY_CACHE_TTL_MINUTES, -5)
            .putString(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY, "unsupported")
            .putLong(SettingsRepository.KEY_SCHEDULED_BACKUP_INTERVAL, 123L)
            .commit()

        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals("ar", settings.language)
        assertEquals(1f, settings.textScale, 0f)
        assertEquals(1f, settings.iconScale, 0f)
        assertEquals(200, settings.pageSize)
        assertEquals("name", settings.sortOrder)
        assertEquals(DateFormatPreference.SYSTEM, settings.dateFormat)
        assertEquals(1, settings.cacheTtlMinutes)
        assertEquals(DownloadNetworkPolicy.ANY, settings.downloadNetworkPolicy)
        assertEquals(0L, settings.scheduledBackupIntervalMillis)
    }

    @Test fun wrongTypedPersistedValuesFallBackInsteadOfThrowing() {
        // SharedPreferences typed getters throw ClassCastException for these;
        // the repository must treat corruption as "use the safe default".
        prefs.edit()
            .putInt(SettingsRepository.KEY_THEME_MODE, 3)
            .putString(SettingsRepository.KEY_DARK, "yes")
            .putBoolean(SettingsRepository.KEY_LANGUAGE, true)
            .putString(SettingsRepository.KEY_TEXT_SCALE, "large")
            .putString(SettingsRepository.KEY_PAGE_SIZE, "many")
            .putString(SettingsRepository.KEY_ANIMATIONS, "on")
            .putString(SettingsRepository.KEY_CACHE_TTL_MINUTES, "forever")
            .putString(SettingsRepository.KEY_SCHEDULED_BACKUP_INTERVAL, "daily")
            .commit()

        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals("ar", settings.language)
        assertEquals(1f, settings.textScale, 0f)
        assertEquals(100, settings.pageSize)
        assertTrue(settings.animationsEnabled)
        assertEquals(2, settings.cacheTtlMinutes)
        assertEquals(0L, settings.scheduledBackupIntervalMillis)
    }

    @Test fun numericValuesStoredAsAnotherNumberTypeAreCoerced() {
        prefs.edit()
            .putLong(SettingsRepository.KEY_PAGE_SIZE, 150L)
            .putInt(SettingsRepository.KEY_SCHEDULED_BACKUP_INTERVAL,
                SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS.toInt())
            .commit()
        // The daily interval (86,400,000 ms) fits in an Int, so numeric
        // coercion must recover it exactly rather than disabling it.
        val settings = SettingsRepository(context).read()
        assertEquals(150, settings.pageSize)
        assertEquals(SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS,
            settings.scheduledBackupIntervalMillis)
    }
}
