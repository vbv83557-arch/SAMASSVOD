package com.samavod.vod

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pins the actual JobInfo constraints built by [BackupScheduler.setInterval]
 * (ScheduledBackupService.kt) without touching MainActivity. These tests
 * document current behaviour, including the absence of network/charging/idle
 * constraints and the explicit exponential retry backoff criteria;
 * changing a constraint should be a deliberate edit here as well.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduledBackupConstraintsTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private val scheduler: JobScheduler
        get() = context.getSystemService(JobScheduler::class.java)

    private val prefs
        get() = context.getSharedPreferences("samavod_settings", 0)

    @Before
    fun setUp() {
        scheduler.cancelAll()
        prefs.edit().clear().commit()
    }

    @After
    fun tearDown() {
        scheduler.cancelAll()
        prefs.edit().clear().commit()
    }

    private fun onlyPendingJob(): JobInfo {
        val pending = scheduler.allPendingJobs
        assertEquals("exactly one scheduled backup job", 1, pending.size)
        return pending.single()
    }

    @Test
    fun dailyJobHasOnlyPersistedBatteryNotLowPeriodicConstraints() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))

        val job = onlyPendingJob()
        assertEquals(73104, job.id)
        assertEquals(
            ScheduledBackupService::class.java.name,
            job.service.className
        )
        assertTrue("persisted across reboot", job.isPersisted)
        assertTrue("battery must not be low", job.isRequireBatteryNotLow)
        // No other constraint is set today: the backup is a local export, so
        // in particular there is no network requirement.
        assertFalse("no charging requirement", job.isRequireCharging)
        assertFalse("no device-idle requirement", job.isRequireDeviceIdle)
        assertFalse("no storage-not-low requirement", job.isRequireStorageNotLow)
        assertEquals(JobInfo.NETWORK_TYPE_NONE, job.networkType)

        assertTrue(job.isPeriodic)
        assertEquals(BackupScheduler.DAILY, job.intervalMillis)
        assertTrue(
            "flex window within the period",
            job.flexMillis in 1..job.intervalMillis
        )
        assertEquals(0L, job.minLatencyMillis)
        assertEquals(0L, job.maxExecutionDelayMillis)

        // Explicit backoff criteria (batch 11 tasks 102+103): a transient
        // failure reschedules via jobFinished/onStopJob with a 30-minute
        // exponential backoff, not the 30-second platform default.
        assertEquals(JobInfo.BACKOFF_POLICY_EXPONENTIAL, job.backoffPolicy)
        assertEquals(BackupScheduler.BACKOFF_INITIAL_MS, job.initialBackoffMillis)

        assertEquals(
            BackupScheduler.DAILY,
            prefs.getLong(BackupScheduler.PREF_INTERVAL, 0L)
        )
    }

    @Test
    fun weeklyReplacesDailyUnderSameJobId() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.WEEKLY))

        val job = onlyPendingJob()
        assertEquals(73104, job.id)
        assertTrue(job.isPeriodic)
        assertEquals(BackupScheduler.WEEKLY, job.intervalMillis)
        assertEquals(
            BackupScheduler.WEEKLY,
            prefs.getLong(BackupScheduler.PREF_INTERVAL, 0L)
        )
    }

    @Test
    fun zeroAndNegativeIntervalsCancelPendingJob() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        assertTrue(BackupScheduler.setInterval(context, 0L))
        assertTrue("job cancelled", scheduler.allPendingJobs.isEmpty())
        assertEquals(0L, prefs.getLong(BackupScheduler.PREF_INTERVAL, 0L))

        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        assertTrue(BackupScheduler.setInterval(context, -1L))
        assertTrue("job cancelled", scheduler.allPendingJobs.isEmpty())
        assertEquals(-1L, prefs.getLong(BackupScheduler.PREF_INTERVAL, 0L))
    }

    @Test
    fun ensureSchedulesFromPersistedPreferenceWhenNothingPending() {
        prefs.edit()
            .putLong(BackupScheduler.PREF_INTERVAL, BackupScheduler.WEEKLY)
            .commit()

        BackupScheduler.ensure(context)

        val job = onlyPendingJob()
        assertEquals(73104, job.id)
        assertEquals(BackupScheduler.WEEKLY, job.intervalMillis)
        assertTrue(job.isPersisted)
        assertTrue(job.isRequireBatteryNotLow)
    }

    @Test
    fun ensureReconcilesExistingJobWhenPreferenceChanged() {
        // Batch 8 task 4: ensure() reconciles, not just fills a missing
        // job — a pending job whose interval no longer matches the stored
        // preference is rescheduled to the preference.
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.WEEKLY))
        prefs.edit()
            .putLong(BackupScheduler.PREF_INTERVAL, BackupScheduler.DAILY)
            .commit()

        BackupScheduler.ensure(context)

        assertEquals(BackupScheduler.DAILY, onlyPendingJob().intervalMillis)
    }

    @Test
    fun ensureWithDisabledPreferenceCancelsExistingJob() {
        // Batch 8 task 4: a zero preference cancels a leftover pending job
        // instead of leaving it to fire and return false every period.
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        prefs.edit().putLong(BackupScheduler.PREF_INTERVAL, 0L).commit()

        BackupScheduler.ensure(context)

        assertTrue("leftover job cancelled", scheduler.allPendingJobs.isEmpty())
    }

    @Test
    fun ensureActionCoversMissingMatchingMismatchedAndDisabled() {
        val daily = BackupScheduler.DAILY
        val weekly = BackupScheduler.WEEKLY
        val minPeriod = 15L * 60 * 1000

        assertEquals(
            ScheduledBackupEnsureAction.SCHEDULE,
            scheduledBackupEnsureAction(daily, null as Long?, minPeriod)
        )
        assertEquals(
            ScheduledBackupEnsureAction.NONE,
            scheduledBackupEnsureAction(daily, daily, minPeriod)
        )
        assertEquals(
            ScheduledBackupEnsureAction.SCHEDULE,
            scheduledBackupEnsureAction(daily, weekly, minPeriod)
        )
        assertEquals(
            ScheduledBackupEnsureAction.CANCEL,
            scheduledBackupEnsureAction(0L, daily, minPeriod)
        )
        assertEquals(
            ScheduledBackupEnsureAction.NONE,
            scheduledBackupEnsureAction(0L, null as Long?, minPeriod)
        )
        // A job clamped to the platform minimum already matches a smaller
        // preference and must not be rescheduled on every app start.
        assertEquals(
            ScheduledBackupEnsureAction.NONE,
            scheduledBackupEnsureAction(60_000L, minPeriod, minPeriod)
        )
    }

