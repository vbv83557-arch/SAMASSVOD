package com.samavod.vod

/**
 * Prompt 12 run-result wording outside MainActivity. The rule card's
 * last-run line and per-item results dialog were English-only
 * ("Completed: 3/5 • Items: 3 completed, 1 failed…") even in the Arabic
 * interface, unlike the condition summary and state labels prepared
 * earlier. Stored `lastResult` suffixes stay English in the database
 * (they are also exported in backups); [storedResultLabel] translates
 * the known legacy forms at display time and passes anything unknown
 * through unchanged instead of hiding it.
 */
internal object AutomationRuleRunTexts {

    fun resultLabel(status: String, completed: Int, total: Int, arabic: Boolean): String {
        // A merged/hand-edited backup can carry a differently-cased or
        // padded status; known statuses match trimmed and
        // case-insensitively. A truly unknown status is shown as
        // recorded (blank as an explicit unknown), never as Running.
        val trimmed = status.trim()
        return when {
            trimmed.equals("Completed", ignoreCase = true) ->
                if (arabic) "اكتملت: $completed/$total" else "Completed: $completed/$total"
            trimmed.equals("Failed", ignoreCase = true) -> if (arabic) "فشلت" else "Failed"
            trimmed.equals("Cancelled", ignoreCase = true) -> if (arabic) "أُلغيت" else "Cancelled"
            trimmed.equals("Paused", ignoreCase = true) ->
                if (arabic) "متوقفة مؤقتًا: $completed/$total" else "Paused: $completed/$total"
            trimmed.equals("Waiting", ignoreCase = true) ||
                trimmed.equals("Queued", ignoreCase = true) ->
                if (arabic) "بانتظار التنفيذ" else "Queued"
            trimmed.equals("Running", ignoreCase = true) ->
                if (arabic) "قيد التنفيذ: $completed/$total" else "Running: $completed/$total"
            trimmed.isEmpty() ->
                if (arabic) "غير معروفة: $completed/$total" else "Unknown: $completed/$total"
            else -> "$trimmed: $completed/$total"
        }
    }

    /**
     * Display form of a persisted `operation:<id>|<label>` suffix, or of
     * a bare preview label. Every form the rule flow stores is covered:
     * progress, queued-with-count, and the preview outcomes ("No
     * matches", "Previewed N files; not executed", "Preview
     * cancelled/failed") that previously stayed English on the Arabic
     * card. Unknown text passes through unchanged instead of hiding it.
     */
    fun storedResultLabel(stored: String, arabic: Boolean): String {
        if (!arabic) return stored
        val label = stored.trim()
        val progress = Regex(
            """^(Completed|Paused|Running): (\d+)/(\d+)$""",
            RegexOption.IGNORE_CASE
        ).matchEntire(label)
        if (progress != null) {
            val (status, completed, total) = progress.destructured
            // Counts are copied as text (leading zeros dropped), never
            // parsed, so a stored count beyond Int range displays
            // safely like the queued/preview counts below.
            val counts = "${completed.trimStart('0').ifEmpty { "0" }}/" +
                total.trimStart('0').ifEmpty { "0" }
            return when {
                status.equals("Completed", ignoreCase = true) -> "اكتملت: $counts"
                status.equals("Paused", ignoreCase = true) -> "متوقفة مؤقتًا: $counts"
                else -> "قيد التنفيذ: $counts"
            }
        }
        Regex("""^Queued (\d+) files$""").matchEntire(label)?.let {
            return "بانتظار التنفيذ: ${it.groupValues[1]} ملفًا"
        }
        Regex("""^Previewed (\d+) files; not executed$""").matchEntire(label)?.let {
            return "عُاين ${it.groupValues[1]} ملفًا؛ لم تُنفذ"
        }
        return when {
            label.equals("Failed", ignoreCase = true) -> "فشلت"
            label.equals("Cancelled", ignoreCase = true) -> "أُلغيت"
            label.equals("Queued", ignoreCase = true) -> "بانتظار التنفيذ"
            label.equals("No matches", ignoreCase = true) -> "لا توجد ملفات مطابقة"
            label.equals("Preview cancelled", ignoreCase = true) -> "أُلغيت المعاينة"
            label.equals("Preview failed", ignoreCase = true) -> "فشلت المعاينة"
            // Unknown text passes through trimmed, like the known
            // labels are matched after trimming.
            else -> label
        }
    }

