package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OperationQueueTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null
    private var queue: OperationQueue? = null

    private fun newQueue(onStatus: (FileOperation) -> Unit = {}): OperationQueue {
        val db = ScanDatabase(context)
        database = db
        return OperationQueue(db) { id ->
            db.tasks().firstOrNull { it.id == id }?.let(onStatus)
        }.also { queue = it }
    }

    @After
    fun cleanUp() {
        queue?.close()
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun completesWorkAndPersistsFinalProgress() {
        val completed = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Completed") completed.countDown() }

        val id = dbQueue.enqueue("Download", "/remote/a.mp4", "content://downloads/a.mp4", 2) { work ->
            work.progress(1)
            work.progress(2)
        }

        assertTrue("Operation should finish", completed.await(5, TimeUnit.SECONDS))
        val task = database!!.tasks().first { it.id == id }
        assertEquals("Completed", task.status)
        assertEquals(2, task.completed)
        assertEquals("", task.error)
    }

    @Test
    fun failedWorkCanBeRetriedWhenRetryWasDeclaredSafe() {
        val attempts = AtomicInteger()
        val failed = CountDownLatch(1)
        val completed = CountDownLatch(1)
        val dbQueue = newQueue {
            if (it.status == "Failed") failed.countDown()
            if (it.status == "Completed") completed.countDown()
        }

        val firstId = dbQueue.enqueue(
            type = "Download",
            source = "/remote/retry.mp4",
            target = "content://downloads/retry.mp4",
            total = 1,
            retrySafeAfterProgress = true,
            accountUrls = setOf("https://retry.example")
        ) {
            if (attempts.incrementAndGet() == 1) throw IllegalStateException("temporary failure")
            it.progress(1)
        }

        assertTrue("First attempt should fail", failed.await(5, TimeUnit.SECONDS))
        assertTrue(dbQueue.canRetry(firstId))
        val retryId = dbQueue.retry(firstId)
        assertTrue("Retry should create a new operation", retryId != null)
        assertTrue("Retry should complete", completed.await(5, TimeUnit.SECONDS))
        assertEquals(2, attempts.get())
        assertEquals("Completed", database!!.tasks().first { it.id == retryId }.status)
        assertEquals("Retried", database!!.tasks().first { it.id == firstId }.status)
        assertTrue("A successfully retried origin must no longer be retryable", !dbQueue.canRetry(firstId))
        assertNull("A successful origin must reject another retry", dbQueue.retry(firstId))
        assertEquals(2, database!!.operationCountForAccount("https://retry.example"))

        dbQueue.close()
        database!!.close()
        val reopened = ScanDatabase(context)
        database = reopened
        val recoveredQueue = OperationQueue(reopened)
        queue = recoveredQueue
        assertEquals("Retried", reopened.tasks().first { it.id == firstId }.status)
        assertTrue("Retry success must remain non-retryable after process recreation", !recoveredQueue.canRetry(firstId))
        assertNull(recoveredQueue.retry(firstId))
    }

    @Test
    fun throwingRecoveryResolverReleasesRetryGuardForLaterAttempt() {
        val completed = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Completed") completed.countDown() }
        val originalId = database!!.newTask(
            "Download",
            "/remote/recovery",
            "content://recovery",
            1,
            """{"safeRetryAfterProgress":true}"""
        )
        database!!.updateTask(originalId, "Failed", 0, "interrupted")

        dbQueue.setRecoveryResolver { throw IllegalStateException("resolver unavailable") }
        assertTrue("A failing recovery resolver must not crash the Retry availability check", !dbQueue.canRetry(originalId))
        var resolverFailed = false
        try {
            dbQueue.retry(originalId)
        } catch (expected: IllegalStateException) {
            resolverFailed = true
        }
        assertTrue("Resolver failure should be propagated", resolverFailed)

        dbQueue.setRecoveryResolver { task -> OperationWork { work -> work.progress(task.total) } }
        val retryId = dbQueue.retry(originalId)
        assertTrue("A later valid resolver should be able to enqueue the retry", retryId != null)
        assertTrue("The retry should complete", completed.await(5, TimeUnit.SECONDS))
        assertEquals("Retried", database!!.tasks().first { it.id == originalId }.status)
        assertTrue(!dbQueue.canRetry(originalId))
    }

    @Test
    fun partialProgressRemainsRecordedWhenAnOperationFails() {
        val failed = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Failed") failed.countDown() }

        val id = dbQueue.enqueue("Bulk download", "/", "destination", 3) {
            it.progress(1)
            throw IllegalStateException("second item failed")
        }

        assertTrue("Operation should report its partial failure", failed.await(5, TimeUnit.SECONDS))
        val task = database!!.tasks().first { it.id == id }
        assertEquals("Failed", task.status)
        assertEquals(1, task.completed)
        assertTrue(task.error.contains("second item failed"))
    }

    @Test
    fun activeCancellationSignalsWorkAndStopsAtTheNextCheckpoint() {
        val started = CountDownLatch(1)
        val cancelSignalled = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Cancelled") cancelled.countDown() }

        val id = dbQueue.enqueue("Download", "/remote/active", "content://active", 1) { work ->
            work.onCancel { cancelSignalled.countDown() }
            started.countDown()
            while (true) {
                work.checkpoint()
                Thread.sleep(10)
            }
        }

        assertTrue("Operation should start", started.await(5, TimeUnit.SECONDS))
        assertTrue(dbQueue.cancel(id))
        assertTrue("Cancellation callback should be signalled", cancelSignalled.await(5, TimeUnit.SECONDS))
        assertTrue("Operation should stop at checkpoint", cancelled.await(5, TimeUnit.SECONDS))
        assertEquals(0, database!!.tasks().first { it.id == id }.completed)
    }

    @Test
    fun repeatedRetryRequestsDoNotQueueConcurrentAttemptsForOneFailedTask() {
        val attempts = AtomicInteger()
        val firstFailed = CountDownLatch(1)
        val retryStarted = CountDownLatch(1)
        val releaseRetry = CountDownLatch(1)
        val retryCompleted = CountDownLatch(1)
        val dbQueue = newQueue {
            if (it.status == "Failed" && attempts.get() == 1) firstFailed.countDown()
            if (it.status == "Completed") retryCompleted.countDown()
        }

        val originalId = dbQueue.enqueue(
            type = "Download",
            source = "/remote/idempotent",
            target = "content://idempotent",
            total = 1,
            retrySafeAfterProgress = true
        ) {
            if (attempts.incrementAndGet() == 1) throw IllegalStateException("temporary failure")
            retryStarted.countDown()
            releaseRetry.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }

        assertTrue("Original attempt should fail", firstFailed.await(5, TimeUnit.SECONDS))
        val retryId = dbQueue.retry(originalId)
        assertTrue("One retry should be created", retryId != null)
        assertTrue("Retry should start", retryStarted.await(5, TimeUnit.SECONDS))
        assertNull("A duplicate concurrent retry must be rejected", dbQueue.retry(originalId))
        releaseRetry.countDown()
        assertTrue("Retry should complete", retryCompleted.await(5, TimeUnit.SECONDS))
        assertEquals(2, attempts.get())
        assertEquals(2, database!!.tasks().size)
    }

    @Test
    fun retryReportsTheEnqueuedIdEvenWhenTheRetryWorkerFinishesFirst() {
        val originalFailed = CountDownLatch(1)
        val retryCompleted = CountDownLatch(1)
        val attempts = AtomicInteger()
        val dbQueue = newQueue {
            if (it.status == "Failed" && attempts.get() == 1) originalFailed.countDown()
            if (it.status == "Completed") retryCompleted.countDown()
        }

        val originalId = dbQueue.enqueue(
            type = "Download",
            source = "/remote/fast-retry",
            target = "content://fast-retry",
            total = 1,
            retrySafeAfterProgress = true
        ) {
            if (attempts.incrementAndGet() == 1) throw IllegalStateException("temporary failure")
            it.progress(1)
        }
        assertTrue("Original attempt should fail", originalFailed.await(5, TimeUnit.SECONDS))

        val retryCleanup = CountDownLatch(1)
        dbQueue.afterTaskCleanupForTest = { cleanedId ->
            if (cleanedId != originalId) retryCleanup.countDown()
        }
        dbQueue.afterRetryEnqueueForTest = { retryId ->
            assertTrue(
                "The retry worker must reach its terminal status before retry() decides its result",
                retryCompleted.await(5, TimeUnit.SECONDS)
            )
            assertTrue(
                "The retry worker must finish finally cleanup before retry() decides its result",
                retryCleanup.await(5, TimeUnit.SECONDS)
            )
            assertTrue("The finished retry must exist", database!!.tasks().any { it.id == retryId })
        }

        val retryId = dbQueue.retry(originalId)
        assertTrue("Retry must return the id it enqueued even if that worker already finished", retryId != null)
        assertEquals("Completed", database!!.tasks().first { it.id == retryId }.status)
        assertEquals("Retried", database!!.tasks().first { it.id == originalId }.status)
        assertTrue("A finished retry must not be retryable again", !dbQueue.canRetry(originalId))
    }

    @Test
    fun retryDedupReleasesGuardAndAllowsLaterRetryAfterActiveTaskCompletes() {
        val originalFailed = CountDownLatch(1)
        val activeStarted = CountDownLatch(1)
        val releaseActive = CountDownLatch(1)
        val activeCompleted = CountDownLatch(1)
        val retryCompleted = CountDownLatch(1)
        val attempts = AtomicInteger()
        val dbQueue = newQueue {
            if (it.status == "Failed" && it.completed == 0) originalFailed.countDown()
            if (it.status == "Completed" && attempts.get() == 2) activeCompleted.countDown()
            if (it.status == "Completed" && attempts.get() == 3) retryCompleted.countDown()
        }

        val originalId = dbQueue.enqueue(
            type = "Download",
            source = "/remote/retry-dedup",
            target = "content://retry-dedup",
            total = 1,
            retrySafeAfterProgress = true
        ) {
            if (attempts.incrementAndGet() == 1) throw IllegalStateException("temporary failure")
            it.progress(1)
        }
        assertTrue("Original attempt should fail", originalFailed.await(5, TimeUnit.SECONDS))

        val activeId = dbQueue.enqueue(
            type = "Download",
            source = "/remote/retry-dedup",
            target = "content://retry-dedup",
            total = 1,
            retrySafeAfterProgress = true
        ) {
            attempts.incrementAndGet()
            activeStarted.countDown()
            releaseActive.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }
        assertTrue("The matching active task should start", activeStarted.await(5, TimeUnit.SECONDS))

        assertNull("Retry must be rejected rather than reported as another task", dbQueue.retry(originalId))
        assertEquals("The origin remains failed until a retry really succeeds", "Failed", database!!.tasks().first { it.id == originalId }.status)

        releaseActive.countDown()
        assertTrue("The active deduplicated task should complete", activeCompleted.await(5, TimeUnit.SECONDS))
        val laterRetryId = dbQueue.retry(originalId)
        assertTrue("A later retry should be allowed after the active task completes", laterRetryId != null)
        assertTrue("The later retry should complete", retryCompleted.await(5, TimeUnit.SECONDS))
        assertEquals("Retried", database!!.tasks().first { it.id == originalId }.status)
    }

    @Test
    fun interruptedWorkIsMarkedFailedAndSafeRetryCanBeRecoveredAfterRestart() {
        val firstDatabase = ScanDatabase(context)
        val interruptedId = firstDatabase.newTask(
            "Download",
            "/remote/recover.mp4",
            "content://downloads/recover.mp4",
            1,
            "{\"safeRetryAfterProgress\":true}"
        )
        firstDatabase.updateTask(interruptedId, "Running", 0)
        firstDatabase.close()

        val recoveredDatabase = ScanDatabase(context)
        database = recoveredDatabase
        val completed = CountDownLatch(1)
        val recoveredQueue = OperationQueue(recoveredDatabase) { id ->
            if (recoveredDatabase.tasks().firstOrNull { it.id == id }?.status == "Completed") {
                completed.countDown()
            }
        }
        queue = recoveredQueue

        val interrupted = recoveredDatabase.tasks().first { it.id == interruptedId }
        assertEquals("Failed", interrupted.status)
        assertTrue(interrupted.error.contains("App closed"))

        recoveredQueue.setRecoveryResolver { task ->
            OperationWork { work -> work.progress(task.total) }
        }
        assertTrue(recoveredQueue.canRetry(interruptedId))
        val retryId = recoveredQueue.retry(interruptedId)
        assertTrue(retryId != null)
        assertTrue("Recovered retry should complete", completed.await(5, TimeUnit.SECONDS))
        assertEquals("Completed", recoveredDatabase.tasks().first { it.id == retryId }.status)
    }

    @Test
    fun accountAssociationsArePersistedForOperationCounts() {
        val completed = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Completed") completed.countDown() }

        dbQueue.enqueue(
            type = "Cross account copy",
            source = "Account A:/",
            target = "Account B:/",
            total = 1,
            accountUrls = setOf("https://a.example", "https://b.example")
        ) { it.progress(1) }

        assertTrue("Operation should finish", completed.await(5, TimeUnit.SECONDS))
        assertEquals(1, database!!.operationCountForAccount("https://a.example"))
        assertEquals(1, database!!.operationCountForAccount("https://b.example"))
        assertEquals(0, database!!.operationCountForAccount("https://c.example"))
    }

    @Test
    fun unscopedNewOperationKeepsPerAccountCountsUnknown() {
        val completed = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Completed") completed.countDown() }

        dbQueue.enqueue("Remote operation without account metadata", "/", "", 1) { it.progress(1) }

        assertTrue("Operation should finish", completed.await(5, TimeUnit.SECONDS))
        assertNull(database!!.operationCountForAccount("https://a.example"))
    }

    @Test
    fun cancellingQueuedWorkPreventsItFromStarting() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val firstCompleted = CountDownLatch(1)
        val secondCancelled = CountDownLatch(1)
        val secondStarted = AtomicInteger()
        val dbQueue = newQueue {
            if (it.status == "Completed") firstCompleted.countDown()
            if (it.status == "Cancelled") secondCancelled.countDown()
        }

        dbQueue.enqueue("Download", "/remote/first", "content://first", 1) {
            firstStarted.countDown()
            releaseFirst.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }
        assertTrue("First operation should start", firstStarted.await(5, TimeUnit.SECONDS))

        val secondId = dbQueue.enqueue("Download", "/remote/second", "content://second", 1) {
            secondStarted.incrementAndGet()
            it.progress(1)
        }

        assertTrue(dbQueue.cancel(secondId))
        releaseFirst.countDown()

        assertTrue("First operation should complete", firstCompleted.await(5, TimeUnit.SECONDS))
        assertTrue("Queued operation should be marked cancelled", secondCancelled.await(5, TimeUnit.SECONDS))
        assertEquals(0, secondStarted.get())
        assertEquals("Cancelled", database!!.tasks().first { it.id == secondId }.status)
    }

    @Test
    fun cancellingWaitingWorkDoesNotReturnCancelledIdDuringStatusCallback() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val replacementCompleted = CountDownLatch(1)
        val waitingId = AtomicReference<Long?>()
        val replacementId = AtomicReference<Long?>()
        val queueReference = AtomicReference<OperationQueue>()
        val dbQueue = newQueue { task ->
            if (task.status == "Cancelled" && task.id == waitingId.get()) {
                replacementId.set(queueReference.get().enqueue(
                    "Download", "/remote/waiting-race", "content://waiting-race", 1
                ) { it.progress(1) })
            } else if (task.status == "Completed" && task.id == replacementId.get()) {
                replacementCompleted.countDown()
            }
        }
        queueReference.set(dbQueue)

        dbQueue.enqueue("Download", "/remote/first", "content://first", 1) {
            firstStarted.countDown()
            releaseFirst.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }
        assertTrue("The first operation should start", firstStarted.await(5, TimeUnit.SECONDS))
        val queuedId = dbQueue.enqueue(
            "Download", "/remote/waiting-race", "content://waiting-race", 1
        ) { it.progress(1) }
        waitingId.set(queuedId)

        assertTrue("The waiting operation should be cancelled", dbQueue.cancel(queuedId))
        assertTrue("The status callback should enqueue a replacement", replacementId.get() != null)
        assertTrue("The replacement must not reuse the cancelled task ID", replacementId.get() != queuedId)

        releaseFirst.countDown()
        assertTrue("The replacement operation should complete", replacementCompleted.await(5, TimeUnit.SECONDS))
        assertEquals("Cancelled", database!!.tasks().first { it.id == queuedId }.status)
    }

    @Test
    fun identicalActiveOperationsReuseExistingTaskButDifferentTargetIsQueued() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val dbQueue = newQueue()
        val work: OperationWork = OperationWork {
            firstStarted.countDown()
            releaseFirst.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }

        val firstId = dbQueue.enqueue("Download", "/remote/same", "content://same", 1, work = work)
        assertTrue(firstStarted.await(5, TimeUnit.SECONDS))
        val duplicateId = dbQueue.enqueue("Download", "/remote/same", "content://same", 1, work = work)
        val differentTargetId = dbQueue.enqueue("Download", "/remote/same", "content://other", 1, work = work)

        assertEquals(firstId, duplicateId)
        assertTrue(firstId != differentTargetId)
        assertEquals(2, database!!.tasks().size)
        releaseFirst.countDown()
    }

    @Test
    fun twinTypeAndAccountSpellingsReuseExistingTask() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val dbQueue = newQueue()
        val work: OperationWork = OperationWork {
            firstStarted.countDown()
            releaseFirst.await(5, TimeUnit.SECONDS)
            it.progress(1)
        }

        val firstId = dbQueue.enqueue(
            "Download", "/remote/twin", "content://twin", 1,
            accountUrls = setOf("https://EXAMPLE.com:443/"), work = work
        )
        assertTrue(firstStarted.await(5, TimeUnit.SECONDS))
        val duplicateId = dbQueue.enqueue(
            " Download ", "/remote/twin", "content://twin", 1,
            accountUrls = setOf("https://example.com"), work = work
        )
        val otherPortId = dbQueue.enqueue(
            "Download", "/remote/twin", "content://twin", 1,
            accountUrls = setOf("https://example.com:8443"), work = work
        )

        assertEquals(firstId, duplicateId)
        assertTrue(firstId != otherPortId)
        assertEquals(2, database!!.tasks().size)
        releaseFirst.countDown()
    }

    @Test
    fun concurrentIdenticalEnqueuesAreAtomicAndCreateOneTask() {
        val operationStarted = CountDownLatch(1)
        val releaseOperation = CountDownLatch(1)
        val operationCompleted = CountDownLatch(1)
        val dbQueue = newQueue { if (it.status == "Completed") operationCompleted.countDown() }
        val callers = Executors.newFixedThreadPool(8)
        try {
            val start = CountDownLatch(1)
            val futures = (1..8).map {
                callers.submit<Long> {
                    start.await(5, TimeUnit.SECONDS)
                    dbQueue.enqueue(
                        type = "Download",
                        source = "/remote/concurrent",
                        target = "content://concurrent",
                        total = 1
                    ) {
                        operationStarted.countDown()
                        releaseOperation.await(5, TimeUnit.SECONDS)
                        it.progress(1)
                    }
                }
            }
            start.countDown()
            val ids = futures.map { it.get(5, TimeUnit.SECONDS) }

            assertTrue("The first operation should start", operationStarted.await(5, TimeUnit.SECONDS))
            assertEquals("All concurrent callers must reuse one task", setOf(ids.first()), ids.toSet())
            assertEquals("Only one database task may be created", 1, database!!.tasks().size)

            releaseOperation.countDown()
            assertTrue("The shared operation should complete", operationCompleted.await(5, TimeUnit.SECONDS))
        } finally {
            callers.shutdownNow()
        }
    }

    @Test
    fun terminalTaskIsNotReturnedDuringCleanupWindow() {
        val replacementCompleted = CountDownLatch(1)
        val replacementId = AtomicReference<Long?>()
        val queueReference = AtomicReference<OperationQueue>()
        val replacementStarted = AtomicInteger()
        val dbQueue = newQueue { task ->
            if (task.status == "Completed" && replacementStarted.compareAndSet(0, 1)) {
                replacementId.set(queueReference.get().enqueue(
                    "Download", "/remote/terminal-race", "content://terminal-race", 1
                ) { it.progress(1) })
            } else if (task.status == "Completed" && replacementId.get() != null) {
                replacementCompleted.countDown()
            }
        }
        queueReference.set(dbQueue)

        val firstId = dbQueue.enqueue(
            "Download", "/remote/terminal-race", "content://terminal-race", 1
        ) { it.progress(1) }

        assertTrue("Replacement operation should complete", replacementCompleted.await(5, TimeUnit.SECONDS))
        assertTrue("Terminal cleanup must allow a fresh task", replacementId.get() != null)
        assertTrue("Fresh task must not reuse terminal task id", replacementId.get() != firstId)
        assertEquals(2, database!!.tasks().size)
        assertEquals("Completed", database!!.tasks().first { it.id == replacementId.get() }.status)
    }
}
