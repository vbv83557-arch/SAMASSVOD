package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Item 15 gap 17: the pause-stop edges of [ScanControlGate].
 *
 * RemoteScanServiceControlTest pins queued pause/cancel/resume, but no test
 * ever called pauseStop() on the gate. Pause-stop is the request that ends
 * the foreground service while keeping checkpoint progress, so a queued one
 * leaking into the wrong run (or being silently dropped) either kills a
 * fresh scan or burns the dataSync quota parked in the paused wait. These
 * tests pin exactly what the gate remembers, replays and forgets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanControlGatePauseStopTest {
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

    private fun gate(): Pair<ScanControlGate, ScanDatabase> {
        val db = ScanDatabase(context).also { database = it }
        return ScanControlGate() to db
    }

    @Test
    fun pauseStopThatLandsBeforePublishIsAppliedOnAttach() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        assertFalse("no live run yet, so pause-stop only queues", gate.pauseStop())
        val (cancelPending, pausePending, published) = gate.pending()
        assertFalse(published)
        assertFalse(cancelPending)
        assertEquals("pause-stop also queues the pause itself", true, pausePending)

        assertFalse("attach reports only a waiting cancel, and there is none", gate.attach(scanner))

        assertTrue("the published run is pause-stopped", scanner.isPauseStopRequested)
        assertTrue("and parked paused until its checkpoint unwinds it", scanner.isPaused)
        assertFalse("the queued pause is consumed exactly once", gate.pending().second == true)
    }

    @Test
    fun resumeBeforePublishDoesNotCancelAQueuedPauseStop() {
        // Pinned behaviour, flagged for review: resume() rewrites the queued
        // pause decision to false but leaves the queued pause-stop standing,
        // and attach() applies pause(false) before requestPauseStop(), so
        // the run still starts pause-stopped despite the later resume.
        val (gate, db) = gate()
        val scanner = scanner(db)

        gate.pauseStop()
        gate.resume()
        assertEquals(false, gate.pending().second)

        gate.attach(scanner)

        assertTrue("the queued pause-stop survives the resume", scanner.isPauseStopRequested)
        assertTrue("and re-parks the run paused", scanner.isPaused)
    }

    @Test
    fun plainPauseBeforePublishDoesNotUpgradeToPauseStop() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        gate.pause()
        gate.attach(scanner)

        assertTrue(scanner.isPaused)
        assertFalse("a plain pause must not end the service", scanner.isPauseStopRequested)
    }

    @Test
    fun cancelAndPauseStopQueuedTogetherBothApplyOnAttach() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        gate.pauseStop()
        gate.cancel()
        gate.resume()

        assertTrue("attach still reports the waiting cancel", gate.attach(scanner))
        assertTrue(scanner.isCancelled)
        assertTrue("resume cleared neither queued request", scanner.isPauseStopRequested)
    }

    @Test
    fun pauseStopOnTheLiveRunIsStickyAgainstResume() {
        val (gate, db) = gate()
        val scanner = scanner(db)
        gate.attach(scanner)

        assertTrue("pause-stop reaches the live run", gate.pauseStop())
        assertTrue(scanner.isPauseStopRequested)
        assertTrue(scanner.isPaused)

        assertTrue(gate.resume())
        assertFalse("resume un-parks the run", scanner.isPaused)
        assertTrue(
            "but the pause-stop request itself is never withdrawn",
            scanner.isPauseStopRequested
        )
    }

    @Test
    fun detachDropsAQueuedPauseStopBeforeItReachesTheNextRun() {
        val (gate, db) = gate()

        gate.pauseStop()
        gate.detach()

        val next = scanner(db)
        gate.attach(next)
        assertFalse("a pause-stop for the finished run must not leak", next.isPauseStopRequested)
        assertFalse(next.isPaused)
        assertNull(gate.pending().second)
    }

    @Test
    fun attachingASecondRunWithoutDetachReplaysTheLastLiveRequests() {
        // Pinned behaviour, flagged for review: live requests are also
        // remembered as pending, so publishing a second scanner without
        // detach() in between replays the previous run's pause-stop (and
        // cancel) onto it. detach() is the only thing that prevents this.
        val (gate, db) = gate()
        val first = scanner(db)
        gate.attach(first)
        gate.pauseStop()
        gate.cancel()

        val second = scanner(db)
        assertTrue("the replayed cancel is reported again", gate.attach(second))
        assertTrue(second.isCancelled)
        assertTrue(second.isPauseStopRequested)
        assertSame(second, gate.current())
    }

    @Test
    fun detachForgetsThePublishedScanner() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        assertNull(gate.current())
        gate.attach(scanner)
        assertSame(scanner, gate.current())

        gate.detach()
        assertNull("no run is reachable after detach", gate.current())
        assertFalse("and later requests queue instead of reaching it", gate.pauseStop())
        assertFalse(
            "the detached scanner itself is untouched by the queued request",
            scanner.isPauseStopRequested
        )
    }
}
