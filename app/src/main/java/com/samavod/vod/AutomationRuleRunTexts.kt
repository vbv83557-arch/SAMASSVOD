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

    fun resultLabel(status: String, completed: Int, total: Int, arabic: Boolean): String =
        when (status) {
            "Completed" -> if (arabic) "اكتملت: $completed/$total" else "Completed: $completed/$total"
            "Failed" -> if (arabic) "فشلت" else "Failed"
            "Cancelled" -> if (arabic) "أُلغيت" else "Cancelled"
            "Paused" -> if (arabic) "متوقفة مؤقتًا: $completed/$total" else "Paused: $completed/$total"
            "Waiting" -> if (arabic) "بانتظار التنفيذ" else "Queued"
            else -> if (arabic) "قيد التنفيذ: $completed/$total" else "Running: $completed/$total"
        }

    /** Display form of a persisted `operation:<id>|<label>` suffix. */
    fun storedResultLabel(stored: String, arabic: Boolean): String {
        if (!arabic) return stored
        val progress = Regex("""^(Completed|Paused|Running): (\d+)/(\d+)$""").matchEntire(stored)
        if (progress != null) {
            val (status, completed, total) = progress.destructured
            return resultLabel(status, completed.toInt(), total.toInt(), arabic = true)
        }
        return when (stored) {
            "Failed" -> "فشلت"
            "Cancelled" -> "أُلغيت"
            "Queued" -> "بانتظار التنفيذ"
            else -> stored
        }
    }

    fun itemSummary(results: List<AutomationRuleItemResult>, arabic: Boolean): String {
        if (results.isEmpty()) return ""
        val succeeded = results.count { it.status == "Completed" }
        val failed = results.count { it.status == "Failed" }
        val notAttempted = results.count { it.status == "Not attempted" }
        return if (arabic) {
            " • العناصر: $succeeded اكتملت، $failed فشلت، $notAttempted لم تُحاول"
        } else {
            " • Items: $succeeded completed, $failed failed, $notAttempted not attempted"
        }
    }

    fun itemStatusLabel(status: String, arabic: Boolean): String =
        if (!arabic) status else when (status) {
            "Completed" -> "اكتمل"
            "Failed" -> "فشل"
            "Not attempted" -> "لم يُحاول"
            else -> status
        }

    fun itemLine(result: AutomationRuleItemResult, arabic: Boolean): String =
        itemStatusLabel(result.status, arabic) + " • " + result.itemPath +
            if (result.error.isBlank()) "" else "\n" + result.error

    fun moreLine(hidden: Int, arabic: Boolean): String =
        if (arabic) "\n… و$hidden أخرى" else "\n… $hidden more"
}
