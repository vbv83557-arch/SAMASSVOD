package com.samavod.vod

/**
 * Prompt 12 operation-queue (`operation_queue` /
 * `operation_accounts`) canonicalisation outside MainActivity.
 *
 * Live rows are written by newTask/updateTask with exact status
 * spellings, but every consumer compares status exactly
 * (OperationQueue pause/resume/cancel/canRetry, OperationsCenter
 * filters and its 900ms refresh, DashboardData counts), and
 * markInterruptedTasks only matched the exact active spellings:
 * - a stored " running " / "paused" row (older build, hand-edited
 *   or partially migrated database) survived startup recovery and
 *   stayed "active" forever: the operations screen kept refreshing
 *   for a task no worker owned, pause/resume found no flag, and it
 *   was never retryable;
 * - a padded " failed " was not retryable and a padded
 *   " completed " counted as neither done nor failed;
 * - negative total/completed, or completed past total, displayed
 *   as "-3/-1 items" / over-100% progress, and a future created or
 *   updated-before-created skewed ordering and elapsed time;
 * - operation_accounts rows written with a padded or
 *   trailing-slash account twinned against the canonical baseUrl,
 *   so operationCountForAccount missed them and the duplicate-
 *   enqueue key compared different account sets for one operation.
 *
 * Canonical form title-cases a known status (unknown becomes
 * "Unknown", never an active or successful state it did not
 * record, the ScanRunPolicy rule), trims the free-form type,
 * floors total at 0 and caps completed into [0, total] when total
 * is known, and clamps created/updated to [0, now] with updated
 * never before created. Source/target/error/resumePayload are
 * deliberately untouched here: they are identity and recovery
 * data, not display fields. Account scope uses the same
 * trim/no-trailing-slash form as the stored baseUrl.
 */
internal object OperationTaskPolicy {

    private val KNOWN = setOf(
        "Waiting", "Running", "Paused", "Completed", "Failed",
        "Cancelled", "Retried"
    )

    val ACTIVE: Set<String> = setOf("Waiting", "Running", "Paused")

    fun canonicalStatus(status: String): String {
        val collapsed = status.trim().replace(Regex("\\s+"), " ")
        return KNOWN.firstOrNull { it.equals(collapsed, ignoreCase = true) }
            ?: "Unknown"
    }

    fun canonicalAccount(account: String): String =
        RemoteInventoryPolicy.canonicalAccount(account)

    fun canonical(task: FileOperation, now: Long = System.currentTimeMillis()): FileOperation {
        val total = task.total.coerceAtLeast(0)
        val completed = if (total > 0) {
            task.completed.coerceIn(0, total)
        } else {
            task.completed.coerceAtLeast(0)
        }
        val created = task.created.coerceIn(0L, now)
        var updated = task.updated.coerceIn(0L, now)
        if (updated in 1 until created) updated = created
        return task.copy(
            type = task.type.trim(),
            total = total,
            completed = completed,
            status = canonicalStatus(task.status),
            created = created,
            updated = updated
        )
    }
}
