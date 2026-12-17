package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * P0-04: enqueue deduplication loads an active task's account scope only
 * when its key prefix can still match. These tests pin the observable
 * deduplication contract: identical active work collapses to one id,
 * a different account scope or source is different work, and completed
 * work can be enqueued again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OperationQueueDedupePrefilterTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null
    private var queue: OperationQueue? = null
    private val completedIds = mutableListOf<Long>()
    private val completedLatch = CountDownLatch(1)

    private fun newQueue(): OperationQueue {
        val db = ScanDatabase(context)
        database = db
        return OperationQueue(db) { id ->
            if (db.tasks().firstOrNull { it.id == id }?.status == "Completed") {
                synchronized(completedIds) { completedIds += id }
                completedLatch.countDown()
            }
        }.also { queue = it }
    }

    @After
    fun cleanUp() {
        queue?.close()
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun identicalActiveWorkCollapsesAndCompletedWorkCanRunAgain() {
        val dbQueue = newQueue()
        val release = CountDownLatch(1)
        val runs = AtomicInteger()
        val work = OperationWork {
            runs.incrementAndGet()
            release.await(5, TimeUnit.SECONDS)
        }

        val first = dbQueue.enqueue(
            type = "Download",
            source = "/remote/a.mp4",
            target = "content://downloads/a.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = work
        )
        val duplicate = dbQueue.enqueue(
            type = "Download",
            source = "/remote/a.mp4",
            target = "content://downloads/a.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = work
        )
        assertEquals(first, duplicate)

        release.countDown()
        assertTrue("Operation should finish", completedLatch.await(5, TimeUnit.SECONDS))
        assertEquals(1, runs.get())

        val rerun = dbQueue.enqueue(
            type = "Download",
            source = "/remote/a.mp4",
            target = "content://downloads/a.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = OperationWork { }
        )
        assertNotEquals(first, rerun)
    }

    @Test
    fun differentAccountScopeOrSourceIsDifferentWork() {
        val dbQueue = newQueue()
        val release = CountDownLatch(1)
        val work = OperationWork { release.await(5, TimeUnit.SECONDS) }

        val first = dbQueue.enqueue(
            type = "Copy",
            source = "/remote/shared.mp4",
            target = "/archive/shared.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = work
        )
        val otherAccount = dbQueue.enqueue(
            type = "Copy",
            source = "/remote/shared.mp4",
            target = "/archive/shared.mp4",
            total = 1,
            accountUrls = setOf("https://b.example"),
            work = work
        )
        val otherSource = dbQueue.enqueue(
            type = "Copy",
            source = "/remote/other.mp4",
            target = "/archive/shared.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = work
        )
        val duplicateOfOtherAccount = dbQueue.enqueue(
            type = "Copy",
            source = "/remote/shared.mp4",
            target = "/archive/shared.mp4",
            total = 1,
            accountUrls = setOf("https://b.example"),
            work = work
        )

        assertNotEquals(first, otherAccount)
        assertNotEquals(first, otherSource)
        assertNotEquals(otherAccount, otherSource)
        assertEquals(otherAccount, duplicateOfOtherAccount)
        release.countDown()
    }

    @Test
    fun persistedActiveTaskDeduplicatesThroughDatabaseScan() {
        val dbQueue = newQueue()
        val db = database!!
        // Unrelated active tasks the scan must skip without loading accounts,
        // plus the persisted twin of the work enqueued below (not in the
        // in-memory active-key map, so only the database scan can find it).
        db.newTask("Download", "/remote/unrelated-1.mp4", "content://downloads/1.mp4", 1, "", listOf("https://a.example"))
        db.newTask("Copy", "/remote/unrelated-2.mp4", "/archive/2.mp4", 1, "", listOf("https://b.example"))
        val seeded = db.newTask(
            "Download", "/remote/seeded.mp4", "content://downloads/seeded.mp4", 1, "",
            listOf("https://a.example")
        )

        val runs = AtomicInteger()
        val duplicate = dbQueue.enqueue(
            type = "Download",
            source = "/remote/seeded.mp4",
            target = "content://downloads/seeded.mp4",
            total = 1,
            accountUrls = setOf("https://a.example"),
            work = OperationWork { runs.incrementAndGet() }
        )
        assertEquals(seeded, duplicate)
        assertEquals(0, runs.get())

        val differentAccount = dbQueue.enqueue(
            type = "Download",
            source = "/remote/seeded.mp4",
            target = "content://downloads/seeded.mp4",
            total = 1,
            accountUrls = setOf("https://b.example"),
            work = OperationWork { runs.incrementAndGet() }
        )
        assertNotEquals(seeded, differentAccount)
        assertTrue("Different-account work should run", completedLatch.await(5, TimeUnit.SECONDS))
        assertEquals(1, runs.get())
    }
}
