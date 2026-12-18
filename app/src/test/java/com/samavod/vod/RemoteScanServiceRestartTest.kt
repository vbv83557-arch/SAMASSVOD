package com.samavod.vod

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
 * Item 15, gap 2 of the task-262 coverage map (live background services):
 * the JVM-testable restart slice of [RemoteScanService]. A process kill,
 * the notification shade and the dataSync quota on a real device stay
 * NOT_RUN; these pin what a START_STICKY redelivery (null intent), an
 * unknown action, a quota timeout with nothing resumable, and control
 * actions with no live run must do instead of parking foreground or
 * dropping the saved checkpoint.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanServiceRestartTest {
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

    private fun recordedQuotaSessions(): String? = context
        .getSharedPreferences("fgs_quota", Context.MODE_PRIVATE)
        .getString("sessions", null)

    @Test
    fun nullIntentRestartWithNoSavedScanRecordsQuotaSessionAndStops() {
        // START_STICKY redelivery after a process kill arrives with a null
        // intent: with no saved checkpoint it must record the foreground
        // slice it opened and stop, not park in the foreground.
        val service = service()
        val result = service.onStartCommand(null, 0, 1)
        assertEquals(android.app.Service.START_STICKY, result)
        awaitStopped(service)
        assertNotNull(
            "a restarted foreground session must be recorded for the quota counter",
            recordedQuotaSessions()
        )
    }

    @Test
    fun unknownActionWithNoSavedScanStopsInsteadOfParkingForeground() {
        val service = service()
        val result = service.onStartCommand(action("com.samavod.vod.action.UNKNOWN"), 0, 1)
        assertEquals(android.app.Service.START_STICKY, result)
        awaitStopped(service)
    }

    @Test
    fun timeoutWithNoResumableScanStopsService() {
        val db = db()
        assertNull(db.resumableScan())
        val service = service()
        service.onTimeout(1, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        awaitStopped(service)
        assertNull("timeout must not invent a resumable checkpoint", db.resumableScan())
    }

    @Test
    fun pauseWithCheckpointButNoLiveRunKeepsCheckpointResumableAndStops() {
        val db = db()
        resumableRun(db)
        assertNotNull(db.resumableScan())

        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_PAUSE), 0, 1)

        awaitStopped(service)
        val checkpoint = db.resumableScan()
        assertNotNull(
            "pause with no live run must keep the checkpoint resumable",
            checkpoint
        )
        assertTrue(
            "checkpoint must not be closed as Cancelled/Completed/Failed, was ${checkpoint?.status}",
            checkpoint?.status !in setOf("Cancelled", "Completed", "Failed")
        )
    }

    @Test
    fun cancelWithNoResumableScanStopsService() {
        val db = db()
        assertNull(db.resumableScan())
        val service = service()
        service.onStartCommand(action(RemoteScanService.ACTION_CANCEL), 0, 1)
        awaitStopped(service)
        assertNull(db.resumableScan())
    }
}
