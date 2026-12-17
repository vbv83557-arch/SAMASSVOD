package com.samavod.vod

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows

/** Prompt 16: disabling operation notifications must clear posted cards, not strand them. */
@RunWith(RobolectricTestRunner::class)
class OperationNotificationActionPolicyTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private fun task(status: String) =
        FileOperation(42L, "Copy", "/a.mkv", "/b.mkv", 10, 5, status, "", 0L, 0L)

    @org.junit.Before fun grant() {
        Shadows.shadowOf(context as android.app.Application)
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After fun cleanup() {
        manager.cancelAll()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test fun decisionMatrix() {
        val decide = OperationNotificationActionPolicy::decide
        assertEquals(OperationNotificationActionPolicy.Action.NOTIFY, decide(true, true))
        assertEquals(OperationNotificationActionPolicy.Action.CANCEL, decide(false, true))
        assertEquals(OperationNotificationActionPolicy.Action.CANCEL, decide(true, false))
        assertEquals(OperationNotificationActionPolicy.Action.CANCEL, decide(false, false))
    }

    @Test fun disablingMasterToggleClearsPostedProgressOnNextUpdate() {
        SettingsRepository(context).setOperationNotifications(true)
        OperationNotifications.update(context, task("Running"))
        assertEquals(1, Shadows.shadowOf(manager).allNotifications.size)

        SettingsRepository(context).setOperationNotifications(false)
        OperationNotifications.update(context, task("Running"))
        assertEquals(0, Shadows.shadowOf(manager).allNotifications.size)
    }

    @Test fun cancelAllSweepsOnlyOperationNotifications() {
        SettingsRepository(context).setOperationNotifications(true)
        OperationNotifications.update(context, task("Running"))
        assertEquals(1, Shadows.shadowOf(manager).allNotifications.size)

        OperationNotifications.cancelAll(context)
        assertEquals(0, Shadows.shadowOf(manager).allNotifications.size)
    }
}
