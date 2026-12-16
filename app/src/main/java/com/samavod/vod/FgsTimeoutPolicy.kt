package com.samavod.vod

/**
 * Decision logic for the dataSync FGS timeout path (batch 3 task 5, risk 8-2).
 *
 * When Android calls `Service.onTimeout`, the scan is marked `Paused` so it can resume
 * from its checkpoint. The worker thread may still be unwinding and must never overwrite
 * that `Paused` with a terminal `Completed`/`Failed`/`Cancelled` write: a paused scan is
 * resumable, a finished one is not, so losing the race loses the user's progress.
 */
internal object FgsTimeoutPolicy {
    /** True when the persisted status already says Paused: terminal writes are forbidden. */
    fun pausedWins(persistedStatus: String?): Boolean = persistedStatus == "Paused"

    /**
     * Final status for a worker that ended with [error] (null on success), given the
     * persisted status at write time. Paused always wins — including a
     * [ScanPausedException] even when the persisted status is not Paused yet (it is an
     * [InterruptedException] subclass, so it must be matched first, never as Cancelled);
     * otherwise success completes, cancellation cancels, anything else fails.
     */
    fun finalStatus(persistedStatus: String?, error: Throwable?, scannerCancelled: Boolean): String = when {
        pausedWins(persistedStatus) || error is ScanPausedException -> "Paused"
        error == null -> "Completed"
        error is InterruptedException || scannerCancelled -> "Cancelled"
        else -> "Failed"
    }

    /** Run id to mark Paused on timeout: the live run, else the saved resumable scan. */
    fun timeoutRunId(currentRunId: Long, resumableRunId: Long?): Long =
        if (currentRunId > 0) currentRunId else (resumableRunId ?: 0L)
}
