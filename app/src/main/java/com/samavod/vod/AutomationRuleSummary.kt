package com.samavod.vod

import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

/**
 * Prompt 12 rule-card summary outside MainActivity.
 *
 * The card described a rule's conditions in English codes with raw byte
 * counts even in the Arabic interface — «ext=mkv • name~حلقة •
 * min=1073741824B • after=2026-01-01 → MOVE /Archive» — so the user
 * could not tell at a glance what a saved rule would actually match
 * before previewing or enabling it. This renders the same conditions
 * as a readable sentence in the app's two languages, with sizes in
 * KB/MB/GB like the file cards.
 *
 * A rule with no condition at all (possible in a restored backup;
 * [OrganizationRuleEngine.validate] rejects saving one) is labelled
 * as such instead of implying it matches everything — matching
 * already refuses it.
 */
internal object AutomationRuleSummary {

    /** Conditions, then the action and target: «… • نقل إلى /Archive». */
    fun summary(rule: AutomationRule, arabic: Boolean): String {
        val conditions = conditions(rule, arabic)
        val head = if (conditions.isEmpty()) {
            if (arabic) "بدون شروط مطابقة" else "No matching conditions"
        } else {
            conditions.joinToString(" • ")
        }
        return head + " • " + actionLabel(rule.move, arabic) + " " +
            OrganizationRuleEngine.canonicalRulePath(rule.targetPath)
    }

    /** One readable phrase per condition the rule actually sets. */
    fun conditions(rule: AutomationRule, arabic: Boolean): List<String> {
        val parts = mutableListOf<String>()
        if (rule.extension.isNotBlank()) {
            val extension = "." + OrganizationRuleEngine.canonicalExtension(rule.extension)
            parts += if (arabic) "الامتداد $extension" else "Extension $extension"
        }
        if (rule.containsText.isNotBlank()) {
            val contains = OrganizationRuleEngine.canonicalContainsText(rule.containsText)
            parts += if (arabic) "الاسم يحتوي «$contains»"
            else "Name contains \"$contains\""
        }
        // A minimum of 0 and a from-epoch date narrow nothing (validate
        // refuses them without a real condition); do not dress them up
        // as scoping on the card beside one either.
        sizeLabel(rule.minSizeBytes?.takeIf { it > 0L }, rule.maxSizeBytes, arabic)?.let { parts += it }
        if (rule.modifiedAfterMillis != null && rule.modifiedAfterMillis > 0L) {
            val date = dateLabel(rule.modifiedAfterMillis)
            parts += if (arabic) "عُدّل من $date" else "Modified from $date"
        }
        if (rule.modifiedBeforeMillis != null) {
            val date = dateLabel(rule.modifiedBeforeMillis)
            parts += if (arabic) "عُدّل حتى $date" else "Modified until $date"
        }
        if (rule.pathPrefix.isNotBlank()) {
            // "Inside /" reads as scoped but covers every folder; say
            // so on the card (validate refuses it as the only condition).
            val rootScope = rule.pathPrefix.trim().trim('/').isEmpty()
            parts += when {
                rootScope && arabic -> "في كل المجلدات"
                rootScope -> "In all folders"
                arabic -> "داخل ${OrganizationRuleEngine.canonicalRulePath(rule.pathPrefix)}"
                else -> "Inside ${OrganizationRuleEngine.canonicalRulePath(rule.pathPrefix)}"
            }
        }
        return parts
    }

    fun actionLabel(move: Boolean, arabic: Boolean): String =
        if (arabic) if (move) "نقل إلى" else "نسخ إلى"
        else if (move) "Move to" else "Copy to"

    private fun sizeLabel(min: Long?, max: Long?, arabic: Boolean): String? = when {
        min != null && max != null ->
            if (arabic) "الحجم بين ${readableSize(min)} و${readableSize(max)}"
            else "Size between ${readableSize(min)} and ${readableSize(max)}"
        min != null ->
            if (arabic) "الحجم ${readableSize(min)} فأكثر"
            else "Size at least ${readableSize(min)}"
        max != null ->
            if (arabic) "الحجم حتى ${readableSize(max)}"
            else "Size up to ${readableSize(max)}"
        else -> null
    }

    // Same UTC calendar date the editor's yyyy-MM-dd fields round-trip:
    // "from" is that day's start, "until" its last millisecond.
    private fun dateLabel(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

    // Same 1024-based wording as the file cards (FileManagerUiRenderer).
    private fun readableSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB", "PB")
        var value = bytes.toDouble()
        var unit = -1
        do {
            value /= 1024.0
            unit++
        } while (value >= 1024.0 && unit < units.lastIndex)
        var formatted = String.format(Locale.ROOT, "%.1f", value)
        // 1023.999... KB would print as "1024.0 KB"; promote to the
        // next unit ("1.0 MB") when one is available. PB is the last
        // unit, so values there keep growing in PB as before.
        if (formatted == "1024.0" && unit < units.lastIndex) {
            value /= 1024.0
            unit++
            formatted = String.format(Locale.ROOT, "%.1f", value)
        }
        return "$formatted ${units[unit]}"
    }
}
