package com.samavod.vod

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class OperationNotificationsTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val manager get() =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @After fun cleanup() {
        manager.cancelAll()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun task(status: String) = FileOperation(
        id = 7L, type = "COPY", source = "/a", target = "/b",
        total = 10, completed = 5, status = status, error = "",
        created = 0L, updated = 0L
    )

    @Test fun disablingACategoryCancelsItsAlreadyPostedNotification() {
        shadowOf(context as Application)
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val settings = SettingsRepository(context)
        settings.setOperationNotifications(true)
        OperationNotifications.update(context, task("Running"))
        assertEquals(1, shadowOf(manager).size())

        // Turning progress details off must not leave the stale progress
        // notification on screen forever.
        settings.setOperationNotificationProgress(false)
        OperationNotifications.update(context, task("Running"))
        assertEquals(0, shadowOf(manager).size())

        // Completion still posts while its own detail stays enabled, and
        // turning the master switch off cancels it the same way.
        OperationNotifications.update(context, task("Completed"))
        assertEquals(1, shadowOf(manager).size())
        settings.setOperationNotifications(false)
        OperationNotifications.update(context, task("Completed"))
        assertEquals(0, shadowOf(manager).size())
    }
}
