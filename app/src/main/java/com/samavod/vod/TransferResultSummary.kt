package com.samavod.vod

/**
 * Prompt 13 partial-result aggregation.
 *
 * [CrossAccountTransfer] already reports a per-item [CrossAccountTransfer.ItemStatus]
 * through `onItemStatus`, but nothing consumed it: the caller only saw the first
 * thrown error, so completed/skipped/partial/not-attempted items were invisible.
 * This pure policy turns the collected per-item results into counts, one overall
 * outcome, the safely retryable subset, and a short bilingual summary line.
 * It performs no I/O and never decides to retry by itself.
 */
internal object TransferResultSummaryPolicy {

    data class ItemResult(
        val name: String,
        val status: CrossAccountTransfer.ItemStatus,
        val detail: String? = null,
    )

    enum class Outcome {
        EMPTY,
        ALL_COMPLETED,
        COMPLETED_WITH_SKIPS,
        ALL_SKIPPED,
        PARTIAL,
        FAILED,
        CANCELLED,
    }

    data class Summary(
        val total: Int,
        val completed: Int,
        val skipped: Int,
        val partial: Int,
        val failed: Int,
        val cancelled: Int,
        val notAttempted: Int,
        val outcome: Outcome,
        /** FAILED and NOT_ATTEMPTED only: nothing was copied for these. */
        val retryableNames: List<String>,
        /** PARTIAL items need a human look; they are never auto-retried. */
        val attentionNames: List<String>,
    ) {
        /** True when at least one item did not fully complete. */
        val hasIncomplete: Boolean
            get() = outcome != Outcome.ALL_COMPLETED && outcome != Outcome.EMPTY

        fun message(rtl: Boolean): String {
            val parts = mutableListOf<String>()
            fun add(count: Int, ar: String, en: String) {
                if (count > 0) parts += if (rtl) "$ar $count" else "$count $en"
            }
            add(completed, "اكتمل", "completed")
            add(skipped, "تُخطّي", "skipped")
            add(partial, "جزئي", "partial")
            add(failed, "فشل", "failed")
            add(cancelled, "أُلغي", "cancelled")
            add(notAttempted, "لم يُحاول", "not attempted")
            val head = when (outcome) {
                Outcome.ALL_COMPLETED -> if (rtl) "اكتمل النقل" else "Transfer completed"
                Outcome.COMPLETED_WITH_SKIPS, Outcome.ALL_SKIPPED ->
                    if (rtl) "انتهى النقل مع تخطٍّ" else "Transfer finished with skips"
                Outcome.PARTIAL -> if (rtl) "اكتمل النقل جزئيًا" else "Transfer partially completed"
                Outcome.FAILED -> if (rtl) "فشل النقل" else "Transfer failed"
                Outcome.CANCELLED -> if (rtl) "أُلغي النقل" else "Transfer cancelled"
                Outcome.EMPTY -> if (rtl) "لا عناصر للنقل" else "No items to transfer"
            }
            // Inconsistent hand-built summaries stay honest: positive
            // counts are shown even when total claims 0, and a positive
            // total with no positive counts gets the head alone rather
            // than a trailing colon with no categories after it.
            if (parts.isEmpty()) {
                return if (total == 0) {
                    if (rtl) "لا عناصر للنقل" else "No items to transfer"
                } else head
            }
            return head + ": " + parts.joinToString(if (rtl) "، " else ", ")
        }
    }

    fun summarize(results: List<ItemResult>): Summary {
        fun count(status: CrossAccountTransfer.ItemStatus) = results.count { it.status == status }
        val completed = count(CrossAccountTransfer.ItemStatus.COMPLETED)
        val skipped = count(CrossAccountTransfer.ItemStatus.SKIPPED)
        val partial = count(CrossAccountTransfer.ItemStatus.PARTIAL)
        val failed = count(CrossAccountTransfer.ItemStatus.FAILED)
        val cancelled = count(CrossAccountTransfer.ItemStatus.CANCELLED)
        val notAttempted = count(CrossAccountTransfer.ItemStatus.NOT_ATTEMPTED)
        val outcome = when {
            results.isEmpty() -> Outcome.EMPTY
            cancelled > 0 -> Outcome.CANCELLED
            partial > 0 -> Outcome.PARTIAL
            failed > 0 || notAttempted > 0 ->
                if (completed > 0 || skipped > 0) Outcome.PARTIAL else Outcome.FAILED
            completed > 0 && skipped > 0 -> Outcome.COMPLETED_WITH_SKIPS
            skipped > 0 -> Outcome.ALL_SKIPPED
            else -> Outcome.ALL_COMPLETED
        }
        return Summary(
            total = results.size,
            completed = completed,
            skipped = skipped,
            partial = partial,
            failed = failed,
            cancelled = cancelled,
            notAttempted = notAttempted,
            outcome = outcome,
            retryableNames = results.filter {
                it.status == CrossAccountTransfer.ItemStatus.FAILED ||
                    it.status == CrossAccountTransfer.ItemStatus.NOT_ATTEMPTED
            }.map { it.name },
            attentionNames = results.filter {
                it.status == CrossAccountTransfer.ItemStatus.PARTIAL
            }.map { it.name },
        )
    }
}
