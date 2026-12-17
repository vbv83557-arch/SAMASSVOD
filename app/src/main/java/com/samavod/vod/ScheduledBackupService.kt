package com.samavod.vod

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import java.util.concurrent.Executors
import org.json.JSONObject

object BackupScheduler {
    const val PREF_INTERVAL = "scheduled_backup_interval"
    const val PREF_LAST_SUCCESS = "scheduled_backup_last_success_ms"
    private const val JOB_ID = 73104
    const val DAILY = 24L * 60 * 60 * 1000
    const val WEEKLY = 7L * DAILY
    const val BACKOFF_INITIAL_MS = 30L * 60 * 1000

    // Serializes setInterval() against ensure() (batch 11 task 103): both
    // read/write the preference and the pending job as a pair, and an
    // interleaving (app-start ensure() racing a settings change, or a
    // settings restore racing either) could persist one interval while
    // JobScheduler holds the other, or let ensure() overwrite a newer
    // preference with the stale interval it read first. The monitor is
    // reentrant, so ensure() may call setInterval() while holding it.
    private val lock = Any()

    fun setInterval(context: Context, intervalMs: Long): Boolean = synchronized(lock) {
        val scheduler = context.getSystemService(JobScheduler::class.java)
            ?: return@synchronized false
        val prefs = context.getSharedPreferences("samavod_settings", 0)
        // Schedule/cancel first and persist only on success (commit, not
        // apply): the stored preference must never claim a schedule
        // JobScheduler rejected, nor lose a schedule it accepted to an
        // unflushed apply() when the process dies.
        applyScheduledBackupIntervalChange(
            intervalMs = intervalMs,
            schedule = {
                val info = JobInfo.Builder(
                    JOB_ID,
                    ComponentName(context, ScheduledBackupService::class.java)
                )
                    .setPersisted(true)
                    .setRequiresBatteryNotLow(true)
                    // Explicit retry backoff for jobFinished(wantsReschedule)
                    // (batch 11 task 102): the platform default starts at
                    // 30s, which would hammer a failing daily/weekly backup
                    // in a tight loop; 30min exponential bounds the retry
                    // rate while still recovering inside the same period.
                    .setBackoffCriteria(BACKOFF_INITIAL_MS, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                    .setPeriodic(intervalMs)
                    .build()
                scheduler.schedule(info) == JobScheduler.RESULT_SUCCESS
            },
            cancel = { scheduler.cancel(JOB_ID) },
            persist = { prefs.edit().putLong(PREF_INTERVAL, it).commit() }
        )
    }

    /**
     * Stored interval, read type-safely: a corrupted/restored value of the
     * wrong SharedPreferences type must disable the schedule, not throw
     * ClassCastException on the startup (ensure) or job-start path. Only the
     * supported daily/weekly values survive normalization.
     */
    fun interval(context: Context): Long {
        val raw = context.getSharedPreferences("samavod_settings", 0).all[PREF_INTERVAL]
        return SettingsPolicy.scheduledBackupIntervalMillis((raw as? Number)?.toLong() ?: 0L)
    }

    /**
     * Reconciles JobScheduler with the stored preference, not just fills a
     * missing job: a disabled preference cancels a leftover pending job, and
     * a pending job whose interval — or whose persisted/battery/backoff/
     * service spec — no longer matches what [setInterval] would build today
     * is rescheduled, so a job scheduled by an older build picks up spec
     * changes (e.g. the explicit retry backoff) instead of keeping the
     * platform defaults until the user next changes the interval. This also
     * self-heals the one non-atomic window left in
     * [setInterval] (schedule accepted but preference commit failed, or the
     * reverse), the next time ensure() runs at app start / settings restore.
     */
    fun ensure(context: Context) {
        synchronized(lock) {
            val interval = interval(context)
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val pending = scheduler.getPendingJob(JOB_ID)
            when (scheduledBackupEnsureAction(
                prefIntervalMs = interval,
                pending = pending?.let {
                    ScheduledBackupPendingJob(
                        intervalMs = it.intervalMillis,
                        isPersisted = it.isPersisted,
                        requiresBatteryNotLow = it.isRequireBatteryNotLow,
                        backoffPolicy = it.backoffPolicy,
                        initialBackoffMs = it.initialBackoffMillis,
                        serviceClassName = it.service.className
                    )
                },
                minPeriodMs = JobInfo.getMinPeriodMillis()
            )) {
                ScheduledBackupEnsureAction.NONE -> Unit
                ScheduledBackupEnsureAction.CANCEL -> scheduler.cancel(JOB_ID)
                ScheduledBackupEnsureAction.SCHEDULE -> setInterval(context, interval)
            }
        }
    }

    /**
     * Reconciles the registered job with the stored preference after a
     * settings restore: unlike ensure(), a restored "off" cancels the
     * pending job and a restored daily/weekly change replaces its period,
     * instead of leaving the pre-restore job registered indefinitely.
     */
    fun resync(context: Context): Boolean = synchronized(lock) {
        val interval = interval(context)
        val prefs = context.getSharedPreferences("samavod_settings", 0)
        if (interval <= 0L && !prefs.contains(PREF_INTERVAL)) {
            // Absent preference already means "off": cancel any leftover job
            // without materializing a 0 value, so a settings restore does
            // not change the exported appSettings snapshot (incremental
            // baseline matching compares it exactly).
            context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
            true
        } else {
            setInterval(context, interval)
        }
    }
}

/**
 * Ordering core of [BackupScheduler.setInterval], separated for tests:
 * JobScheduler is changed first and the preference is persisted only after
 * that succeeds, so a rejected schedule leaves both the previous job and the
 * previous preference untouched. If persisting then fails, false is returned
 * and [BackupScheduler.ensure] reconciles the divergence on its next run.
 */
internal fun applyScheduledBackupIntervalChange(
    intervalMs: Long,
    schedule: () -> Boolean,
    cancel: () -> Unit,
    persist: (Long) -> Boolean
): Boolean {
    if (intervalMs <= 0L) {
        cancel()
        return persist(intervalMs)
    }
    if (!schedule()) return false
    return persist(intervalMs)
}

internal enum class ScheduledBackupEnsureAction { NONE, SCHEDULE, CANCEL }

/** The pending job's spec as [BackupScheduler.ensure] reconciles it. */
internal data class ScheduledBackupPendingJob(
    val intervalMs: Long,
    val isPersisted: Boolean,
    val requiresBatteryNotLow: Boolean,
    val backoffPolicy: Int,
    val initialBackoffMs: Long,
    val serviceClassName: String?
)

/**
 * Reconciliation decision for [BackupScheduler.ensure]. The pending interval
 * is compared against the effective period (JobScheduler clamps periodic
 * intervals to its platform minimum), so a clamped job is not rescheduled —
 * and its period anchor reset — on every app start. The rest of the spec
 * must match what [BackupScheduler.setInterval] builds today for the same
 * reason in reverse: a stale-spec job is rescheduled exactly once, after
 * which it matches and ensure() leaves it (and its anchor) alone.
 */
internal fun scheduledBackupEnsureAction(
    prefIntervalMs: Long,
    pending: ScheduledBackupPendingJob?,
    minPeriodMs: Long
): ScheduledBackupEnsureAction {
    if (prefIntervalMs <= 0L) {
        return if (pending != null) {
            ScheduledBackupEnsureAction.CANCEL
        } else {
            ScheduledBackupEnsureAction.NONE
        }
    }
    if (pending == null) return ScheduledBackupEnsureAction.SCHEDULE
    val effectiveIntervalMs = maxOf(prefIntervalMs, minPeriodMs)
    // Full-spec match, not interval alone (batch 11 task 103): a pending
    // job built by an older build keeps its old spec forever if only the
    // interval is compared — notably the platform-default 30s backoff
    // instead of the explicit 30min exponential criteria, a missing
    // persisted/battery constraint, or a stale service component.
    val specMatches = pending.intervalMs == effectiveIntervalMs &&
        pending.isPersisted &&
        pending.requiresBatteryNotLow &&
        pending.backoffPolicy == JobInfo.BACKOFF_POLICY_EXPONENTIAL &&
        pending.initialBackoffMs == BackupScheduler.BACKOFF_INITIAL_MS &&
        pending.serviceClassName == ScheduledBackupService::class.java.name
    return if (specMatches) {
        ScheduledBackupEnsureAction.NONE
    } else {
        ScheduledBackupEnsureAction.SCHEDULE
    }

}

/** Interval-only form kept for the original reconciliation tests. */
internal fun scheduledBackupEnsureAction(
    prefIntervalMs: Long,
    pendingIntervalMs: Long?,
    minPeriodMs: Long
): ScheduledBackupEnsureAction =
    scheduledBackupEnsureAction(
        prefIntervalMs = prefIntervalMs,
        pending = pendingIntervalMs?.let {
            ScheduledBackupPendingJob(
                intervalMs = it,
                isPersisted = true,
                requiresBatteryNotLow = true,
                backoffPolicy = JobInfo.BACKOFF_POLICY_EXPONENTIAL,
                initialBackoffMs = BackupScheduler.BACKOFF_INITIAL_MS,
                serviceClassName = ScheduledBackupService::class.java.name
            )
        },
        minPeriodMs = minPeriodMs
    )

/**
 * Scheduled-backup file name: the millisecond timestamp alone collides when
 * two runs start in the same millisecond (or a redelivery lands on the same
 * tick), so a unique id is always part of the name.
 */
internal fun scheduledBackupFileName(nowMs: Long, uniqueId: String): String =
    "samavod-Scheduled-$nowMs-$uniqueId.json"


internal data class ScheduledBackupRecord(
    val id: String,
    val createdAt: Long,
    val size: Long,
    val sha256: String,
    val destination: String
)

/** Validation and durable file promotion must finish before backup history is recorded. */
internal fun persistScheduledBackup(
    raw: String,
    destination: File,
    validate: (String) -> Any?,
    write: (File, ByteArray) -> File,
    record: (ScheduledBackupRecord) -> Unit
): File {
    validate(raw)
    val bytes = raw.toByteArray(Charsets.UTF_8)
    val json = JSONObject(raw)
    val savedFile = write(destination, bytes)
    // Never announce/record success for a truncated destination, even if a custom
    // writer returned without throwing.
    if (!savedFile.isFile || savedFile.length() != bytes.size.toLong()) {
        val failure = IOException("Backup file verification failed after write")
        // Do not leave the unverified file behind as an unrecorded orphan.
        if (savedFile.exists() && !savedFile.delete()) {
            failure.addSuppressed(IOException("Unable to remove unverified backup file"))
        }
        throw failure
    }
    try {
        record(
            ScheduledBackupRecord(
                id = json.optString("backupId"),
                createdAt = json.optLong("createdAt"),
                size = bytes.size.toLong(),
                sha256 = json.optString("sha256"),
                destination = savedFile.absolutePath
            )
        )
    } catch (failure: Exception) {
        // History recording failed after promotion: roll the file back so a
        // complete-but-unrecorded orphan never accumulates on disk. The
        // failure still propagates, so the run is reported as failed (and a
        // reschedule can retry the whole backup) instead of silently keeping
        // a snapshot no history entry points at.
        if (!savedFile.delete()) {
            failure.addSuppressed(IOException("Unable to remove unrecorded backup file"))
        }
        throw failure
    }
    return savedFile
}

/**
 * Period idempotency for scheduled backups: a redelivered/rescheduled job for a
 * period that already produced a recorded backup must not create a second one.
 * JobParameters carries no period identity and JobScheduler's anchor is the
 * schedule time, not the epoch, so the period is approximated from the last
 * recorded success: another run starting less than half an interval after it
 * belongs to the same period (backoff redelivery is minutes, not half a
 * day/week), while the next legitimate period starts a full interval after
 * the previous window. A backwards clock (now before the last success) never
 * suppresses a run.
 */
internal fun isScheduledBackupPeriodAlreadyDone(
    lastSuccessMs: Long,
    nowMs: Long,
    intervalMs: Long
): Boolean =
    intervalMs > 0L && lastSuccessMs > 0L && nowMs >= lastSuccessMs &&
        nowMs - lastSuccessMs < intervalMs / 2

/**
 * onStopJob reschedule decision: only a run that was actually stopped, for a
 * still-enabled schedule, asks JobScheduler to retry. An idle/already-finished
 * stop or a disabled interval must not manufacture a spurious redelivery.
 */
internal fun scheduledBackupStopWantsReschedule(wasRunning: Boolean, intervalMs: Long): Boolean =
    wasRunning && intervalMs > 0L

/**
 * How a scheduled-backup run ended, for the jobFinished wantsReschedule
 * decision (batch 8 task 2). A transient failure must not wait silently for
 * the next periodic window: it asks JobScheduler to reschedule with backoff.
 * A disabled interval is permanent: the user turned scheduled backups off, so
 * no reschedule is requested. Success never reschedules; the periodic job
 * itself carries the next run.
 */
internal enum class ScheduledBackupOutcome { SUCCESS, TRANSIENT_FAILURE, PERMANENT_FAILURE }

/**
 * Classify a finished run. [intervalMs] is re-read at finish time, so a
 * failure after the user disabled the interval mid-run is permanent, not a
 * reason to keep retrying a backup that is no longer wanted.
 */
internal fun scheduledBackupOutcome(intervalMs: Long, failed: Boolean): ScheduledBackupOutcome =
    when {
        intervalMs <= 0L -> ScheduledBackupOutcome.PERMANENT_FAILURE
        failed -> ScheduledBackupOutcome.TRANSIENT_FAILURE
        else -> ScheduledBackupOutcome.SUCCESS
    }

internal fun scheduledBackupWantsReschedule(outcome: ScheduledBackupOutcome): Boolean =
    outcome == ScheduledBackupOutcome.TRANSIENT_FAILURE

/**
 * Error-typed classification (batch 11 task 102). The Boolean form above
 * treated every failure as transient, so a deterministic failure — backup
 * too large or failing its own integrity preview (IllegalArgumentException
 * from require), corrupt JSON, a security refusal, an OutOfMemoryError on
 * the same oversized export — retried with backoff forever instead of
 * waiting for the next period / a data change. Those are permanent here.
 * I/O and interruption are transient, and an unrecognized exception stays
 * transient: retrying an unknown failure is bounded by the backoff, while
 * silently dropping a recoverable one loses the period's backup. The cause
 * chain is walked so a wrapped permanent failure is not retried either.
 */
internal fun scheduledBackupOutcome(intervalMs: Long, error: Throwable?): ScheduledBackupOutcome {
    if (intervalMs <= 0L) return ScheduledBackupOutcome.PERMANENT_FAILURE
    if (error == null) return ScheduledBackupOutcome.SUCCESS
    var current: Throwable? = error
    while (current != null) {
        when (current) {
            is IllegalArgumentException, is IllegalStateException,
            is SecurityException, is org.json.JSONException,
            is VirtualMachineError ->
                return ScheduledBackupOutcome.PERMANENT_FAILURE
            is IOException, is InterruptedException ->
                return ScheduledBackupOutcome.TRANSIENT_FAILURE
        }
        current = current.cause
    }
    return ScheduledBackupOutcome.TRANSIENT_FAILURE
}

/**
 * Single-run guard for scheduled backups. Each accepted run ends exactly once: by
 * [stop] when the worker never started, or by the worker's [finish] after cleanup.
 *
 * [stop] is onStopJob. JobScheduler already owns a job it stopped, so a stopped run
 * never calls jobFinished: Android forbids it after onStopJob. [finish] therefore reports
 * to [onFinish] only when the run ended on its own.
 */
internal enum class ScheduledBackupStartResult { ACCEPTED, BUSY, REJECTED }

internal class ScheduledBackupRunCoordinator {
    private val lock = Any()
    private var activeToken = 0L
    private var nextToken = 0L
    private var started = false
    private var stopped = false
    private var future: Future<*>? = null
    private var finishAction: ((Boolean) -> Unit)? = null

