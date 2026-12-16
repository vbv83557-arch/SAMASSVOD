package com.samavod.vod

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Batch 11 task 106 (item 15): on-device manifest/application contract.
 *
 * Status: NOT_RUN — no device or emulator was available when this structure
 * was added. Run later with `./gradlew connectedDebugAndroidTest`.
 * The Robolectric/unit suite already pins these facts statically; this class
 * proves the installed package on a real Android runtime exposes the same
 * application class, exported components, and permissions.
 */
@RunWith(AndroidJUnit4::class)
class AppManifestInstrumentationTest {

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun installedPackageAndApplicationClassMatch() {
        assertEquals("com.samavod.vod", targetContext.packageName)
        assertTrue(targetContext.applicationContext is SamavodApp)
        assertTrue(targetContext.getString(R.string.app_name).isNotBlank())
    }

    @Test
    fun exportedComponentsMatchManifestContract() {
        val pm = targetContext.packageManager
        val main = pm.getActivityInfo(
            ComponentName(targetContext, MainActivity::class.java), 0
        )
        assertTrue("MainActivity must stay the exported launcher", main.exported)

        val scan = pm.getServiceInfo(
            ComponentName(targetContext, RemoteScanService::class.java), 0
        )
        assertFalse("RemoteScanService must stay non-exported", scan.exported)

        val backup = pm.getServiceInfo(
            ComponentName(targetContext, ScheduledBackupService::class.java), 0
        )
        assertTrue(backup.exported)
        assertEquals(
            "android.permission.BIND_JOB_SERVICE", backup.permission
        )
    }

    @Suppress("DEPRECATION")
    @Test
    fun requestedPermissionsMatchManifestContract() {
        val info = targetContext.packageManager.getPackageInfo(
            targetContext.packageName, PackageManager.GET_PERMISSIONS
        )
        val requested = info.requestedPermissions?.toSet().orEmpty()
        for (permission in listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
            "android.permission.RECEIVE_BOOT_COMPLETED"
        )) {
            assertTrue("missing $permission", permission in requested)
        }
        assertEquals("exactly the six manifest permissions", 6, requested.size)
    }
}