    /**
     * Prompt 12 stored last-result spelling: live writes are exactly
     * "operation:<id>|<label>" or a bare preview label, but a merged/
     * hand-edited backup can carry " operation: 12 | Completed: 1/2 ",
     * an upper-case prefix, or a non-positive/unparseable operation
     * id. The card parses the prefix literally, so the padded form
     * hid the per-item results and printed the raw prefix as the
     * label, and a dead id kept pointing at an operation that cannot
     * exist. Canonical form trims both parts, keeps a positive id in
     * the exact live spelling (blank label = "Queued", the card's own
     * default), and drops a dead prefix keeping only its label.
     */
    fun canonicalLastResult(stored: String): String {
        val trimmed = stored.trim()
        if (!trimmed.startsWith("operation:", ignoreCase = true)) return trimmed
        val rest = trimmed.substring("operation:".length)
        val id = rest.substringBefore("|").trim().toLongOrNull()
        val label = if ("|" in rest) rest.substringAfter("|").trim() else ""
        return if (id != null && id > 0L) {
            "operation:$id|" + label.ifBlank { "Queued" }
        } else {
            label
        }
    }

    /**
     * Prompt 12 item-status spelling: live recording writes exactly
     * "Completed"/"Failed"/"Not attempted", but a merged/hand-edited
     * backup can carry " completed " or "FAILED", which the summary
     * counts and the Arabic label compared literally, so the item
     * vanished from every count and printed raw English. Canonicalize
     * the known statuses (trimmed, case-insensitive, inner whitespace
     * collapsed); a blank status becomes "Unknown" instead of claiming
     * an outcome nobody recorded, and any other status passes through
     * trimmed rather than being hidden.
     */
    fun canonicalItemStatus(status: String): String {
        val collapsed = status.trim().replace(Regex("\\s+"), " ")
        return when {
            collapsed.isEmpty() -> "Unknown"
            collapsed.equals("Completed", ignoreCase = true) -> "Completed"
            collapsed.equals("Failed", ignoreCase = true) -> "Failed"
            collapsed.equals("Not attempted", ignoreCase = true) -> "Not attempted"
            collapsed.equals("Unknown", ignoreCase = true) -> "Unknown"
            else -> collapsed
        }
    }

    /**
     * Prompt 12 item-error padding: a merged/hand-edited backup (or a
     * padded live message) can carry an error of spaces only, or one
     * wrapped in blank lines. It was stored, re-exported, and printed
     * verbatim, so the dialog showed empty lines claiming a reason
     * that says nothing. Canonical form is trimmed (blank = no error);
     * inner wording and line breaks are kept as recorded.
     */
    fun canonicalItemError(error: String): String = error.trim()

    fun itemSummary(results: List<AutomationRuleItemResult>, arabic: Boolean): String {
        if (results.isEmpty()) return ""
        val statuses = results.map { canonicalItemStatus(it.status) }
        val succeeded = statuses.count { it == "Completed" }
        val failed = statuses.count { it == "Failed" }
        val notAttempted = statuses.count { it == "Not attempted" }
        val unknown = statuses.size - succeeded - failed - notAttempted
        return if (arabic) {
            " • العناصر: $succeeded اكتملت، $failed فشلت، $notAttempted لم تُحاول" +
                if (unknown > 0) "، $unknown غير معروفة" else ""
        } else {
            " • Items: $succeeded completed, $failed failed, $notAttempted not attempted" +
                if (unknown > 0) ", $unknown unknown" else ""
        }
    }

    fun itemStatusLabel(status: String, arabic: Boolean): String {
        val canonical = canonicalItemStatus(status)
        return if (!arabic) canonical else when (canonical) {
            "Completed" -> "اكتمل"
            "Failed" -> "فشل"
            "Not attempted" -> "لم يُحاول"
            "Unknown" -> "غير معروف"
            else -> canonical
        }
    }

    fun itemLine(result: AutomationRuleItemResult, arabic: Boolean): String =
        itemStatusLabel(result.status, arabic) + " • " + result.itemPath +
            canonicalItemError(result.error).let { if (it.isEmpty()) "" else "\n" + it }

    fun moreLine(hidden: Int, arabic: Boolean): String {
        // Only called when items are hidden, so the count is clamped
        // to a logical minimum of 1 instead of printing 0/negative.
        val count = hidden.coerceAtLeast(1)
        return if (arabic) "\n… و$count أخرى" else "\n… $count more"
    }
}