    val isBusy: Boolean
        get() = synchronized(lock) { activeToken != 0L }

    fun start(
        taskFactory: (Long) -> Runnable,
        submit: (Runnable) -> Future<*>,
        onFinish: (Boolean) -> Unit
    ): Boolean = startWithResult(taskFactory, submit, onFinish) ==
        ScheduledBackupStartResult.ACCEPTED

    /**
     * Like [start], but distinguishes a busy guard (another run owns the
     * backup; this delivery completes) from a rejected submission (executor
     * failure before any work ran; transient, so the caller can ask
     * JobScheduler to reschedule instead of silently losing the period —
     * batch 11 task 102).
     */
    fun startWithResult(
        taskFactory: (Long) -> Runnable,
        submit: (Runnable) -> Future<*>,
        onFinish: (Boolean) -> Unit
    ): ScheduledBackupStartResult {
        synchronized(lock) {
            if (activeToken != 0L) return ScheduledBackupStartResult.BUSY
            val token = ++nextToken
            activeToken = token
            started = false
            stopped = false
            future = null
            finishAction = onFinish
            future = try {
                submit(taskFactory(token))
            } catch (error: Exception) {
                // Not accepted: release the guard without calling onFinish, because
                // the caller returns false and owes no jobFinished call.
                activeToken = 0L
                started = false
                finishAction = null
                AppLog.error("scheduled backup", error)
                return ScheduledBackupStartResult.REJECTED
            }
            return ScheduledBackupStartResult.ACCEPTED
        }
    }