@Test
    fun ensureRetrofitsBackoffOntoLegacyPendingJob() {
        // Batch 11 task 103: a job scheduled by an older build (same
        // interval, platform-default 30s backoff) must be reconciled by
        // ensure(), not left with the old spec until the user happens to
        // change the interval.
        prefs.edit()
            .putLong(BackupScheduler.PREF_INTERVAL, BackupScheduler.DAILY)
            .commit()
        val legacy = JobInfo.Builder(
            73104,
            ComponentName(context, ScheduledBackupService::class.java)
        )
            .setPersisted(true)
            .setRequiresBatteryNotLow(true)
            .setPeriodic(BackupScheduler.DAILY)
            .build()
        assertEquals(JobScheduler.RESULT_SUCCESS, scheduler.schedule(legacy))
        assertEquals(30_000L, onlyPendingJob().initialBackoffMillis)

        BackupScheduler.ensure(context)

        val job = onlyPendingJob()
        assertEquals(BackupScheduler.DAILY, job.intervalMillis)
        assertEquals(JobInfo.BACKOFF_POLICY_EXPONENTIAL, job.backoffPolicy)
        assertEquals(BackupScheduler.BACKOFF_INITIAL_MS, job.initialBackoffMillis)
        assertTrue(job.isPersisted)
        assertTrue(job.isRequireBatteryNotLow)
    }

    @Test
    fun ensureActionReschedulesOnAnyStaleSpecField() {
        val daily = BackupScheduler.DAILY
        val minPeriod = 15L * 60 * 1000
        val current = ScheduledBackupPendingJob(
            intervalMs = daily,
            isPersisted = true,
            requiresBatteryNotLow = true,
            backoffPolicy = JobInfo.BACKOFF_POLICY_EXPONENTIAL,
            initialBackoffMs = BackupScheduler.BACKOFF_INITIAL_MS,
            serviceClassName = ScheduledBackupService::class.java.name
        )
        assertEquals(
            ScheduledBackupEnsureAction.NONE,
            scheduledBackupEnsureAction(daily, current, minPeriod)
        )
        // Each stale field alone forces exactly one reconciling reschedule.
        val stale = listOf(
            current.copy(initialBackoffMs = 30_000L),
            current.copy(backoffPolicy = JobInfo.BACKOFF_POLICY_LINEAR),
            current.copy(isPersisted = false),
            current.copy(requiresBatteryNotLow = false),
            current.copy(serviceClassName = "com.example.OldBackupService"),
            current.copy(serviceClassName = null),
            current.copy(intervalMs = BackupScheduler.WEEKLY)
        )
        for (pending in stale) {
            assertEquals(
                "stale spec reschedules: $pending",
                ScheduledBackupEnsureAction.SCHEDULE,
                scheduledBackupEnsureAction(daily, pending, minPeriod)
            )
        }
        assertEquals(
            ScheduledBackupEnsureAction.SCHEDULE,
            scheduledBackupEnsureAction(daily, null as ScheduledBackupPendingJob?, minPeriod)
        )
        assertEquals(
            ScheduledBackupEnsureAction.CANCEL,
            scheduledBackupEnsureAction(0L, current, minPeriod)
        )
    }

    @Test
    fun intervalChangePersistsPreferenceOnlyAfterSchedulingSucceeds() {
        val events = mutableListOf<String>()

        val accepted = applyScheduledBackupIntervalChange(
            intervalMs = BackupScheduler.DAILY,
            schedule = { events += "schedule"; true },
            cancel = { events += "cancel" },
            persist = { events += "persist:$it"; true }
        )

        assertTrue(accepted)
        assertEquals(listOf("schedule", "persist:${BackupScheduler.DAILY}"), events)

        events.clear()
        val rejected = applyScheduledBackupIntervalChange(
            intervalMs = BackupScheduler.WEEKLY,
            schedule = { events += "schedule"; false },
            cancel = { events += "cancel" },
            persist = { events += "persist:$it"; true }
        )

        assertFalse("rejected schedule reports failure", rejected)
        assertEquals(
            "preference is never written for a rejected schedule",
            listOf("schedule"),
            events
        )
    }

    @Test
    fun intervalChangeCancelAndPersistFailurePaths() {
        val events = mutableListOf<String>()

        assertTrue(
            applyScheduledBackupIntervalChange(
                intervalMs = 0L,
                schedule = { events += "schedule"; true },
                cancel = { events += "cancel" },
                persist = { events += "persist:$it"; true }
            )
        )
        assertEquals(listOf("cancel", "persist:0"), events)

        // Schedule accepted but preference commit failed: reported as
        // failure; ensure() reconciles the divergence on its next run.
        assertFalse(
            applyScheduledBackupIntervalChange(
                intervalMs = BackupScheduler.DAILY,
                schedule = { true },
                cancel = {},
                persist = { false }
            )
        )
    }

    @Test
    fun scheduledBackupFileNameIsUniqueWithinSameMillisecond() {
        val first = scheduledBackupFileName(1_700_000_000_000L, "id-a")
        val second = scheduledBackupFileName(1_700_000_000_000L, "id-b")

        assertEquals("samavod-Scheduled-1700000000000-id-a.json", first)
        assertFalse("same millisecond, different names", first == second)
    }

    @Test
    fun guardAndExecutorAreSharedAcrossServiceInstances() {
        // Android may instantiate a second JobService while a run from the
        // first is active; both must share one guard and one executor.
        val first = ScheduledBackupService()
        val second = ScheduledBackupService()
        // A run accepted through the shared guard blocks any second run,
        // whichever service instance asks.
        val coordinator = ScheduledBackupService.sharedCoordinator
        var acceptedToken = -1L
        try {
            assertTrue(
                coordinator.start(
                    taskFactory = { token ->
                        acceptedToken = token
                        Runnable {}
                    },
                    submit = { runnable ->
                        java.util.concurrent.CompletableFuture.completedFuture(runnable)
                    },
                    onFinish = {}
                )
            )
            assertTrue(coordinator.isBusy)
            assertFalse(
                "second concurrent run is rejected by the shared guard",
                coordinator.start(
                    taskFactory = { Runnable {} },
                    submit = { runnable ->
                        java.util.concurrent.CompletableFuture.completedFuture(runnable)
                    },
                    onFinish = {}
                )
            )
        } finally {
            coordinator.finish(acceptedToken)
        }
        assertFalse(coordinator.isBusy)
        val executor = ScheduledBackupService.sharedExecutor()
        assertTrue(executor === ScheduledBackupService.sharedExecutor())

        // Destroying one instance must not shut the shared executor down
        // for the next instance.
        first.onDestroy()
        second.onDestroy()
        assertFalse("shared executor survives onDestroy", executor.isShutdown)
        assertTrue(executor === ScheduledBackupService.sharedExecutor())
    }

    @Test
    fun setIntervalItselfDoesNotValidateIntervalValues() {
        // Interval validation (daily/weekly only) lives in SettingsPolicy /
        // callers, not in BackupScheduler: an arbitrary positive value is
        // stored verbatim and handed to JobScheduler (which clamps periodic
        // intervals to its platform minimum).
        assertTrue(BackupScheduler.setInterval(context, 60_000L))

        assertEquals(60_000L, prefs.getLong(BackupScheduler.PREF_INTERVAL, 0L))
        assertTrue(onlyPendingJob().isPeriodic)
    }

    @Test
    fun disablingSchedulePersistsOffAndCancelsJobTogether() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        assertTrue(BackupScheduler.setInterval(context, 0L))

        // Preference and registered job must agree on "off" so a later
        // ensure() cannot resurrect a schedule the user disabled.
        assertEquals(0L, prefs.getLong(BackupScheduler.PREF_INTERVAL, -1L))
        assertTrue(scheduler.allPendingJobs.isEmpty())
        BackupScheduler.ensure(context)
        assertTrue(scheduler.allPendingJobs.isEmpty())
    }

    @Test
    fun resyncCancelsPendingJobWhenRestoredPreferenceIsOff() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        prefs.edit().putLong(BackupScheduler.PREF_INTERVAL, 0L).commit()

        assertTrue(BackupScheduler.resync(context))

        assertTrue("restored off cancels the job", scheduler.allPendingJobs.isEmpty())
    }

    @Test
    fun resyncReplacesPendingJobPeriodFromRestoredPreference() {
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.WEEKLY))
        prefs.edit().putLong(BackupScheduler.PREF_INTERVAL, BackupScheduler.DAILY).commit()

        assertTrue(BackupScheduler.resync(context))

        assertEquals(BackupScheduler.DAILY, onlyPendingJob().intervalMillis)
    }

    @Test
    fun wrongTypedIntervalDisablesScheduleInsteadOfThrowing() {
        prefs.edit().putString(BackupScheduler.PREF_INTERVAL, "daily").commit()

        assertEquals(0L, BackupScheduler.interval(context))
        BackupScheduler.ensure(context)
        assertTrue(scheduler.allPendingJobs.isEmpty())
        assertTrue(BackupScheduler.resync(context))
        assertTrue(scheduler.allPendingJobs.isEmpty())
    }
}
