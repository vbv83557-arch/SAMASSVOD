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
import java.util.concurrent.atomic.AtomicBoolean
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

class ScheduledBackupService : JobService() {
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var current: Future<*>? = null
    private val running = AtomicBoolean(false)

    override fun onStartJob(params: JobParameters): Boolean {
        val interval = getSharedPreferences("samavod_settings", 0).getLong(BackupScheduler.PREF_INTERVAL, 0L)
        if (interval <= 0L) return false
        // A second onStartJob must not queue a duplicate backup behind the first.
        // Returning false completes this job immediately (no jobFinished owed);
        // the first run keeps ownership of its own params.
        if (!running.compareAndSet(false, true)) return false
        try {
            current = executor.submit {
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
                    // Release the duplicate guard only after cleanup and jobFinished,
                    // so a following job can never overlap this run's closing work,
                    // and never leak the guard if setup itself throws.
                    try {
                        database?.close()
                    } finally {
                        try {
                            jobFinished(params, false)
                        } finally {
                            running.set(false)
                        }
                    }
                }
            }
        } catch (error: Exception) {
            // Submission failed (e.g. executor shut down): do not leak the guard or
            // leave this job unfinished. Returning false finishes it immediately.
            running.set(false)
            AppLog.error("scheduled backup", error)
            return false
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        current?.cancel(true)
        current = null
        return true
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
