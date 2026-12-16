package com.samavod.vod

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
 * constraints and of any explicit backoff criteria; changing a constraint
 * should be a deliberate edit here as well.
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

        // No setBackoffCriteria call: platform defaults apply to any
        // reschedule requested via onStopJob returning true.
        assertEquals(JobInfo.BACKOFF_POLICY_EXPONENTIAL, job.backoffPolicy)
        assertEquals(30_000L, job.initialBackoffMillis)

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
    fun ensureLeavesExistingJobUntouchedEvenIfPreferenceChanged() {
        // Documents current behaviour: ensure() only fills a missing job; it
        // never reconciles a pending job whose interval no longer matches
        // the stored preference.
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.WEEKLY))
        prefs.edit()
            .putLong(BackupScheduler.PREF_INTERVAL, BackupScheduler.DAILY)
            .commit()

        BackupScheduler.ensure(context)

        assertEquals(BackupScheduler.WEEKLY, onlyPendingJob().intervalMillis)
    }

    @Test
    fun ensureWithDisabledPreferenceDoesNotCancelExistingJob() {
        // Documents current behaviour: a zero preference makes ensure() a
        // no-op; the pending periodic job survives (onStartJob then returns
        // false without backing up) until setInterval(0) cancels it.
        assertTrue(BackupScheduler.setInterval(context, BackupScheduler.DAILY))
        prefs.edit().putLong(BackupScheduler.PREF_INTERVAL, 0L).commit()

        BackupScheduler.ensure(context)

        assertNotNull(scheduler.getPendingJob(73104))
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
}
