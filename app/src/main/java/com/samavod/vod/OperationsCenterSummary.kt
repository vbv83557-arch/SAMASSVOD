package com.samavod.vod

/**
 * One-pass summary of the operation list for [OperationsCenter].
 *
 * The refresher runs every 900 ms while work is active and previously built
 * the change signature with `joinToString` (one intermediate string per
 * task) plus a separate `any` scan, and every render then rebuilt the same
 * signature and rescanned the list four times for the status counters
 * (allocating a fresh `setOf("Completed", "Retried")` per task). This
 * computes the signature, the counters and the has-active flag in a single
 * pass with one [StringBuilder]; every value is identical to the old code,
 * including the exact signature format and unknown statuses being ignored
 * by the counters while still appearing in the signature.
 */
internal data class OperationsCenterSummary(
    val signature: String,
    val running: Int,
    val waiting: Int,
    val done: Int,
    val failed: Int,
    val hasActive: Boolean
) {
    companion object {
        fun summarize(tasks: List<FileOperation>): OperationsCenterSummary {
            val signature = StringBuilder()
            var running = 0
            var waiting = 0
            var done = 0
            var failed = 0
            var hasActive = false
            for ((index, task) in tasks.withIndex()) {
                if (index > 0) signature.append('|')
                signature.append(task.id).append(':').append(task.status).append(':')
                    .append(task.completed).append(':').append(task.total).append(':')
                    .append(task.error)
                when (task.status) {
                    "Running" -> { running++; hasActive = true }
                    "Waiting" -> { waiting++; hasActive = true }
                    "Paused" -> hasActive = true
                    "Completed", "Retried" -> done++
                    "Failed" -> failed++
                }
            }
            return OperationsCenterSummary(
                signature = signature.toString(),
                running = running,
                waiting = waiting,
                done = done,
                failed = failed,
                hasActive = hasActive
            )
        }
    }
}
