package com.samavod.vod

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.android.controller.ServiceController

/**
 * Batch 4 task 3: service-level lifecycle coverage for [RemoteScanService]
 * after #253 (pause-stop), #254 (onTimeout hardening) and #255 (quota
 * counter). The lower layers already have their own tests
 * (FgsPauseStopTest, FgsTimeoutPolicyTest, FgsQuotaCounterTest,
 * RemoteScanServiceControlTest); these drive the real service entry points
 * (onCreate / onStartCommand / onTimeout) under Robolectric.
 * Device verification NOT_RUN.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanServiceLifecycleTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var controller: ServiceController<RemoteScanService>? = null
    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        controller?.destroy()
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("fgs_quota", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun service(): RemoteScanService =
        Robolectric.buildService(RemoteScanService::class.java)
            .create().also { controller = it }.get()

    private fun db(): ScanDatabase = ScanDatabase(context).also { database = it }

    private fun resumableRun(db: ScanDatabase): Long {
        val account = "https://scan.example"
        val runId = db.beginScan(account, "FULL")
        db.beginRemoteScanCheckpoint(runId, account, "FULL", "/")
        return runId
    }

    private fun action(name: String): Intent =
        Intent(context, RemoteScanService::class.java).setAction(name)

    private fun awaitStopped(service: RemoteScanService) {
        val shadow = Shadows.shadowOf(service)
        repeat(100) {
            if (shadow.isStoppedBySelf) return
            Thread.sleep(50)
        }
        assertTrue("service must stop itself", shadow.isStoppedBySelf)
    }


    // Batch 7 task 2: quota-session wiring. The open-session start is private
    // state; seeding it directly keeps these tests deterministic without a
    // live scan (reflection precedent exists in DashboardMoreUiTest).
    private fun openQuotaSessionAt(service: RemoteScanService, startMs: Long) {
        val field = RemoteScanService::class.java
            .getDeclaredField("quotaSessionStartMs")
        field.isAccessible = true
        field.setLong(service, startMs)
    }

    private fun recordedQuotaSessions(): String? = context
        .getSharedPreferences("fgs_quota", Context.MODE_PRIVATE)
        .getString("sessions", null)

    @Test
    fun onCreateCreatesLowImportanceScanChannel() {
        service()
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel("samavod_remote_scan")
        assertNotNull("scan notification channel must exist after onCreate", channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel!!.importance)
    }

    @Test
    fun pauseWithNoLiveRunStopsService() {
        val service = service()
        val result = service.onStartCommand(action(RemoteScanService.ACTION_PAUSE), 0, 1)
        assertEquals(android.app.Service.START_STICKY, result)
        awaitStopped(service)
    }

    @Test
    fun cancelWithNoLiveRunClosesResumableScanAsCancelled() {
        val db = db()
        resumableRun(db)
        assertNotNull(db.resumableScan())

        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_CANCEL), 0, 1)

        awaitStopped(service)
        assertNull(
            "cancelled checkpoint must no longer be resumable",
            db.resumableScan()
        )
    }

    @Test
    fun timeoutMarksResumableScanPausedAndStops() {
        val db = db()
        resumableRun(db)
        assertEquals("Running", db.resumableScan()?.status)

        val service = service()
        service.onTimeout(1, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

        awaitStopped(service)
        assertEquals(
            "onTimeout must persist Paused so the checkpoint can resume",
            "Paused",
            db.resumableScan()?.status
        )
    }

    @Test
    fun resumeWithNoSavedScanStopsInsteadOfParkingForeground() {
        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_RESUME), 0, 1)
        awaitStopped(service)
    }

    @Test
    fun recoverWithNoSavedScanRecordsQuotaSessionAndStops() {
        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_RECOVER), 0, 1)
        awaitStopped(service)
        val recorded = context
            .getSharedPreferences("fgs_quota", Context.MODE_PRIVATE)
            .getString("sessions", null)
        assertNotNull(
            "a finished foreground session must be recorded for the quota counter",
            recorded
        )
    }

    @Test
    fun controlIntentsCarryTheRequestedAction() {
        RemoteScanService.control(context, RemoteScanService.ACTION_RESUME)
        val started = Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .nextStartedService
        assertNotNull(started)
        assertEquals(RemoteScanService.ACTION_RESUME, started!!.action)
        assertEquals(
            RemoteScanService::class.java.name,
            started.component?.className
        )
    }

    @Test
    fun resumeWithNoSavedScanRecordsQuotaSessionAndStops() {
        // Defect 1 (batch 6 task 7): ACTION_RESUME restarted the FGS without
        // opening a quota session, so resumed time was never counted.
        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_RESUME), 0, 1)
        awaitStopped(service)
        assertNotNull(
            "resume must open a quota session that finishService records",
            recordedQuotaSessions()
        )
    }

    @Test
    fun repeatedStartKeepsEarliestOpenQuotaSessionStart() {
        // Defect 3: a second start overwrote the open session start and
        // erased the earlier foreground slice.
        val service = service()
        val earliest = System.currentTimeMillis() - 60_000
        openQuotaSessionAt(service, earliest)
        service.onStartCommand(action(RemoteScanService.ACTION_RECOVER), 0, 1)
        awaitStopped(service)
        val recorded = recordedQuotaSessions()
        assertNotNull(recorded)
        assertTrue(
            "recorded session must keep the earliest start $earliest, was $recorded",
            recorded!!.startsWith("$earliest:")
        )
    }

    @Test
    fun cancelWithNoLiveRunEndsOpenQuotaSession() {
        // Defect 2: cancel with no live run called stopSelf() directly and
        // lost the open session.
        val service = service()
        val start = System.currentTimeMillis() - 60_000
        openQuotaSessionAt(service, start)
        service.onStartCommand(action(RemoteScanService.ACTION_CANCEL), 0, 1)
        awaitStopped(service)
        val recorded = recordedQuotaSessions()
        assertNotNull(recorded)
        assertTrue(
            "cancel must record the open session from $start, was $recorded",
            recorded!!.startsWith("$start:")
        )
    }

    @Test
    fun onDestroyEndsOpenQuotaSession() {
        // Defect 2: onDestroy never ended the session, so a destroyed
        // service lost its whole foreground slice.
        val service = service()
        val start = System.currentTimeMillis() - 60_000
        openQuotaSessionAt(service, start)
        controller!!.destroy()
        val recorded = recordedQuotaSessions()
        assertNotNull(recorded)
        assertTrue(
            "onDestroy must record the open session from $start, was $recorded",
            recorded!!.startsWith("$start:")
        )
    }
}
