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

/**
 * Prompt 12 preview-all-pages decision, extracted pure so the paging loop in
 * MainActivity only fetches and this decides. The old loop trusted `total`
 * alone: a server repeating the same page (or returning empty pages) while
 * claiming a larger total was paged up to 1,000 times before failing, where
 * the file-manager loaders already stop on no progress. A page that adds no
 * new entries before the claimed total is reached now fails fast instead of
 * silently previewing a partial folder as if it were complete.
 */
internal object RulePreviewPaging {
    enum class Decision { CONTINUE, COMPLETE, NO_PROGRESS, TOO_LARGE }

    const val PAGE_SIZE = 200
    const val MAX_PAGES = 1000

    fun afterPage(
        page: Int,
        total: Int,
        newItems: Int,
        pageSize: Int = PAGE_SIZE,
        maxPages: Int = MAX_PAGES
    ): Decision {
        if (total <= 0 || page.toLong() * pageSize >= total) return Decision.COMPLETE
        if (newItems <= 0) return Decision.NO_PROGRESS
        if (page >= maxPages) return Decision.TOO_LARGE
        return Decision.CONTINUE
    }

    fun failureMessage(ar: Boolean, decision: Decision): String = when (decision) {
        Decision.NO_PROGRESS ->
            if (ar) "توقّفت المعاينة: الخادم أعاد صفحة بلا عناصر جديدة قبل اكتمال المجلد، فالمعاينة ناقصة. حدّد مسار القاعدة أكثر أو حاول لاحقًا."
            else "Preview stopped: the server returned a page with no new items before the folder was complete, so the preview would be partial. Narrow the rule path or try again later."
        Decision.TOO_LARGE ->
            if (ar) "المجلد أكبر من أن يُعاين بأمان؛ حدّد مسار القاعدة أكثر."
            else "Folder is too large to preview safely; narrow the rule path."
        else -> ""
    }
}
