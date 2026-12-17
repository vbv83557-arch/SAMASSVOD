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
class SettingsReadSingleSnapshotTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() {
        prefs.edit().clear().commit()
    }

    @After fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    @Test fun readReturnsEveryStoredFieldFromOneSnapshot() {
        prefs.edit()
            .putString(SettingsRepository.KEY_THEME_MODE, "light")
            .putBoolean(SettingsRepository.KEY_DARK, true)
            .putString(SettingsRepository.KEY_LANGUAGE, "en")
            .putFloat(SettingsRepository.KEY_TEXT_SCALE, 1.2f)
            .putFloat(SettingsRepository.KEY_ICON_SCALE, 0.9f)
            .putInt(SettingsRepository.KEY_PAGE_SIZE, 150)
            .putBoolean(SettingsRepository.KEY_ANIMATIONS, false)
            .putBoolean(SettingsRepository.KEY_HIGH_CONTRAST, true)
            .putBoolean(SettingsRepository.KEY_GRID_VIEW, true)
            .putString(SettingsRepository.KEY_SORT_ORDER, "date")
            .putBoolean(SettingsRepository.KEY_SORT_DESCENDING, true)
            .putBoolean(SettingsRepository.KEY_SHOW_FILE_SIZE, false)
            .putBoolean(SettingsRepository.KEY_SHOW_FILE_MODIFIED, false)
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATIONS, true)
            .putString(SettingsRepository.KEY_DATE_FORMAT, "iso")
            .putBoolean(SettingsRepository.KEY_FOLDERS_FIRST, false)
            .putBoolean(SettingsRepository.KEY_CACHE_ENABLED, false)
            .putInt(SettingsRepository.KEY_CACHE_TTL_MINUTES, 30)
            .putString(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY, "unmetered_only")
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS, false)
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_COMPLETION, false)
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_FAILURE, false)
            .putLong(SettingsRepository.KEY_SCHEDULED_BACKUP_INTERVAL, SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS)
            .putBoolean(SettingsRepository.KEY_AUTO_BACKUP_AFTER_FULL, true)
            .putBoolean(SettingsRepository.KEY_RECENT_HISTORY_ENABLED, false)
            .putBoolean(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED, false)
            .putBoolean(SettingsRepository.KEY_CONFIRM_BEFORE_DELETE, false)
            .commit()

        val settings = SettingsRepository(context).read()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals("en", settings.language)
        assertEquals(1.2f, settings.textScale, 0f)
        assertEquals(0.9f, settings.iconScale, 0f)
        assertEquals(150, settings.pageSize)
        assertFalse(settings.animationsEnabled)
        assertTrue(settings.highContrast)
        assertTrue(settings.gridView)
        assertEquals("date", settings.sortOrder)
        assertTrue(settings.sortDescending)
        assertFalse(settings.showFileSize)
        assertFalse(settings.showFileModified)
        assertTrue(settings.operationNotifications)
        assertEquals(DateFormatPreference.ISO, settings.dateFormat)
        assertFalse(settings.foldersFirst)
        assertFalse(settings.cacheEnabled)
        assertEquals(30, settings.cacheTtlMinutes)
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, settings.downloadNetworkPolicy)
        assertFalse(settings.operationNotificationProgress)
        assertFalse(settings.operationNotificationCompletion)
        assertFalse(settings.operationNotificationFailure)
        assertEquals(SettingsPolicy.DAILY_BACKUP_INTERVAL_MILLIS, settings.scheduledBackupIntervalMillis)
        assertTrue(settings.autoBackupAfterFullScan)
        assertFalse(settings.recentHistoryEnabled)
        assertFalse(settings.diagnosticLoggingEnabled)
        assertFalse(settings.confirmBeforeDelete)
    }

    @Test fun readFallsBackOnWrongTypesAndUsesLegacyDarkKey() {
        // Wrong-typed stored values must fall back to defaults, not throw,
        // and the theme must still honour the legacy dark key exactly as
        // themeMode() does.
        prefs.edit()
            .putBoolean(SettingsRepository.KEY_DARK, false)
            .putString(SettingsRepository.KEY_ANIMATIONS, "yes")
            .putString(SettingsRepository.KEY_PAGE_SIZE, "many")
            .putInt(SettingsRepository.KEY_LANGUAGE, 7)
            .putString(SettingsRepository.KEY_TEXT_SCALE, "big")
            .putString(SettingsRepository.KEY_SCHEDULED_BACKUP_INTERVAL, "daily")
            .commit()

        val repository = SettingsRepository(context)
        val settings = repository.read()
        assertEquals(repository.themeMode(), settings.themeMode)
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertTrue(settings.animationsEnabled)
        assertEquals(100, settings.pageSize)
        assertEquals("ar", settings.language)
        assertEquals(1f, settings.textScale, 0f)
        assertEquals(0L, settings.scheduledBackupIntervalMillis)
    }
}
