package com.samavod.vod

import java.util.Locale

/**
 * When the "automatic backup after a full scan" setting may fire
 * (Prompt 16, item 137). The setting was stored, backed up and restored,
 * and read inline from raw preferences in the host, with no testable rule:
 * a partial, cancelled or temporary scan must never trigger a backup that
 * claims to snapshot a complete library, and one scan run triggers at
 * most one backup even if the completion monitor ticks again.
 */
internal object AutoBackupAfterFullScanPolicy {
    fun shouldTrigger(
        enabled: Boolean,
        scanMode: String?,
        scanStatus: String?,
        alreadyTriggeredForRun: Boolean
    ): Boolean =
        enabled &&
            !alreadyTriggeredForRun &&
            scanMode?.trim()?.uppercase(Locale.ROOT) == "FULL" &&
            scanStatus?.trim()?.equals("Completed", ignoreCase = true) == true
}
