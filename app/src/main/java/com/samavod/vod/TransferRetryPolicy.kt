package com.samavod.vod

/**
 * Prompt 13 retry planning for partial transfers (item 113).
 *
 * The result summary can say a batch is partly retryable, but nothing decided
 * WHICH items a "retry" action may re-run. Re-running everything would
 * re-copy completed items (and, for moves, fail on already-moved sources) and
 * could re-prompt conflicts the user already skipped. This pure policy plans
 * the retry set; it performs no I/O and never starts a transfer itself.
 */
internal object TransferRetryPolicy {

    data class Outcome<T>(val item: T, val status: CrossAccountTransfer.ItemStatus)

    data class Plan<T>(
        /** Items safe to re-run, in original order, each at most once. */
        val retry: List<T>,
        /** Items deliberately not re-run, with the reason kept for display. */
        val excluded: List<Outcome<T>>
    ) {
        val canRetry: Boolean get() = retry.isNotEmpty()
    }

    /**
     * Only FAILED (attempted, did not complete) and NOT_ATTEMPTED (never
     * started, e.g. after a cancel) are retryable. COMPLETED/PARTIAL already
     * wrote to the destination, SKIPPED was the user's conflict choice, and
     * CANCELLED was the user's stop — none may be silently re-run.
     * Duplicate outcomes for the same item keep the LAST status (the final
     * word on that item) while preserving first-seen order.
     */
    fun <T> plan(outcomes: List<Outcome<T>>): Plan<T> {
        val lastStatus = LinkedHashMap<T, CrossAccountTransfer.ItemStatus>()
        outcomes.forEach { lastStatus[it.item] = it.status }
        val retry = mutableListOf<T>()
        val excluded = mutableListOf<Outcome<T>>()
        lastStatus.forEach { (item, status) ->
            when (status) {
                CrossAccountTransfer.ItemStatus.FAILED,
                CrossAccountTransfer.ItemStatus.NOT_ATTEMPTED -> retry += item
                else -> excluded += Outcome(item, status)
            }
        }
        return Plan(retry, excluded)
    }

    fun <T> message(plan: Plan<T>, rtl: Boolean): String? {
        if (!plan.canRetry) return null
        val n = plan.retry.size
        return if (rtl) "إعادة محاولة $n عنصر لم يكتمل" else "Retry $n incomplete item(s)"
    }
}