    fun markStarted(token: Long): Boolean = synchronized(lock) {
        if (token != activeToken || started) {
            false
        } else {
            started = true
            true
        }
    }

    fun finish(token: Long, wantsReschedule: Boolean = false) {
        var action: ((Boolean) -> Unit)? = null
        synchronized(lock) {
            if (token != activeToken) return
            activeToken = 0L
            started = false
            future = null
            // A stopped run owes no jobFinished; JobScheduler already recorded the stop.
            action = if (stopped) null else finishAction
            finishAction = null
            stopped = false
        }
        action?.invoke(wantsReschedule)
    }

    fun stop(): Boolean {
        var toCancel: Future<*>? = null
        synchronized(lock) {
            if (activeToken == 0L) return false
            stopped = true
            toCancel = future
            if (!started) {
                // The worker never began, so nothing else will release the guard.
                // The stopped job is already complete from JobScheduler's point of view.
                activeToken = 0L
                future = null
                finishAction = null
            }
            // Started: leave completion to the worker's finally in finish().
        }
        toCancel?.cancel(true)
        return true
    }
}

class ScheduledBackupService : JobService() {
    // Guard and executor are process-wide (companion), not per-instance:
    // Android may instantiate a second JobService while a run from the first
    // is still active, and per-instance state would let both back up
    // concurrently into the same directory.
    private val coordinator: ScheduledBackupRunCoordinator
        get() = sharedCoordinator

