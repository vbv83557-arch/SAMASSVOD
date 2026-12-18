package com.samavod.vod

/**
 * Prompt 12 activity-log (`operations`) canonicalisation outside
 * MainActivity.
 *
 * Live entries arrive through AppLog, which redacts secrets first,
 * but both backup-restore paths inserted action/detail/time raw and
 * the read/export paths returned them raw:
 * - a restored detail carrying "token=..." or a signed URL query was
 *   stored, shown on the timeline, and re-exported in every later
 *   backup, bypassing the redaction every live entry gets;
 * - a future time pinned its row at the top of the log forever and a
 *   negative/missing time displayed as 1970 or was silently replaced
 *   with "now" at restore, inventing when something happened;
 * - blank rows showed as empty timeline entries and were re-exported;
 * - an incremental restore re-inserted the whole activity list, so
 *   every restore duplicated the log again.
 *
 * Canonical form redacts exactly like AppLog, trims, drops a row with
 * neither action nor detail, and clamps time to [0, now] with 0 kept
 * as "unknown" instead of inventing a moment. Restore deduplicates
 * the exact (action, detail, time) triple against what is already
 * stored and within the incoming set; two genuinely identical live
 * events at different times stay distinct.
 */
internal object ActivityLogPolicy {

    data class Entry(val action: String, val detail: String, val time: Long)

    fun canonical(
        action: String,
        detail: String,
        time: Long,
        now: Long = System.currentTimeMillis()
    ): Entry? {
        val cleanAction = AppLog.redact(action).trim()
        val cleanDetail = AppLog.redact(detail).trim()
        if (cleanAction.isBlank() && cleanDetail.isBlank()) return null
        // A negative `now` (clock before the epoch) is treated as 0
        // ("unknown") instead of making the clamp range empty and throwing.
        return Entry(cleanAction, cleanDetail, time.coerceIn(0L, now.coerceAtLeast(0L)))
    }
}
