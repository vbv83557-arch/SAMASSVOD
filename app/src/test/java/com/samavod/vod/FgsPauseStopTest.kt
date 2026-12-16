package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Batch 3 task 4: pausing ends the foreground service instead of parking the scanner
 * in the paused checkpoint loop while the dataSync quota burns. These tests drive the
 * lower layer (ScanControlGate + RemoteLibraryScanner) that RemoteScanService delegates
 * to; the service itself stops via finishService() once the worker unwinds as Paused.
 * Device verification NOT_RUN.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FgsPauseStopTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun scanner(db: ScanDatabase): RemoteLibraryScanner {
        val baseUrl = "https://scan.example"
        val api = OpenListApi(ConnectionConfig(baseUrl, "token"))
        val repository = OpenListRepository(api, CacheManager(context, db), baseUrl)
        return RemoteLibraryScanner(baseUrl, repository, db) { path, _, _, _, _ ->
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }
    }

    @Test
    fun pauseStopBeforePublishIsAppliedOnAttach() {
        val db = ScanDatabase(context).also { database = it }
        val gate = ScanControlGate()
        val scanner = scanner(db)

        assertFalse("no live run yet, so pause-stop only queues", gate.pauseStop())
        gate.attach(scanner)

        assertTrue("the published run must unwind as paused", scanner.isPauseStopRequested)
        assertTrue(scanner.isPaused)
    }

    @Test
    fun pauseStopUnwindsScanAsPausedInsteadOfParking() {
        val db = ScanDatabase(context).also { database = it }
        val scanner = scanner(db)
        scanner.beginRun()
        scanner.requestPauseStop()
        try {
            scanner.scan("/", "FULL", 4242L) { _, _ -> }
            fail("Expected ScanPausedException")
        } catch (expected: ScanPausedException) {
            assertTrue(expected.message.orEmpty().contains("paused", ignoreCase = true))
        }
        assertFalse("pause-stop is not a cancel", scanner.isCancelled)
    }

    @Test
    fun detachDropsPendingPauseStop() {
        val db = ScanDatabase(context).also { database = it }
        val gate = ScanControlGate()
        gate.pauseStop()
        gate.detach()
        val scanner = scanner(db)
        gate.attach(scanner)
        assertFalse("a pause-stop for a finished run must not leak into the next", scanner.isPauseStopRequested)
    }
}