    override fun onStartJob(params: JobParameters): Boolean {
        val prefs = getSharedPreferences("samavod_settings", 0)
        val interval = BackupScheduler.interval(this)
        // Permanent: scheduled backups are disabled. Returning false completes
        // this run with no jobFinished owed and no reschedule requested.
        if (interval <= 0L) return false
        // Period idempotency: a redelivery for a period that already recorded
        // a backup completes immediately instead of duplicating it.
        if (isScheduledBackupPeriodAlreadyDone(
                prefs.getLong(BackupScheduler.PREF_LAST_SUCCESS, 0L),
                System.currentTimeMillis(),
                interval
            )
        ) return false
        // A second onStartJob must not queue a duplicate backup behind the first.
        // Returning false completes this job immediately (no jobFinished owed);
        // the first run keeps ownership of its own params inside the coordinator.
        // A rejected submission is different (batch 11 task 102): no work ran,
        // so ask JobScheduler to reschedule with backoff via
        // jobFinished(params, true) instead of silently losing the period.
        val startResult = coordinator.startWithResult(
            taskFactory = { token ->
                Runnable {
                    // If onStopJob claimed this run before the worker began, the
                    // coordinator already finished it exactly once: never start the
                    // backup (and never finish it a second time).
                    if (!coordinator.markStarted(token)) return@Runnable
                    var failure: Throwable? = null
                    try {
                        val db = ScanDatabase(this)
                        try {
                            val manager = BackupManager(db, applicationContext)
                            val raw = manager.export()
                            val file = File(
                                noBackupFilesDir,
                                scheduledBackupFileName(
                                    System.currentTimeMillis(),
                                    UUID.randomUUID().toString()
                                )
                            )
                            val saved = persistScheduledBackup(
                                raw = raw,
                                destination = file,
                                validate = manager::preview,
                                write = { target, bytes -> AtomicBackupFileWriter.write(target, bytes) }
                            ) { record ->
                                db.recordBackup(
                                    record.id, record.createdAt, record.size, record.sha256,
                                    record.destination, "Scheduled"
                                )
                                // Mark the period done durably (commit, not apply)
                                // so a redelivery after process death is deduped.
                                // A failed commit must not throw here: the history
                                // row exists, and throwing would roll back the
                                // recorded file in persistScheduledBackup.
                                if (!prefs.edit()
                                        .putLong(
                                            BackupScheduler.PREF_LAST_SUCCESS,
                                            System.currentTimeMillis()
                                        )
                                        .commit()
                                ) {
                                    AppLog.error(
                                        "scheduled backup",
                                        IOException("Unable to persist last-success marker")
                                    )
                                }
                            }
                            AppLog.info("scheduled backup", "Saved verified snapshot (${saved.length()} bytes)")
                        } finally {
                            db.close()
                        }
                    } catch (error: Throwable) {
                        // Throwable, not Exception (batch 11 task 102): an
                        // Error (e.g. OutOfMemoryError exporting a huge
                        // library) used to escape with failed=false, so the
                        // run finished as a success with no reschedule and
                        // the executor thread died. It is classified by
                        // scheduledBackupOutcome like any other failure.
                        failure = error
                        AppLog.error("scheduled backup", error)
                    } finally {
                        // Release the guard only after cleanup; finish() calls jobFinished
                        // once. A transient failure asks for a backoff reschedule instead
                        // of waiting silently for the next period; a disabled interval
                        // (re-read now, it may have changed mid-run) never does.
                        val intervalNow = getSharedPreferences("samavod_settings", 0)
                            .getLong(BackupScheduler.PREF_INTERVAL, 0L)
                        coordinator.finish(
                            token,
                            scheduledBackupWantsReschedule(
                                scheduledBackupOutcome(intervalNow, failure)
                            )
                        )
                    }
                }
            },
            submit = { runnable -> sharedExecutor().submit(runnable) },
            onFinish = { wantsReschedule -> jobFinished(params, wantsReschedule) }
        )
        return when (startResult) {
            ScheduledBackupStartResult.ACCEPTED -> true
            ScheduledBackupStartResult.BUSY -> false
            ScheduledBackupStartResult.REJECTED -> {
                jobFinished(params, true)
                true
            }
        }
    }

