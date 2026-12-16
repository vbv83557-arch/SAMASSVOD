package com.samavod.vod

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Batch 7 task 6: finish/reschedule/rollback paths of the scheduled backup
 * that ScheduledBackupServiceTest and ScheduledBackupConstraintsTest do not
 * already pin. These tests document current behaviour; where a behaviour is
 * a policy question (no reschedule after a failed backup, a promoted file
 * left behind when history recording fails) the test name says so instead
 * of silently blessing it.
 *
 * The coordinator's onFinish is the service's jobFinished(params,
 * wantsReschedule) call, so "finishes" below counts jobFinished
 * invocations. Which wantsReschedule value each outcome produces is
 * pinned by ScheduledBackupRescheduleTest (batch 8 task 2); the helper
 * below finishes with the coordinator default (false).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduledBackupFinishPathsTest {

    /** Captures submissions; the test decides when (and whether) they run. */
    private class CapturingSubmitter {
        val submitted = mutableListOf<Runnable>()

        fun submit(runnable: Runnable): Future<*> {
            submitted += runnable
            return object : Future<Unit> {
                @Volatile private var cancelled = false
                override fun cancel(mayInterruptIfRunning: Boolean): Boolean {
                    if (cancelled) return false
                    cancelled = true
                    return true
                }
                override fun isCancelled(): Boolean = cancelled
                override fun isDone(): Boolean = cancelled
                override fun get(): Unit = Unit
                override fun get(timeout: Long, unit: TimeUnit): Unit = Unit
            }
        }

        fun runAll() {
            submitted.toList().forEach { it.run() }
        }
    }

    private fun worker(
        coordinator: ScheduledBackupRunCoordinator,
        body: () -> Unit = {}
    ): (Long) -> Runnable = { token ->
        Runnable {
            if (!coordinator.markStarted(token)) return@Runnable
            try {
                body()
            } finally {
                coordinator.finish(token)
            }
        }
    }

    @Test
    fun submitFailureReleasesGuardWithoutJobFinishedAndLaterRunIsAccepted() {
        // e.g. executor already shut down by onDestroy: coordinator.start
        // returns false, so onStartJob owes no jobFinished for this run.
        val coordinator = ScheduledBackupRunCoordinator()
        val finishes = AtomicInteger(0)

        val accepted = coordinator.start(
            taskFactory = worker(coordinator),
            submit = { throw RejectedExecutionException("executor shut down") },
            onFinish = { finishes.incrementAndGet() }
        )

        assertFalse("rejected submission is not accepted", accepted)
        assertFalse("guard released after submit failure", coordinator.isBusy)
        assertEquals("no jobFinished owed for a run that never started", 0, finishes.get())

        val submitter = CapturingSubmitter()
        assertTrue(
            "a later run is accepted after submit failure",
            coordinator.start(worker(coordinator), submitter::submit) { finishes.incrementAndGet() }
        )
        submitter.runAll()
        assertEquals(1, finishes.get())
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun taskFactoryFailureReleasesGuardWithoutJobFinished() {
        val coordinator = ScheduledBackupRunCoordinator()
        val finishes = AtomicInteger(0)

        val accepted = coordinator.start(
            taskFactory = { throw IllegalStateException("cannot build task") },
            submit = CapturingSubmitter()::submit,
            onFinish = { finishes.incrementAndGet() }
        )

        assertFalse(accepted)
        assertFalse(coordinator.isBusy)
        assertEquals(0, finishes.get())
    }

    @Test
    fun workerFailureStillReportsJobFinishedExactlyOnce() {
        // The service catches backup exceptions and its finally still calls
        // finish() exactly once. Since batch 8 task 2 that finish carries
        // wantsReschedule=true for a transient failure (pinned in
        // ScheduledBackupRescheduleTest); here only the exactly-once
        // jobFinished reporting is pinned.
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val finishes = AtomicInteger(0)

        assertTrue(
            coordinator.start(
                taskFactory = worker(coordinator) {
                    try {
                        throw IOException("injected backup failure")
                    } catch (_: IOException) {
                        // Mirrors ScheduledBackupService catching Exception.
                    }
                },
                submit = submitter::submit,
                onFinish = { finishes.incrementAndGet() }
            )
        )
        submitter.runAll()

        assertEquals("failed run still finishes exactly once", 1, finishes.get())
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun staleFinishFromStoppedRunDoesNotReleaseLaterRun() {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val finishes = AtomicInteger(0)
        var firstToken = -1L

        assertTrue(
            coordinator.start(
                taskFactory = { token ->
                    firstToken = token
                    worker(coordinator)(token)
                },
                submit = submitter::submit,
                onFinish = { finishes.incrementAndGet() }
            )
        )
        // Stopped before the worker began: guard released by stop().
        assertTrue(coordinator.stop())
        assertFalse(coordinator.isBusy)

        assertTrue(
            coordinator.start(worker(coordinator), submitter::submit) {
                finishes.incrementAndGet()
            }
        )
        assertTrue(coordinator.isBusy)

        // A late finish carrying the stopped run's token must not release
        // the new run's guard or report jobFinished for it.
        coordinator.finish(firstToken)
        assertTrue("later run still owns the guard", coordinator.isBusy)
        assertEquals(0, finishes.get())

        submitter.runAll()
        assertEquals("only the later run reports jobFinished", 1, finishes.get())
        assertFalse(coordinator.isBusy)

        // Double finish of the completed run is also a no-op.
        coordinator.finish(firstToken)
        assertEquals(1, finishes.get())
    }

    @Test
    fun stopWhenIdleOrAfterFinishReturnsFalseAndReportsNothing() {
        // Note: ScheduledBackupService.onStopJob feeds this result into
        // scheduledBackupStopWantsReschedule, so an idle stop no longer
        // requests a reschedule (batch 8 task 3).
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val finishes = AtomicInteger(0)

        assertFalse("stop with no run", coordinator.stop())
        assertEquals(0, finishes.get())

        assertTrue(
            coordinator.start(worker(coordinator), submitter::submit) {
                finishes.incrementAndGet()
            }
        )
        submitter.runAll()
        assertEquals(1, finishes.get())

        assertFalse("stop after the run already finished", coordinator.stop())
        assertEquals("no extra jobFinished", 1, finishes.get())
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun throwingFinishActionStillReleasesGuard() {
        // If jobFinished itself throws, the guard must already be released
        // (finish() clears state before invoking the action), so the next
        // periodic run is not blocked forever.
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()

        assertTrue(
            coordinator.start(worker(coordinator), submitter::submit) {
                throw IllegalStateException("jobFinished failed")
            }
        )
        assertThrows(IllegalStateException::class.java) { submitter.runAll() }
        assertFalse("guard released despite throwing finish action", coordinator.isBusy)

        val finishes = AtomicInteger(0)
        assertTrue(
            coordinator.start(worker(coordinator), submitter::submit) {
                finishes.incrementAndGet()
            }
        )
        submitter.submitted.last().run()
        assertEquals(1, finishes.get())
    }

    private val rawBackup =
        """{"backupId":"batch7-task6","createdAt":1,"sha256":"00"}"""

    @Test
    fun validationFailureDoesNotWriteOrRecord() {
        val directory = Files.createTempDirectory("samavod-scheduled-validate").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            var writeCalled = false
            var recordCalled = false

            assertThrows(IllegalArgumentException::class.java) {
                persistScheduledBackup(
                    raw = rawBackup,
                    destination = destination,
                    validate = { throw IllegalArgumentException("invalid backup") },
                    write = { target, bytes ->
                        writeCalled = true
                        AtomicBackupFileWriter.write(target, bytes)
                    },
                    record = { recordCalled = true }
                )
            }

            assertFalse("no write after failed validation", writeCalled)
            assertFalse("no history after failed validation", recordCalled)
            assertFalse(destination.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun writerReturningMissingFileIsNotRecorded() {
        val directory = Files.createTempDirectory("samavod-scheduled-missing").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            var recordCalled = false

            val failure = assertThrows(IOException::class.java) {
                persistScheduledBackup(
                    raw = rawBackup,
                    destination = destination,
                    validate = {},
                    // Returns normally but leaves no file behind.
                    write = { target, _ -> target },
                    record = { recordCalled = true }
                )
            }

            assertEquals("Backup file verification failed after write", failure.message)
            assertFalse("missing file is never recorded", recordCalled)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun recordFailureRollsBackPromotedFileInsteadOfLeavingOrphan() {
        // Batch 8 task 3: if recording history fails after the file was
        // promoted, the exception propagates (so the run is reported as
        // failed) and the unrecorded file is removed instead of staying
        // on disk as an orphan no history entry points at.
        val directory = Files.createTempDirectory("samavod-scheduled-record").toFile()
        try {
            val destination = File(directory, "scheduled.json")

            val failure = assertThrows(IOException::class.java) {
                persistScheduledBackup(
                    raw = rawBackup,
                    destination = destination,
                    validate = {},
                    write = { target, bytes -> AtomicBackupFileWriter.write(target, bytes) },
                    record = { throw IOException("injected history failure") }
                )
            }

            assertEquals("injected history failure", failure.message)
            assertFalse("unrecorded promoted file is rolled back", destination.exists())
            assertTrue(
                "no orphan files remain",
                directory.listFiles().isNullOrEmpty()
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun verificationFailureRemovesTruncatedFile() {
        val directory = Files.createTempDirectory("samavod-scheduled-truncated").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            var recordCalled = false

            assertThrows(IOException::class.java) {
                persistScheduledBackup(
                    raw = rawBackup,
                    destination = destination,
                    validate = {},
                    // Returns normally but leaves a truncated file behind.
                    write = { target, _ ->
                        target.writeText("{}")
                        target
                    },
                    record = { recordCalled = true }
                )
            }

            assertFalse(recordCalled)
            assertFalse("truncated file is removed", destination.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun periodAlreadyDoneOnlyWithinHalfIntervalAfterSuccess() {
        val daily = BackupScheduler.DAILY
        val lastSuccess = 10L * daily

        assertFalse(
            "no recorded success yet",
            isScheduledBackupPeriodAlreadyDone(0L, lastSuccess, daily)
        )
        assertTrue(
            "redelivery minutes later is the same period",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess + 60_000L, daily)
        )
        assertTrue(
            "just inside half the interval is still the same period",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess + daily / 2 - 1, daily)
        )
        assertFalse(
            "half the interval later a new period may run",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess + daily / 2, daily)
        )
        assertFalse(
            "a full interval later is the next period",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess + daily, daily)
        )
        assertFalse(
            "disabled interval never dedupes",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess + 1L, 0L)
        )
        assertFalse(
            "backwards clock never suppresses a run",
            isScheduledBackupPeriodAlreadyDone(lastSuccess, lastSuccess - 1L, daily)
        )
    }

    @Test
    fun stopWantsRescheduleOnlyForStoppedRunWithEnabledSchedule() {
        assertTrue(scheduledBackupStopWantsReschedule(true, BackupScheduler.DAILY))
        assertFalse(
            "idle/already-finished stop manufactures no redelivery",
            scheduledBackupStopWantsReschedule(false, BackupScheduler.DAILY)
        )
        assertFalse(
            "disabled schedule is not rescheduled",
            scheduledBackupStopWantsReschedule(true, 0L)
        )
        assertFalse(scheduledBackupStopWantsReschedule(false, 0L))
    }
}
