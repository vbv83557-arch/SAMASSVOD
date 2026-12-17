package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsNotificationDirectReadTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun masterSwitchDefaultsOffAndGatesEveryStatus() {
        val repository = SettingsRepository(context)
        assertFalse(repository.operationNotificationsEnabled())
        assertFalse(repository.shouldNotifyOperation("Running"))
        assertFalse(repository.shouldNotifyOperation("Completed"))
        assertFalse(repository.shouldNotifyOperation("Failed"))
    }

    @Test fun perStatusFlagsMatchFullReadSemantics() {
        val repository = SettingsRepository(context)
        repository.setOperationNotifications(true)
        repository.setOperationNotificationProgress(false)
        repository.setOperationNotificationFailure(false)
        assertTrue(repository.operationNotificationsEnabled())
        assertFalse(repository.shouldNotifyOperation("Running"))
        assertTrue(repository.shouldNotifyOperation(" completed "))
        assertTrue(repository.shouldNotifyOperation("Cancelled"))
        assertFalse(repository.shouldNotifyOperation("Failed"))
    }

    @Test fun wrongTypedValuesFallBackAndDirectWritesAreReflected() {
        prefs.edit()
            .putString(SettingsRepository.KEY_OPERATION_NOTIFICATIONS, "yes")
            .putString(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS, "no")
            .commit()
        val repository = SettingsRepository(context)
        // Same fallbacks as read(): master off, corrupt progress fails closed.
        assertFalse(repository.operationNotificationsEnabled())
        prefs.edit().putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATIONS, true).commit()
        assertFalse(repository.shouldNotifyOperation("Running"))
        prefs.edit().putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS, true).commit()
        assertTrue(repository.shouldNotifyOperation("Running"))
    }
}
