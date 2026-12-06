package com.samavod.vod

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** Atomically prevents duplicate previews/preflight flows for the same rule. */
internal class RulePreviewExecutionGate {
    private val inFlight = ConcurrentHashMap.newKeySet<Long>()

    fun tryAcquire(ruleId: Long): Boolean = ruleId > 0L && inFlight.add(ruleId)

    fun release(ruleId: Long) {
        inFlight.remove(ruleId)
    }
}

/** Cooperative cancellation checked between folder and page requests. */
internal class RulePreviewCancellation {
    private val cancelled = AtomicBoolean(false)
    val requestToken = RequestCancellation()

    val isCancelled: Boolean
        get() = cancelled.get()

    fun cancel() {
        cancelled.set(true)
        requestToken.cancel()
    }

    fun checkpoint() {
        if (cancelled.get() || Thread.currentThread().isInterrupted) {
            throw InterruptedException("Rule preview cancelled")
        }
    }
}

/** Keeps preview paths and conflict reasons complete rather than truncating to a fixed row count. */
internal object RulePreviewDetails {
    fun allPaths(paths: List<String>): String = paths.joinToString("\n")

    fun conflictDetails(conflicts: List<Pair<String, String>>): String =
        conflicts.joinToString("\n") { (path, reason) -> "$path — $reason" }
}
