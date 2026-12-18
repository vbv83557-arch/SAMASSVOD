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
    fun resumeBeforePublishCancelsAQueuedPauseStop() {
        // resume() before publish cancels the queued pause-stop exactly
        // like the queued pause, so the run does not start pause-stopped
        // after a later resume.
        val (gate, db) = gate()
        val scanner = scanner(db)

        gate.pauseStop()
        gate.resume()
        assertEquals(false, gate.pending().second)

        gate.attach(scanner)

        assertFalse("the queued pause-stop is cancelled by the resume", scanner.isPauseStopRequested)
        assertFalse("and the run is not parked paused", scanner.isPaused)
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
        assertTrue("resume never cancels a queued cancel", scanner.isCancelled)
        assertFalse("but it does cancel the queued pause-stop", scanner.isPauseStopRequested)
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
    fun attachingASecondRunWithoutDetachDoesNotReplayLiveRequests() {
        // Requests applied to the live run are not remembered, so
        // publishing a second scanner without detach() in between does
        // not replay the previous run's pause-stop or cancel onto it.
        val (gate, db) = gate()
        val first = scanner(db)
        gate.attach(first)
        gate.pauseStop()
        gate.cancel()

        val second = scanner(db)
        assertFalse("no cancel is waiting for the second run", gate.attach(second))
        assertFalse(second.isCancelled)
        assertFalse(second.isPauseStopRequested)
        assertFalse(second.isPaused)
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
