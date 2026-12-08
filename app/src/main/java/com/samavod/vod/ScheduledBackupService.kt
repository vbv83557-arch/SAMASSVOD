package com.samavod.vod

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Future
import java.util.concurrent.Executors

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

class ScheduledBackupService : JobService() {
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var current: Future<*>? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val interval = getSharedPreferences("samavod_settings", 0).getLong(BackupScheduler.PREF_INTERVAL, 0L)
        if (interval <= 0L) return false
        current = executor.submit {
            val database = ScanDatabase(this)
            try {
                val manager = BackupManager(database, applicationContext)
                val raw = manager.export()
                manager.preview(raw)
                val bytes = raw.toByteArray(Charsets.UTF_8)
                val json = org.json.JSONObject(raw)
                val file = File(filesDir, "samavod-Scheduled-${System.currentTimeMillis()}.json")
                AtomicBackupFileWriter.write(file, bytes)
                database.recordBackup(
                    json.optString("backupId"), json.optLong("createdAt"), bytes.size.toLong(),
                    json.optString("sha256"), file.absolutePath, "Scheduled",
                )
                AppLog.info("scheduled backup", "Saved verified snapshot (${bytes.size} bytes)")
            } catch (error: Exception) {
                AppLog.error("scheduled backup", error)
            } finally {
                database.close()
                jobFinished(params, false)
            }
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
