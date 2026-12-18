package com.samavod.vod

/**
 * Prompt 12 scan-run (`scan_runs`) canonicalisation outside
 * MainActivity.
 *
 * Live rows are written by beginScan/finishScan, but both backup
 * restore paths inserted account/mode/times/counts/status/error raw
 * and dropped the exported telemetry counts entirely:
 * - a restored "Paused"/"Interrupted"/"Running" row with finished=0
 *   became a phantom active scan forever: checkpoints are not part
 *   of a backup, so it could never resume, yet hasActiveScan blocked
 *   deleting the index and the history card showed it in progress;
 * - " completed " or mode " temp " never matched the exact
 *   status='Completed' / mode!='TEMP' predicates, so a restored
 *   successful index scan did not count and a temporary scan did;
 * - a padded/trailing-slash account orphaned the row from every
 *   lastScan(account.baseUrl) lookup, a future started pinned the
 *   row atop the history, negative counts were displayed and summed
 *   by the analytics card, and an error carrying "token=..." or a
 *   '|' was stored, shown, re-exported, and shifted every
 *   pipe-delimited history field after it.
 *
 * Canonical form trims the account the way AccountRepository.save
 * stores baseUrl (trim + no trailing slash; host-case/port spelling
 * stays distinct, exactly as the stored baseUrl does), upper-cases
 * the mode, title-cases a known status, clamps times to [0, now]
 * with finished never before started, floors counts at 0, and
 * redacts the error like AppLog with '|' neutralised. A restored
 * active status becomes Failed -- the scan is not running and has
 * no checkpoint to resume from -- while a live active row read back
 * stays active. An unknown status is kept as "Unknown", never
 * upgraded to a success it did not record.
 */
internal object ScanRunPolicy {

    data class Run(
        val account: String,
        val mode: String,
        val started: Long,
        val finished: Long,
        val items: Int,
        val status: String,
        val error: String,
        val added: Int,
        val modified: Int,
        val deleted: Int,
        val requestsMade: Int = 0,
        val foldersSkipped: Int = 0,
        val requestsAvoided: Int = 0,
        val retries: Int = 0
    ) {
        val isActive: Boolean get() = status in ACTIVE && finished == 0L
        val isSuccessfulIndexed: Boolean get() = mode != "TEMP" && status == "Completed"
    }

    private val ACTIVE = setOf("Running", "Paused", "Interrupted")
    private val KNOWN = ACTIVE + setOf(
        "Completed", "Completed With Errors", "Failed", "Cancelled"
    )

    // Same account identity as the inventory and favorites/recent
    // (lowercase scheme/host, default port dropped): a scan stored
    // under "https://EXAMPLE.com:443/" is this account's scan, so
    // hasActiveScan/lastScan/clearRemoteIndex must see it instead of
    // reporting no scan and leaving its rows behind.
    fun canonicalAccount(account: String): String =
        AccountTokenKey.normalize(account)

    fun canonicalMode(mode: String): String = mode.trim().uppercase()

    fun canonicalStatus(status: String): String {
        val collapsed = status.trim().replace(Regex("\\s+"), " ")
        return KNOWN.firstOrNull { it.equals(collapsed, ignoreCase = true) }
            ?: "Unknown"
    }

    fun canonicalError(error: String): String =
        AppLog.redact(error).trim().replace('|', '/')

    fun canonical(
        account: String,
        mode: String,
        started: Long,
        finished: Long,
        items: Int,
        status: String,
        error: String,
        added: Int,
        modified: Int,
        deleted: Int,
        requestsMade: Int = 0,
        foldersSkipped: Int = 0,
        requestsAvoided: Int = 0,
        retries: Int = 0,
        now: Long = System.currentTimeMillis(),
        restored: Boolean = false
    ): Run? {
        val cleanAccount = canonicalAccount(account)
        val cleanMode = canonicalMode(mode)
        if (cleanAccount.isBlank() || cleanMode.isBlank()) return null
        // A negative now (a clock before the epoch) is treated as 0,
        // unknown, instead of making the clamp range empty and
        // throwing; same treatment as ActivityLogPolicy.canonical.
        val cleanNow = now.coerceAtLeast(0L)
        val cleanStarted = started.coerceIn(0L, cleanNow)
        var cleanFinished = finished.coerceIn(0L, cleanNow)
        if (cleanFinished in 1 until cleanStarted) cleanFinished = cleanStarted
        var cleanStatus = canonicalStatus(status)
        var cleanError = canonicalError(error)
        when {
            // A backup carries no checkpoint, so a restored active
            // scan can never resume; calling it active blocks index
            // deletion forever. It ended, unsuccessfully, by the
            // time the backup was taken.
            restored && cleanStatus in ACTIVE -> {
                cleanStatus = "Failed"
                if (cleanFinished == 0L) cleanFinished = cleanStarted
                if (cleanError.isBlank()) {
                    cleanError = "Restored from backup; the scan was not running"
                }
            }
            // Ended (finished recorded) without a terminal status:
            // interrupted, not still running in the history forever.
            cleanStatus in ACTIVE && cleanFinished > 0L ->
                cleanStatus = "Interrupted"
            // Terminal status with no finish time: it finished when
            // it started at the earliest; 0 stays unknown only when
            // the start is unknown too.
            cleanStatus !in ACTIVE && cleanFinished == 0L ->
                cleanFinished = cleanStarted
        }
        return Run(
            account = cleanAccount,
            mode = cleanMode,
            started = cleanStarted,
            finished = cleanFinished,
            items = items.coerceAtLeast(0),
            status = cleanStatus,
            error = cleanError,
            added = added.coerceAtLeast(0),
            modified = modified.coerceAtLeast(0),
            deleted = deleted.coerceAtLeast(0),
            requestsMade = requestsMade.coerceAtLeast(0),
            foldersSkipped = foldersSkipped.coerceAtLeast(0),
            requestsAvoided = requestsAvoided.coerceAtLeast(0),
            retries = retries.coerceAtLeast(0)
        )
    }
}
