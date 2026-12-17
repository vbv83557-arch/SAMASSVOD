package com.samavod.vod

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale

/** Pure validation and matching for saved organization rules. */
object OrganizationRuleEngine {
    fun validate(rule: AutomationRule): List<String> {
        val errors = mutableListOf<String>()
        if (rule.name.isBlank()) errors += "Rule name is required"
        if (!isSafeAbsolutePath(rule.targetPath)) errors += "Target path must be an absolute safe path"
        if (rule.extension.isBlank() && rule.containsText.isBlank() &&
            rule.minSizeBytes == null && rule.maxSizeBytes == null &&
            rule.modifiedBeforeMillis == null && rule.modifiedAfterMillis == null &&
            rule.pathPrefix.isBlank()
        ) errors += "At least one matching condition is required"
        if (rule.minSizeBytes != null && rule.minSizeBytes < 0L) errors += "Minimum size cannot be negative"
        if (rule.maxSizeBytes != null && rule.maxSizeBytes < 0L) errors += "Maximum size cannot be negative"
        if (rule.minSizeBytes != null && rule.maxSizeBytes != null &&
            rule.minSizeBytes > rule.maxSizeBytes
        ) errors += "Minimum size cannot exceed maximum size"
        if (rule.modifiedBeforeMillis != null && rule.modifiedAfterMillis != null &&
            rule.modifiedAfterMillis > rule.modifiedBeforeMillis
        ) errors += "Modified-after date cannot be later than modified-before date"
        if (rule.pathPrefix.isNotBlank() && !isSafeAbsolutePath(rule.pathPrefix)) {
            errors += "Path condition must be an absolute safe path"
        }
        if (rule.accountUrl.isNotBlank() &&
            !(rule.accountUrl.startsWith("https://", true) || rule.accountUrl.startsWith("http://", true))
        ) errors += "Account condition must be an HTTP(S) account URL"
        return errors
    }

    fun matchingFiles(
        rule: AutomationRule,
        accountUrl: String,
        items: List<FileItem>
    ): List<FileItem> {
        if (!rule.enabled || validate(rule).isNotEmpty()) return emptyList()
        if (rule.accountUrl.isNotBlank() && rule.accountUrl != accountUrl) return emptyList()
        return items.filter { item -> matches(rule, accountUrl, item) }
    }

    fun matches(rule: AutomationRule, accountUrl: String, item: FileItem): Boolean {
        if (!rule.enabled || item.isDirectory || !isSafeAbsolutePath(item.path) || validate(rule).isNotEmpty()) return false
        if (rule.accountUrl.isNotBlank() && rule.accountUrl != accountUrl) return false
        if (rule.extension.isNotBlank() &&
            !item.name.substringAfterLast('.', "").equals(rule.extension.removePrefix("."), true)
        ) return false
        if (rule.containsText.isNotBlank() && !item.name.contains(rule.containsText, true)) return false
        if (rule.minSizeBytes != null && (item.size < 0L || item.size < rule.minSizeBytes)) return false
        if (rule.maxSizeBytes != null && (item.size < 0L || item.size > rule.maxSizeBytes)) return false
        if (rule.pathPrefix.isNotBlank() && !isWithinPath(item.path, rule.pathPrefix)) return false
        if (rule.modifiedBeforeMillis != null || rule.modifiedAfterMillis != null) {
            val modified = parseModifiedMillis(item.modified) ?: return false
            if (rule.modifiedBeforeMillis != null && modified > rule.modifiedBeforeMillis) return false
            if (rule.modifiedAfterMillis != null && modified < rule.modifiedAfterMillis) return false
        }
        return true
    }

    fun ordered(rules: List<AutomationRule>): List<AutomationRule> =
        rules.sortedWith(compareByDescending<AutomationRule> { it.priority }.thenBy { it.name.lowercase(Locale.ROOT) }.thenBy { it.id })

    private fun isWithinPath(path: String, prefix: String): Boolean {
        val root = normalizePath(prefix)
        val candidate = normalizePath(path)
        return root == "/" || candidate == root || candidate.startsWith("$root/")
    }

    private fun normalizePath(path: String): String {
        val segments = path.trim().split('/').filter { it.isNotBlank() }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }

    private fun isSafeAbsolutePath(path: String): Boolean {
        if (!path.startsWith('/')) return false
        if (path.contains('\\')) return false
        return path.split('/').none { it == "." || it == ".." }
    }

    private fun parseModifiedMillis(value: String): Long? {
        val normalized = value.trim()
        if (normalized.isEmpty()) return null
        normalized.toLongOrNull()?.let { return if (it in -100_000_000_000L..100_000_000_000L) it * 1000L else it }
        // Common OpenList shape parsed arithmetically (StrictIsoModified,
        // pair 45); anything it does not prove valid falls through to the
        // original parse attempts below, so epoch scaling and the
        // date-only UTC fallback keep their exact semantics.
        StrictIsoModified.parseMillisOrNull(normalized)?.let { return it }
        return runCatching { Instant.parse(normalized).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDate.parse(normalized).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
    }
}
