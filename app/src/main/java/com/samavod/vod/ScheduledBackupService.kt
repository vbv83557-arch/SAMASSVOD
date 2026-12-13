package com.samavod.vod

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.io.File
import java.io.IOException
import java.util.concurrent.Future
import java.util.concurrent.Executors
import org.json.JSONObject

object BackupScheduler {
    const val PREF_INTERVAL = "scheduled_backup_interval"
    private const val JOB_ID = 73104
    const val DAILY = 24L * 60 * 60 * 1000
    const val WEEKLY = 7L * DAILY

    fun setInterval(context: Context, intervalMs: Long): Boolean {
        context.getSharedPreferences("samavod_settings", 0).edit().putLong(PREF_INTERVAL, intervalMs).apply()
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return false
        if (intervalMs <= 0L) {
            scheduler.cancel(JOB_ID)
            return true
        }
        val info = JobInfo.Builder(JOB_ID, ComponentName(context, ScheduledBackupService::class.java))
            .setPersisted(true)
            .setRequiresBatteryNotLow(true)
            .setPeriodic(intervalMs)
            .build()
        return scheduler.schedule(info) == JobScheduler.RESULT_SUCCESS
    }

    fun ensure(context: Context) {
        val interval = context.getSharedPreferences("samavod_settings", 0).getLong(PREF_INTERVAL, 0L)
        if (interval > 0L) { val scheduler=context.getSystemService(JobScheduler::class.java); if(scheduler?.getPendingJob(JOB_ID)==null) setInterval(context, interval) }
    }
}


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
        throw IOException("Backup file verification failed after write")
    }
    record(
        ScheduledBackupRecord(
            id = json.optString("backupId"),
            createdAt = json.optLong("createdAt"),
            size = bytes.size.toLong(),
            sha256 = json.optString("sha256"),
            destination = savedFile.absolutePath
        )
    )
    return savedFile
}

/**
 * Owns the single-run guard for scheduled backups.
 *
 * A run is claimed by [start] under [lock], queued via the supplied submitter, and
 * only counts as started once the worker calls [markStarted]. [stop] (JobScheduler
 * cancellation) behaves differently in the two phases:
 *
 * - Not started yet: the queued worker will never run (or will observe
 *   [markStarted] == false and return immediately), so its `finally` would never
 *   release the guard. [stop] therefore completes the run exactly once here:
 *   it cancels the future, releases the guard and invokes the finish action.
 * - Already started: [stop] only cancels/interrupts the future. The guard stays
 *   held until the worker's own `finally` calls [finish], after cleanup, so a
 *   following run can never overlap the still-finishing one.
 *
 * Submission and future attachment happen under [lock] inside [start], so a stop
 * cannot slip between queueing and attachment. The finish action runs exactly
 * once per accepted run, outside the lock.
 */
internal class ScheduledBackupRunCoordinator {
    private val lock = Any()
    private var activeToken = 0L
    private var nextToken = 0L
    private var started = false
    private var future: Future<*>? = null
    private var finishAction: (() -> Unit)? = null

    val isBusy: Boolean
        get() = synchronized(lock) { activeToken != 0L }

    fun start(
        taskFactory: (Long) -> Runnable,
        submit: (Runnable) -> Future<*>,
        onFinish: () -> Unit
    ): Boolean {
        synchronized(lock) {
            if (activeToken != 0L) return false
            val token = ++nextToken
            activeToken = token
            started = false
            future = null
            finishAction = onFinish
            val submitted = try {
                submit(taskFactory(token))
            } catch (error: Exception) {
                // Submission failed before the job was accepted: release the guard
                // without invoking onFinish (the caller returns false, so no
                // jobFinished is owed for this attempt).
                activeToken = 0L
                started = false
                future = null
                finishAction = null
                AppLog.error("scheduled backup", error)
                return false
            }
            // A synchronous executor may already have run and finished this token;
            // only attach the future while this run is still the active one.
            if (activeToken == token) {
                future = submitted
            }
            return true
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

    fun finish(token: Long) {
        var action: (() -> Unit)? = null
        synchronized(lock) {
            if (token != activeToken) return
            activeToken = 0L
            started = false
            future = null
            action = finishAction
            finishAction = null
        }
        action?.invoke()
    }

    fun stop(): Boolean {
        var action: (() -> Unit)? = null
        var toCancel: Future<*>? = null
        synchronized(lock) {
            if (activeToken == 0L) return false
            toCancel = future
            if (!started) {
                // The worker never began, so nothing else will complete this run.
                // Claim completion here (exactly once) and release the guard.
                activeToken = 0L
                future = null
                action = finishAction
                finishAction = null
            }
            // Started: leave completion to the worker's finally in finish().
        }
        toCancel?.cancel(true)
        action?.invoke()
        return true
    }
}

class ScheduledBackupService : JobService() {
    private val executor = Executors.newSingleThreadExecutor()
    private val coordinator = ScheduledBackupRunCoordinator()

    override fun onStartJob(params: JobParameters): Boolean {
        val interval = getSharedPreferences("samavod_settings", 0).getLong(BackupScheduler.PREF_INTERVAL, 0L)
        if (interval <= 0L) return false
        // A second onStartJob must not queue a duplicate backup behind the first.
        // Returning false completes this job immediately (no jobFinished owed);
        // the first run keeps ownership of its own params inside the coordinator.
        return coordinator.start(
            taskFactory = { token ->
                Runnable {
                    // If onStopJob claimed this run before the worker began, the
                    // coordinator already finished it exactly once: never start the
                    // backup (and never finish it a second time).
                    if (!coordinator.markStarted(token)) return@Runnable
                    var database: ScanDatabase? = null
                    try {
                        val db = ScanDatabase(this).also { database = it }
                        val manager = BackupManager(db, applicationContext)
                        val raw = manager.export()
                        val file = File(filesDir, "samavod-Scheduled-${System.currentTimeMillis()}.json")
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
                        }
                        AppLog.info("scheduled backup", "Saved verified snapshot (${saved.length()} bytes)")
                    } catch (error: Exception) {
                        AppLog.error("scheduled backup", error)
                    } finally {
                        // Release the guard only after cleanup; finish() invokes
                        // jobFinished exactly once for this run.
                        try {
                            database?.close()
                        } finally {
                            coordinator.finish(token)
                        }
                    }
                }
            },
            submit = { runnable -> executor.submit(runnable) },
            onFinish = { jobFinished(params, false) }
        )
    }

    override fun onStopJob(params: JobParameters): Boolean {
        // Before worker start: completes the run and releases the guard here.
        // While running: only interrupts; the worker's finally finishes the run.
        coordinator.stop()
        return true
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
