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
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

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
        assertEquals(2, database!!.operationCountForAccount("https://retry.example"))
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
}