    override fun onStopJob(params: JobParameters): Boolean {
        // Before worker start: releases the guard here. While running: only interrupts; the
        // worker's finally releases the guard. Neither path calls jobFinished, because Android
        // forbids jobFinished after onStopJob. Reschedule is requested only when a run was
        // actually stopped and the schedule is still enabled; an idle stop or a disabled
        // interval returns false instead of manufacturing a spurious redelivery.
        val wasRunning = coordinator.stop()
        val interval = getSharedPreferences("samavod_settings", 0)
            .getLong(BackupScheduler.PREF_INTERVAL, 0L)
        return scheduledBackupStopWantsReschedule(wasRunning, interval)
    }

    override fun onDestroy() {
        // Deliberately no executor shutdown: the executor is shared by every
        // service instance in the process, so one instance being destroyed
        // must not reject the next instance's run. It is a single daemon
        // thread, reclaimed with the process.
        super.onDestroy()
    }

    companion object {
        internal val sharedCoordinator = ScheduledBackupRunCoordinator()

        private val executorLock = Any()
        private var sharedExecutorInstance: ExecutorService? = null

        internal fun sharedExecutor(): ExecutorService = synchronized(executorLock) {
            val existing = sharedExecutorInstance
            if (existing != null && !existing.isShutdown) {
                existing
            } else {
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "scheduled-backup").apply { isDaemon = true }
                }.also { sharedExecutorInstance = it }
            }
        }
    }
}
