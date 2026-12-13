package com.samavod.vod

import android.content.Context
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduledBackupServiceTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanUp() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun failedFileWriteDoesNotCreateScheduledBackupHistoryEntry() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-failure.json")
        destination.delete()
        try {
            var validationCompleted = false

            try {
                persistScheduledBackup(
                    raw = raw,
                    destination = destination,
                    validate = { payload ->
                        manager.preview(payload)
                        validationCompleted = true
                    },
                    write = { _, _ ->
                        assertTrue("backup must be validated before writing", validationCompleted)
                        throw IOException("Injected storage write failure")
                    },
                    record = { record ->
                        database.recordBackup(
                            record.id, record.createdAt, record.size, record.sha256,
                            record.destination, "Scheduled"
                        )
                    }
                )
                throw AssertionError("Expected injected write failure")
            } catch (expected: IOException) {
                assertEquals("Injected storage write failure", expected.message)
            }

            assertTrue(validationCompleted)
            assertFalse(destination.exists())
            assertEquals(null, database.lastBackup())
        } finally {
            database.close()
            destination.delete()
        }
    }

    @Test
    fun scheduledBackupIsRecordedOnlyAfterVerifiedFilePromotion() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-success.json")
        destination.delete()
        try {
            var promoted = false
            val saved = persistScheduledBackup(
                raw = raw,
                destination = destination,
                validate = { manager.preview(it) },
                write = { file, bytes ->
                    val result = AtomicBackupFileWriter.write(file, bytes)
                    promoted = result.isFile && result.length() == bytes.size.toLong()
                    result
                },
                record = { record ->
                    assertTrue("history must follow successful file promotion", promoted)
                    database.recordBackup(
                        record.id, record.createdAt, record.size, record.sha256,
                        record.destination, "Scheduled"
                    )
                }
            )

            assertTrue(saved.isFile)
            assertTrue(promoted)
            assertNotNull(database.lastBackup())
            assertTrue(database.lastBackup().orEmpty().endsWith("|Scheduled"))
        } finally {
            database.close()
            destination.delete()
        }
    }

    @Test
    fun truncatedDestinationIsNotRecordedAsScheduledHistory() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-truncated.json")
        destination.delete()
        try {
            try {
                persistScheduledBackup(
                    raw = raw,
                    destination = destination,
                    validate = { manager.preview(it) },
                    write = { target, bytes ->
                        // A writer that returns without throwing but leaves a short file.
                        target.writeBytes(bytes.copyOf(minOf(bytes.size, 8)))
                        target
                    },
                    record = { record ->
                        database.recordBackup(
                            record.id, record.createdAt, record.size, record.sha256,
                            record.destination, "Scheduled"
                        )
                    }
                )
                throw AssertionError("Expected truncated-write verification failure")
            } catch (expected: IOException) {
                assertEquals("Backup file verification failed after write", expected.message)
            }

            assertEquals(null, database.lastBackup())
        } finally {
            database.close()
            destination.delete()
        }
    }

    /**
     * Deterministic queue: submissions are captured, never run automatically, and
     * are executed by the test thread only when explicitly drained. Fake futures
     * mimic executor semantics: cancel(true) before run prevents execution.
     */
    private class FakeSubmitter {
        val submitted = mutableListOf<Pair<Runnable, FakeFuture>>()

        fun submit(runnable: Runnable): Future<*> {
            val future = FakeFuture(runnable)
            submitted += runnable to future
            return future
        }

        fun runAll() {
            submitted.toList().forEach { (runnable, future) -> future.runIfNotCancelled(runnable) }
        }
    }

    private class FakeFuture(private val runnable: Runnable) : Future<Unit> {
        @Volatile var cancelled = false
            private set

        fun runIfNotCancelled(task: Runnable) {
            if (!cancelled) task.run()
        }

        override fun cancel(mayInterruptIfRunning: Boolean): Boolean {
            if (cancelled || isDone) return false
            cancelled = true
            return true
        }

        override fun isCancelled(): Boolean = cancelled
        override fun isDone(): Boolean = cancelled
        override fun get(): Unit = runnable.let { Unit }
        override fun get(timeout: Long, unit: TimeUnit): Unit = Unit
    }

    @Test
    fun stopBeforeWorkerStartReleasesGuardAndLaterRunIsAccepted() {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = FakeSubmitter()
        val finishes = AtomicInteger(0)
        val workRuns = AtomicInteger(0)

        val accepted = coordinator.start(
            taskFactory = { token ->
                Runnable {
                    if (!coordinator.markStarted(token)) return@Runnable
                    try {
                        workRuns.incrementAndGet()
                    } finally {
                        coordinator.finish(token)
                    }
                }
            },
            submit = submitter::submit,
            onFinish = { finishes.incrementAndGet() }
        )
        assertTrue("first run accepted", accepted)
        assertTrue("guard held while queued", coordinator.isBusy)

        // JobScheduler stops the job before the single worker picks the task up.
        assertTrue(coordinator.stop())
        assertEquals("no jobFinished after onStopJob", 0, finishes.get())
        assertFalse("guard released even though worker never ran", coordinator.isBusy)
        assertTrue("queued future cancelled", submitter.submitted.single().second.cancelled)

        // Even if the executor later drains the cancelled task, no work/finish repeats.
        submitter.runAll()
        assertEquals(0, workRuns.get())
        assertEquals("stopped run still owes no jobFinished", 0, finishes.get())

        // A later job is accepted (guard did not leak) and runs to completion.
        val acceptedAgain = coordinator.start(
            taskFactory = { token ->
                Runnable {
                    if (!coordinator.markStarted(token)) return@Runnable
                    try {
                        workRuns.incrementAndGet()
                    } finally {
                        coordinator.finish(token)
                    }
                }
            },
            submit = submitter::submit,
            onFinish = { finishes.incrementAndGet() }
        )
        assertTrue("later run accepted after stop-before-start", acceptedAgain)
        submitter.runAll()
        assertEquals(1, workRuns.get())
        // Only the second run completes on its own; the stopped run owes no jobFinished.
        assertEquals(1, finishes.get())
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun stopWhileRunningDoesNotReleaseGuardEarlyOrAllowOverlap() {
        val coordinator = ScheduledBackupRunCoordinator()
        val executor = Executors.newSingleThreadExecutor()
        val finishes = AtomicInteger(0)
        val workRuns = AtomicInteger(0)
        val startedLatch = CountDownLatch(1)
        val closingLatch = CountDownLatch(1)
        val allowCloseLatch = CountDownLatch(1)
        try {
            val accepted = coordinator.start(
                taskFactory = { token ->
                    Runnable {
                        if (!coordinator.markStarted(token)) return@Runnable
                        try {
                            workRuns.incrementAndGet()
                            startedLatch.countDown()
                            try {
                                allowCloseLatch.await(10, TimeUnit.SECONDS)
                            } catch (interrupted: InterruptedException) {
                                // onStopJob interrupted the work. Signal the closing
                                // phase, then hold here (absorbing any repeats) until
                                // the test releases us, so the guard assertions below
                                // cannot race the worker's finally.
                                closingLatch.countDown()
                                var released = false
                                while (!released) {
                                    try {
                                        released = allowCloseLatch.await(50, TimeUnit.MILLISECONDS)
                                    } catch (_: InterruptedException) {
                                        // Keep waiting for the deterministic release.
                                    }
                                }
                            }
                        } finally {
                            coordinator.finish(token)
                        }
                    }
                },
                submit = { runnable -> executor.submit(runnable) },
                onFinish = { finishes.incrementAndGet() }
            )
            assertTrue(accepted)
            assertTrue("worker started", startedLatch.await(10, TimeUnit.SECONDS))

            // Stop during execution: interrupt only; the worker's finally must
            // remain the sole completion path so the guard cannot be released early.
            assertTrue(coordinator.stop())
            assertTrue(
                "worker reached closing phase after interrupt",
                closingLatch.await(10, TimeUnit.SECONDS)
            )
            assertEquals("no finish while worker still closing", 0, finishes.get())
            assertTrue("guard still held while worker closing", coordinator.isBusy)

            val rejected = coordinator.start(
                taskFactory = { token -> Runnable { coordinator.finish(token) } },
                submit = { runnable -> executor.submit(runnable) },
                onFinish = { finishes.incrementAndGet() }
            )
            assertFalse("overlapping run rejected", rejected)

            allowCloseLatch.countDown()
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (coordinator.isBusy && System.nanoTime() < deadline) {
                Thread.sleep(10)
            }
            assertEquals("stopped run never calls jobFinished", 0, finishes.get())
            assertEquals(1, workRuns.get())
            assertFalse("guard released by worker finally", coordinator.isBusy)
        } finally {
            allowCloseLatch.countDown()
            closingLatch.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun jobFinishedIsReportedOnceForAnUnstoppedRun() {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = FakeSubmitter()
        val finishes = AtomicInteger(0)
        val workRuns = AtomicInteger(0)

        val accepted = coordinator.start(
            taskFactory = { token ->
                Runnable {
                    if (!coordinator.markStarted(token)) return@Runnable
                    try {
                        workRuns.incrementAndGet()
                    } finally {
                        coordinator.finish(token)
                    }
                }
            },
            submit = submitter::submit,
            onFinish = { finishes.incrementAndGet() }
        )
        assertTrue(accepted)

        submitter.runAll()

        assertEquals(1, workRuns.get())
        assertEquals("an unstopped run reports jobFinished exactly once", 1, finishes.get())
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun lifecycleStopWhileRunningThenReleaseFinishesWithoutJobFinished() {
        // Full onStartJob -> onStopJob -> worker cleanup order for one run.
        val coordinator = ScheduledBackupRunCoordinator()
        val executor = Executors.newSingleThreadExecutor()
        val finishes = AtomicInteger(0)
        val startedLatch = CountDownLatch(1)
        val interruptedLatch = CountDownLatch(1)
        val releaseLatch = CountDownLatch(1)
        try {
            assertTrue(
                coordinator.start(
                    taskFactory = { token ->
                        Runnable {
                            if (!coordinator.markStarted(token)) return@Runnable
                            try {
                                startedLatch.countDown()
                                releaseLatch.await(10, TimeUnit.SECONDS)
                            } catch (_: InterruptedException) {
                                interruptedLatch.countDown()
                                // Cleanup keeps the guard until the worker's finally runs.
                                Thread.sleep(200)
                            } finally {
                                coordinator.finish(token)
                            }
                        }
                    },
                    submit = { runnable -> executor.submit(runnable) },
                    onFinish = { finishes.incrementAndGet() }
                )
            )
            assertTrue(startedLatch.await(10, TimeUnit.SECONDS))

            assertTrue(coordinator.stop())
            assertTrue(interruptedLatch.await(10, TimeUnit.SECONDS))
            assertEquals("onStopJob must not call jobFinished", 0, finishes.get())

            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (coordinator.isBusy && System.nanoTime() < deadline) Thread.sleep(10)
            assertFalse("worker cleanup released the guard", coordinator.isBusy)
            assertEquals("still no jobFinished after cleanup", 0, finishes.get())

            // The next accepted run reports jobFinished exactly once, so the stop did not leak state.
            assertTrue(
                coordinator.start(
                    taskFactory = { token -> Runnable { coordinator.markStarted(token); coordinator.finish(token) } },
                    submit = { runnable -> executor.submit(runnable) },
                    onFinish = { finishes.incrementAndGet() }
                )
            )
            val nextDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (finishes.get() == 0 && System.nanoTime() < nextDeadline) Thread.sleep(10)
            assertEquals(1, finishes.get())
            assertFalse(coordinator.isBusy)
        } finally {
            releaseLatch.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun duplicateStartIsRejectedAndFirstRunFinishesExactlyOnce() {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = FakeSubmitter()
        val finishes = AtomicInteger(0)
        val workRuns = AtomicInteger(0)

        fun task(token: Long) = Runnable {
            if (!coordinator.markStarted(token)) return@Runnable
            try {
                workRuns.incrementAndGet()
            } finally {
                coordinator.finish(token)
            }
        }

        assertTrue(coordinator.start(::task, submitter::submit) { finishes.incrementAndGet() })
        assertFalse(
            "second start while first is queued must be rejected",
            coordinator.start(::task, submitter::submit) { finishes.incrementAndGet() }
        )
        assertEquals("only one task queued", 1, submitter.submitted.size)

        submitter.runAll()
        assertEquals(1, workRuns.get())
        assertEquals(1, finishes.get())
        assertFalse(coordinator.isBusy)
    }
}
