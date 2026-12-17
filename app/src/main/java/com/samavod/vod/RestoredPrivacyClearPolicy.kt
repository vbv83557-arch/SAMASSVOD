package com.samavod.vod

/**
 * Decides what a settings restore must clear when it turns privacy off.
 *
 * Restoring writes the preference file directly, bypassing the settings
 * toggles, so without this step a backup with recent history or diagnostic
 * logging disabled would stop future recording while leaving everything
 * already recorded on the device — including recent rows restored from the
 * same backup, since data groups are applied before settings. Only an
 * explicitly restored `false` clears: a missing key restores the historical
 * default (on), and an explicitly restored `true` keeps existing data.
 */
internal object RestoredPrivacyClearPolicy {
    data class Decision(
        val clearRecentHistory: Boolean,
        val clearDiagnosticLogs: Boolean,
    )

    fun decide(recentHistoryRestored: Boolean?, diagnosticLoggingRestored: Boolean?): Decision =
        Decision(
            clearRecentHistory = recentHistoryRestored == false,
            clearDiagnosticLogs = diagnosticLoggingRestored == false,
        )
}
