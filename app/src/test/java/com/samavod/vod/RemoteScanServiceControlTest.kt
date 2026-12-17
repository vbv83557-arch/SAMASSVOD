package com.samavod.vod

import android.content.Context
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Deterministic coverage for the pending-cancel / pending-pause service paths Salem asked for.
 *
 * These drive [ScanControlGate] — the production state machine `RemoteScanService.onStartCommand`
 * and `runScan` delegate to — with no threads, no sleeps and no `isAlive` waiting, so a control
 * request that lands before the scanner is published is proven to survive instead of relying on
 * timing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RemoteScanServiceControlTest {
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
    fun savedAccountLookupSeesAccountSpellingsButNotAnotherPort() {
        // A resumed scan may carry a raw spelling while profiles are
        // canonical; it must still find its account (P12-68).
        val profile = AccountProfile(1, "Main", "https://scan.example", "u", "FULL", false, true)
        val profiles = listOf(profile)
        assertEquals(profile, RemoteScanService.findSavedAccount(profiles, "HTTPS://SCAN.EXAMPLE:443/"))
        assertNull(RemoteScanService.findSavedAccount(profiles, "https://scan.example:8443"))
        assertNull(RemoteScanService.findSavedAccount(profiles, "https://other.example"))
    }

    @Test
    fun pauseThatLandsBeforeTheRunIsPublishedIsAppliedToIt() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        assertFalse("no live run yet, so pause only queues", gate.pause())
        val (cancelPending, pausePending, published) = gate.pending()
        assertFalse(published)
        assertFalse(cancelPending)
        assertTrue("pause must be remembered for the run about to be published", pausePending == true)

        gate.attach(scanner)

        assertTrue("the published run starts paused", scanner.isPaused)
        assertTrue("the queued request is consumed exactly once", gate.pending().second == null)
    }

    @Test
    fun cancelThatLandsBeforeTheRunIsPublishedCancelsItOnAttach() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        assertFalse(gate.cancel())
        assertTrue(gate.pending().first)

        assertTrue("attach reports that a cancel was waiting", gate.attach(scanner))

        assertTrue("the published run is cancelled", scanner.isCancelled)
        assertFalse("the cancel is not replayed on a later run", gate.pending().first)
    }

    @Test
    fun resumeBeforePublishClearsTheQueuedPause() {
        val (gate, db) = gate()
        val scanner = scanner(db)

        gate.pause()
        gate.resume()
        gate.attach(scanner)

        assertFalse("a pause that was already resumed must not pause the new run", scanner.isPaused)
        assertTrue(gate.pending().second == null)
    }

    @Test
    fun requestsAfterAttachReachTheLiveScanner() {
        val (gate, db) = gate()
        val scanner = scanner(db)
        gate.attach(scanner)

        assertTrue("pause reaches the live run", gate.pause())
        assertTrue(scanner.isPaused)

        assertTrue("resume reaches the live run", gate.resume())
        assertFalse(scanner.isPaused)

        assertTrue("cancel reaches the live run", gate.cancel())
        assertTrue(scanner.isCancelled)
    }

    @Test
    fun detachDropsRequestsThatBelongedToTheFinishedRun() {
        val (gate, db) = gate()
        val finished = scanner(db)
        gate.attach(finished)
        gate.pause()
        gate.cancel()

        gate.detach()

        val next = scanner(db)
        gate.attach(next)
        assertFalse("a request from the previous run must not leak into the next one", next.isCancelled)
        assertFalse("nor may a pause leak", next.isPaused)
        assertFalse(gate.pending().first)
        assertTrue(gate.pending().second == null)
    }

    @Test
    fun controlBeforeAnyRunIsPreparedKeepsOnlyTheLastPauseDecision() {
        val gate = ScanControlGate()

        gate.pause()
        gate.pause()
        gate.resume()
        gate.pause()

        assertTrue("the queued pause is a single decision, not a queue", gate.pending().second == true)
        assertFalse(gate.pending().first)
        assertFalse(gate.pending().third)
    }

    /**
     * Replaces the previous sleep/`isAlive` pause test with an observable signal: the scanner fires
     * [RemoteLibraryScanner.onPauseWait] exactly when it enters the paused wait, so the assertion
     * does not depend on wall-clock timing.
     */
    @Test
    fun cancelReleasesAWorkerParkedInThePausedWait() {
        val db = ScanDatabase(context).also { database = it }
        val pauseWaitEntered = CountDownLatch(1)
        lateinit var subject: RemoteLibraryScanner
        subject = RemoteLibraryScanner(
            "https://scan.example",
            OpenListRepository(
                OpenListApi(ConnectionConfig("https://scan.example", "token")),
                CacheManager(context, db),
                "https://scan.example"
            ),
            db
        ) { path, _, _, _, _ ->
            // The user pauses while the first page is being processed.
            subject.pause(true)
            ApiResult.Success(DirectoryPage(path, emptyList(), 0, false))
        }
        subject.onPauseWait = { pauseWaitEntered.countDown() }

        var cancelled = false
        val worker = Thread {
            try {
                subject.scan(root = "/Movies", mode = "FULL", runId = 10L) { _, _ -> }
            } catch (_: InterruptedException) {
                cancelled = true
            } catch (_: IllegalStateException) {
            }
        }
        worker.start()

        assertTrue("worker reached the paused wait", pauseWaitEntered.await(10, TimeUnit.SECONDS))
        assertTrue("the run is parked, so it cannot have finished", worker.isAlive)

        subject.cancel()
        worker.join(10_000)

        assertFalse("cancel must release a paused worker", worker.isAlive)
        assertTrue("paused-then-cancelled run reports cancellation", cancelled)
    }
}
