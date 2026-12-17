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
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, settings.downloadNetworkPolicy)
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

    @Test fun backupAndRetentionSettingsPersistAcrossRepositoryRecreation() {
        val repository = SettingsRepository(context)
        repository.setAutoBackupAfterFullScan(true)
        repository.setCacheTtlMinutes(30)

        val reread = SettingsRepository(context).read()
        assertTrue(reread.autoBackupAfterFullScan)
        assertEquals(30, reread.cacheTtlMinutes)

        // Switching automatic backup back off is the safety-relevant
        // direction: it must be the value a fresh reader observes.
        repository.setAutoBackupAfterFullScan(false)
        assertFalse(SettingsRepository(context).read().autoBackupAfterFullScan)
    }

    @Test fun gridViewReaderIsFreshAndTypeSafe() {
        val repository = SettingsRepository(context)
        assertFalse(repository.gridView())
        repository.setGridView(true)
        assertTrue(repository.gridView())
        prefs.edit().putString(SettingsRepository.KEY_GRID_VIEW, "yes").commit()
        assertFalse(repository.gridView())
    }

    @Test fun corruptNotificationSubTogglesFailClosedWhileAbsentKeysKeepDefaults() {
        // Absent keys keep the historical all-on sub-toggle defaults.
        val absent = SettingsRepository(context).read()
        assertTrue(absent.operationNotificationProgress)
        assertTrue(absent.operationNotificationCompletion)
        assertTrue(absent.operationNotificationFailure)

        prefs.edit()
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATIONS, true)
            .putString(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS, "off")
            .putInt(SettingsRepository.KEY_OPERATION_NOTIFICATION_COMPLETION, 0)
            .putString(SettingsRepository.KEY_OPERATION_NOTIFICATION_FAILURE, "no")
            .commit()
        val corrupt = SettingsRepository(context).read()
        assertTrue(corrupt.operationNotifications)
        assertFalse("corrupt progress toggle must not re-enable notifications",
            corrupt.operationNotificationProgress)
        assertFalse(corrupt.operationNotificationCompletion)
        assertFalse(corrupt.operationNotificationFailure)
        assertFalse(OperationNotifications.shouldNotify(context, "Failed"))
        assertFalse(OperationNotifications.shouldNotify(context, "Completed"))
        assertFalse(OperationNotifications.shouldNotify(context, "Running"))

        // Correctly stored values are still honoured exactly.
        prefs.edit()
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS, false)
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_COMPLETION, true)
            .putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_FAILURE, false)
            .commit()
        val stored = SettingsRepository(context).read()
        assertFalse(stored.operationNotificationProgress)
        assertTrue(stored.operationNotificationCompletion)
        assertFalse(stored.operationNotificationFailure)
    }

    @Test fun privacyAndSafetyTogglesPersistAcrossRepositoryRecreation() {
        val repository = SettingsRepository(context)
        repository.setRecentHistoryEnabled(false)
        repository.setDiagnosticLoggingEnabled(false)
        repository.setConfirmBeforeDelete(false)
        val reread = SettingsRepository(context)
        assertFalse(reread.recentHistoryEnabled())
        assertFalse(reread.diagnosticLoggingEnabled())
        assertFalse(reread.confirmBeforeDelete())
        repository.setRecentHistoryEnabled(true)
        repository.setDiagnosticLoggingEnabled(true)
        repository.setConfirmBeforeDelete(true)
        assertTrue(SettingsRepository(context).recentHistoryEnabled())
        assertTrue(SettingsRepository(context).diagnosticLoggingEnabled())
        assertTrue(SettingsRepository(context).confirmBeforeDelete())
    }

    @Test fun corruptPrivacyValuesFailClosedWhileAbsentKeysKeepDefaults() {
        // Absent keys keep the historical defaults.
        val absent = SettingsRepository(context)
        assertTrue(absent.recentHistoryEnabled())
        assertTrue(absent.diagnosticLoggingEnabled())
        assertTrue(absent.confirmBeforeDelete())

        // Present but wrong-typed values must not re-enable recording.
        prefs.edit()
            .putString(SettingsRepository.KEY_RECENT_HISTORY_ENABLED, "off")
            .putInt(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED, 0)
            .putString(SettingsRepository.KEY_CONFIRM_BEFORE_DELETE, "no")
            .commit()
        val corrupt = SettingsRepository(context)
        assertFalse(corrupt.recentHistoryEnabled())
        assertFalse(corrupt.diagnosticLoggingEnabled())
        assertTrue(corrupt.confirmBeforeDelete())
        val read = corrupt.read()
        assertFalse(read.recentHistoryEnabled)
        assertFalse(read.diagnosticLoggingEnabled)
        assertTrue(read.confirmBeforeDelete)

        // Correctly typed values are honoured exactly.
        corrupt.setRecentHistoryEnabled(true)
        corrupt.setDiagnosticLoggingEnabled(true)
        corrupt.setConfirmBeforeDelete(false)
        assertTrue(corrupt.recentHistoryEnabled())
        assertTrue(corrupt.diagnosticLoggingEnabled())
        assertFalse(corrupt.confirmBeforeDelete())
    }

    @Test fun corruptCacheAndDownloadNetworkValuesFailClosed() {
        // Absent keys keep the historical defaults.
        val absent = SettingsRepository(context)
        assertTrue(absent.cacheEnabled())
        assertEquals(DownloadNetworkPolicy.ANY, absent.read().downloadNetworkPolicy)

        // Present but wrong-typed values must not re-enable cache writes
        // or metered downloads.
        prefs.edit()
            .putString(SettingsRepository.KEY_CACHE_ENABLED, "yes")
            .putInt(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY, 0)
            .commit()
        val corrupt = SettingsRepository(context)
        assertFalse(corrupt.cacheEnabled())
        val read = corrupt.read()
        assertFalse(read.cacheEnabled)
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, read.downloadNetworkPolicy)

        // Correctly typed values are still respected exactly.
        prefs.edit()
            .putBoolean(SettingsRepository.KEY_CACHE_ENABLED, true)
            .putString(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY, "any")
            .commit()
        val valid = SettingsRepository(context)
        assertTrue(valid.cacheEnabled())
        assertEquals(DownloadNetworkPolicy.ANY, valid.read().downloadNetworkPolicy)
    }

    @Test fun safetyRelevantTogglesPersistAcrossRepositoryRecreation() {
        val repository = SettingsRepository(context)
        repository.setOperationNotifications(true)
        repository.setCacheEnabled(false)
        repository.setDownloadNetworkPolicy(DownloadNetworkPolicy.UNMETERED_ONLY)
        repository.setOperationNotificationProgress(false)
        repository.setOperationNotificationCompletion(false)
        repository.setOperationNotificationFailure(false)

        val reread = SettingsRepository(context).read()
        assertTrue(reread.operationNotifications)
        assertFalse(reread.cacheEnabled)
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, reread.downloadNetworkPolicy)
        assertFalse(reread.operationNotificationProgress)
        assertFalse(reread.operationNotificationCompletion)
        assertFalse(reread.operationNotificationFailure)
    }

    @Test fun overflowingOrFractionalNumbersFallBackInsteadOfWrapping() {
        prefs.edit()
            // 2^32+150 wraps to a plausible 150 via Number.toInt().
            .putLong(SettingsRepository.KEY_PAGE_SIZE, 4_294_967_446L)
            // A fractional TTL must not truncate to a plausible 60.
            .putFloat(SettingsRepository.KEY_CACHE_TTL_MINUTES, 60.9f)
            .commit()

        val settings = SettingsRepository(context).read()
        assertEquals(100, settings.pageSize)
        assertEquals(2, settings.cacheTtlMinutes)
    }

    @Test fun sortReadersAreFreshAndTypeSafe() {
        val repository = SettingsRepository(context)
        assertEquals("name", repository.sortOrder())
        assertFalse(repository.sortDescending())
        repository.setSortOrder("date")
        repository.setSortDescending(true)
        assertEquals("date", repository.sortOrder())
        assertTrue(repository.sortDescending())
        prefs.edit()
            .putInt(SettingsRepository.KEY_SORT_ORDER, 7)
            .putString(SettingsRepository.KEY_SORT_DESCENDING, "yes")
            .commit()
        assertEquals("name", repository.sortOrder())
        assertFalse(repository.sortDescending())
    }

    @Test fun displaySettingReadersAreFreshAndTypeSafe() {
        val repository = SettingsRepository(context)
        repository.setTextScale(1.2f)
        repository.setPageSize(150)
        repository.setAnimationsEnabled(false)
        assertEquals(1.2f, repository.textScale(), 0.001f)
        assertEquals(150, repository.pageSize())
        assertFalse(repository.animationsEnabled())
        prefs.edit().putString(SettingsRepository.KEY_TEXT_SCALE, "broken").commit()
        assertEquals(1f, repository.textScale(), 0f)
    }

    @Test fun uiKitRefreshAppliesPersistedDisplaySettings() {
        val repository = SettingsRepository(context)
        repository.setTextScale(0.9f)
        repository.setIconScale(1.1f)
        repository.setPageSize(75)
        repository.setAnimationsEnabled(false)
        UiKit.refreshFrom(repository)
        assertEquals(0.9f, UiKit.textScale, 0.001f)
        assertEquals(1.1f, UiKit.iconScale, 0.001f)
        assertEquals(75, UiKit.pageSize)
        assertFalse(UiKit.animationsEnabled)
        // Restore defaults so global state cannot leak into other tests.
        UiKit.applySettings(repository.read().copy(
            textScale = 1f, iconScale = 1f, pageSize = 100, animationsEnabled = true))
    }
}
