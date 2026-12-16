package com.samavod.vod

import java.io.IOException
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Batch 8 task 2: a transient scheduled-backup failure asks JobScheduler to
 * reschedule with backoff (jobFinished wantsReschedule=true) instead of
 * waiting silently for the next periodic window. A disabled interval is
 * permanent and never reschedules; success never reschedules either, the
 * periodic job carries the next run. The coordinator's onFinish boolean is
 * exactly the service's jobFinished(params, wantsReschedule) argument.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduledBackupRescheduleTest {

    /** Captures submissions; the test decides when they run. */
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

    /**
     * Mirrors the service worker: run the body, remember whether it failed,
     * then finish once with the reschedule decision for the interval as read
     * at finish time.
     */
    private fun runBackup(
        intervalAtFinishMs: Long,
        body: () -> Unit
    ): List<Boolean> {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val wantsRescheduleCalls = mutableListOf<Boolean>()
        val accepted = coordinator.start(
            taskFactory = { token ->
                Runnable {
                    if (!coordinator.markStarted(token)) return@Runnable
                    var failure: Throwable? = null
                    try {
                        body()
                    } catch (error: Throwable) {
                        failure = error
                    } finally {
                        coordinator.finish(
                            token,
                            scheduledBackupWantsReschedule(
                                scheduledBackupOutcome(intervalAtFinishMs, failure)
                            )
                        )
                    }
                }
            },
            submit = submitter::submit,
            onFinish = { wantsReschedule -> wantsRescheduleCalls += wantsReschedule }
        )
        assertTrue("run accepted", accepted)
        submitter.runAll()
        assertFalse("guard released", coordinator.isBusy)
        return wantsRescheduleCalls
    }

    @Test
    fun outcomeClassificationDistinguishesPermanentFromTransient() {
        assertEquals(
            ScheduledBackupOutcome.SUCCESS,
            scheduledBackupOutcome(BackupScheduler.DAILY, failed = false)
        )
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(BackupScheduler.DAILY, failed = true)
        )
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(BackupScheduler.WEEKLY, failed = true)
        )
        // Disabled interval is permanent whether or not the run also failed.
        assertEquals(
            ScheduledBackupOutcome.PERMANENT_FAILURE,
            scheduledBackupOutcome(0L, failed = true)
        )
        assertEquals(
            ScheduledBackupOutcome.PERMANENT_FAILURE,
            scheduledBackupOutcome(0L, failed = false)
        )
        assertEquals(
            ScheduledBackupOutcome.PERMANENT_FAILURE,
            scheduledBackupOutcome(-1L, failed = true)
        )
    }

    @Test
    fun onlyTransientFailureWantsReschedule() {
        assertTrue(scheduledBackupWantsReschedule(ScheduledBackupOutcome.TRANSIENT_FAILURE))
        assertFalse(scheduledBackupWantsReschedule(ScheduledBackupOutcome.SUCCESS))
        assertFalse(scheduledBackupWantsReschedule(ScheduledBackupOutcome.PERMANENT_FAILURE))
    }

    @Test
    fun transientFailureFinishesWithRescheduleRequest() {
        val calls = runBackup(BackupScheduler.DAILY) {
            throw IOException("injected transient backup failure")
        }
        assertEquals(listOf(true), calls)
    }

    @Test
    fun successPathIsUnchangedAndDoesNotReschedule() {
        var bodyRan = false
        val calls = runBackup(BackupScheduler.DAILY) { bodyRan = true }
        assertTrue(bodyRan)
        assertEquals(listOf(false), calls)
    }

    @Test
    fun failureAfterIntervalDisabledMidRunDoesNotReschedule() {
        // The interval is re-read at finish time: disabling scheduled backups
        // while a run is in flight makes its failure permanent.
        val calls = runBackup(intervalAtFinishMs = 0L) {
            throw IOException("injected failure after disable")
        }
        assertEquals(listOf(false), calls)
    }

    @Test
    fun stoppedRunReportsNoJobFinishedEvenWhenItWouldReschedule() {
        // onStopJob already owns the reschedule decision (the service returns
        // true there); a stopped worker must never also call jobFinished.
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val calls = mutableListOf<Boolean>()
        assertTrue(
            coordinator.start(
                taskFactory = { token ->
                    Runnable {
                        if (!coordinator.markStarted(token)) return@Runnable
                        coordinator.finish(token, wantsReschedule = true)
                    }
                },
                submit = submitter::submit,
                onFinish = { wantsReschedule -> calls += wantsReschedule }
            )
        )
        assertTrue(coordinator.stop())
        submitter.runAll()
        assertEquals(emptyList<Boolean>(), calls)
        assertFalse(coordinator.isBusy)
    }

    @Test
    fun staleFinishCannotRescheduleALaterRun() {
        val coordinator = ScheduledBackupRunCoordinator()
        val submitter = CapturingSubmitter()
        val calls = mutableListOf<Boolean>()
        var firstToken = -1L
        assertTrue(
            coordinator.start(
                taskFactory = { token ->
                    firstToken = token
                    Runnable {
                        if (!coordinator.markStarted(token)) return@Runnable
                        coordinator.finish(token, wantsReschedule = false)
                    }
                },
                submit = submitter::submit,
                onFinish = { wantsReschedule -> calls += wantsReschedule }
            )
        )
        submitter.runAll()
        assertEquals(listOf(false), calls)

        // A late duplicate finish for the completed run, even asking for a
        // reschedule, must not report jobFinished a second time.
        coordinator.finish(firstToken, wantsReschedule = true)
        assertEquals(listOf(false), calls)
    }

    @Test
    fun errorTypedClassificationDistinguishesPermanentFromTransient() {
        // Batch 11 task 102: deterministic failures must not retry forever.
        assertEquals(
            ScheduledBackupOutcome.SUCCESS,
            scheduledBackupOutcome(BackupScheduler.DAILY, null)
        )
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(BackupScheduler.DAILY, IOException("disk busy"))
        )
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(BackupScheduler.DAILY, InterruptedException("stopped"))
        )
        // Unknown exceptions stay transient (bounded by backoff).
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(BackupScheduler.DAILY, RuntimeException("unknown"))
        )
        for (permanent in listOf<Throwable>(
            IllegalArgumentException("Backup is too large"),
            IllegalStateException("no baseline"),
            SecurityException("refused"),
            org.json.JSONException("corrupt"),
            OutOfMemoryError("export too large")
        )) {
            assertEquals(
                permanent.javaClass.simpleName,
                ScheduledBackupOutcome.PERMANENT_FAILURE,
                scheduledBackupOutcome(BackupScheduler.DAILY, permanent)
            )
        }
        // A wrapped permanent failure is still permanent; a wrapped I/O
        // failure is still transient.
        assertEquals(
            ScheduledBackupOutcome.PERMANENT_FAILURE,
            scheduledBackupOutcome(
                BackupScheduler.DAILY,
                RuntimeException("wrap", IllegalArgumentException("too large"))
            )
        )
        assertEquals(
            ScheduledBackupOutcome.TRANSIENT_FAILURE,
            scheduledBackupOutcome(
                BackupScheduler.DAILY,
                RuntimeException("wrap", IOException("disk busy"))
            )
        )
        // Disabled interval stays permanent even for a transient error.
        assertEquals(
            ScheduledBackupOutcome.PERMANENT_FAILURE,
            scheduledBackupOutcome(0L, IOException("disk busy"))
        )
    }

    @Test
    fun permanentFailureFinishesWithoutRescheduleRequest() {
        val calls = runBackup(BackupScheduler.DAILY) {
            throw IllegalArgumentException("Backup is too large")
        }
        assertEquals(listOf(false), calls)
    }

    @Test
    fun errorFailureIsClassifiedInsteadOfFinishingAsSuccess() {
        // An Error escaping the worker used to finish as success.
        val calls = runBackup(BackupScheduler.DAILY) {
            throw OutOfMemoryError("export too large")
        }
        assertEquals(listOf(false), calls)
    }

    @Test
    fun rejectedSubmissionIsDistinguishedFromBusy() {
        val coordinator = ScheduledBackupRunCoordinator()
        val calls = mutableListOf<Boolean>()
        // Executor rejection: no work ran, caller reschedules (transient).
        val rejected = coordinator.startWithResult(
            taskFactory = { Runnable { } },
            submit = { throw java.util.concurrent.RejectedExecutionException("shutdown") },
            onFinish = { calls += it }
        )
        assertEquals(ScheduledBackupStartResult.REJECTED, rejected)
        assertEquals(emptyList<Boolean>(), calls)
        assertFalse("guard released after rejection", coordinator.isBusy)

        // Busy guard: another run owns the backup, this delivery completes.
        val submitter = CapturingSubmitter()
        assertEquals(
            ScheduledBackupStartResult.ACCEPTED,
            coordinator.startWithResult(
                taskFactory = { token ->
                    Runnable {
                        if (!coordinator.markStarted(token)) return@Runnable
                        coordinator.finish(token, wantsReschedule = false)
                    }
                },
                submit = submitter::submit,
                onFinish = { calls += it }
            )
        )
        assertEquals(
            ScheduledBackupStartResult.BUSY,
            coordinator.startWithResult(
                taskFactory = { Runnable { } },
                submit = submitter::submit,
                onFinish = { calls += it }
            )
        )
        submitter.runAll()
        assertEquals(listOf(false), calls)
        assertFalse(coordinator.isBusy)
    }
}
