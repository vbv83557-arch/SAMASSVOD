package com.samavod.vod

/**
 * Prompt 16: turning recent history or diagnostic logging off stops new
 * recording, but rows recorded earlier still sat in the database and were
 * copied verbatim into every backup file — a file the user may share or
 * store elsewhere. A backup must not export what the current privacy
 * settings say not to keep: recent paths/files follow
 * [recentHistoryEnabled], the activity/diagnostic log follows
 * [diagnosticLoggingEnabled]. Keys stay present as empty arrays so the
 * backup format and record counts are unchanged.
 */
internal object BackupPrivacyExportPolicy {
    data class Inclusion(val recent: Boolean, val activity: Boolean)

    fun decide(recentHistoryEnabled: Boolean, diagnosticLoggingEnabled: Boolean): Inclusion =
        Inclusion(recent = recentHistoryEnabled, activity = diagnosticLoggingEnabled)
}
