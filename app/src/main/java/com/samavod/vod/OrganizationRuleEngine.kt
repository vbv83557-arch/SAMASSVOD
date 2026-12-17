package com.samavod.vod

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale

/** Pure validation and matching for saved organization rules. */
object OrganizationRuleEngine {
    fun validate(rule: AutomationRule, arabic: Boolean = false): List<String> {
        val errors = mutableListOf<String>()
        if (rule.name.isBlank()) errors += if (arabic) "أدخل اسمًا للقاعدة." else "Rule name is required"
        if (!isSafeAbsolutePath(rule.targetPath)) errors += if (arabic) "اختر مجلد وجهة بمسار مطلق آمن يبدأ بـ /." else "Target path must be an absolute safe path"
        if (rule.extension.isBlank() && rule.containsText.isBlank() &&
            rule.minSizeBytes == null && rule.maxSizeBytes == null &&
            rule.modifiedBeforeMillis == null && rule.modifiedAfterMillis == null &&
            rule.pathPrefix.isBlank()
        ) errors += if (arabic) "أضف شرط مطابقة واحدًا على الأقل." else "At least one matching condition is required"
        if (rule.minSizeBytes != null && rule.minSizeBytes < 0L) errors += if (arabic) "الحد الأدنى للحجم لا يمكن أن يكون سالبًا." else "Minimum size cannot be negative"
        if (rule.maxSizeBytes != null && rule.maxSizeBytes < 0L) errors += if (arabic) "الحد الأقصى للحجم لا يمكن أن يكون سالبًا." else "Maximum size cannot be negative"
        if (rule.minSizeBytes != null && rule.maxSizeBytes != null &&
            rule.minSizeBytes > rule.maxSizeBytes
        ) errors += if (arabic) "الحد الأدنى للحجم أكبر من الحد الأقصى؛ صحّح القيمتين." else "Minimum size cannot exceed maximum size"
        if (rule.modifiedBeforeMillis != null && rule.modifiedAfterMillis != null &&
            rule.modifiedAfterMillis > rule.modifiedBeforeMillis
        ) errors += if (arabic) "تاريخ «بعد» لا يمكن أن يكون أحدث من تاريخ «قبل»؛ صحّح التاريخين." else "Modified-after date cannot be later than modified-before date"
        if (rule.pathPrefix.isNotBlank() && !isSafeAbsolutePath(rule.pathPrefix)) {
            errors += if (arabic) "شرط المسار يجب أن يكون مسارًا مطلقًا آمنًا يبدأ بـ /." else "Path condition must be an absolute safe path"
        }
        if (rule.accountUrl.isNotBlank() &&
            !(rule.accountUrl.startsWith("https://", true) || rule.accountUrl.startsWith("http://", true))
        ) errors += if (arabic) "شرط الحساب يجب أن يكون رابط حساب HTTP(S) صالحًا." else "Account condition must be an HTTP(S) account URL"
        return errors
    }

    fun matchingFiles(
        rule: AutomationRule,
        accountUrl: String,
        items: List<FileItem>
    ): List<FileItem> {
        // P0-04: validate and normalize the rule once for the whole inventory
        // instead of once per candidate file. Matching semantics are unchanged.
        val prepared = prepare(rule, accountUrl)
        if (!prepared.valid) return emptyList()
        return items.filter { item -> matchesPrepared(prepared, item) }
    }

    fun matches(rule: AutomationRule, accountUrl: String, item: FileItem): Boolean =
        matchesPrepared(prepare(rule, accountUrl), item)

    /** Rule state that does not depend on the candidate file, computed once. */
    private class PreparedRule(
        val valid: Boolean,
        val extension: String?,
        val containsText: String?,
        val minSizeBytes: Long?,
        val maxSizeBytes: Long?,
        val modifiedBeforeMillis: Long?,
        val modifiedAfterMillis: Long?,
        val pathPrefixRoot: String?
    )

    private fun prepare(rule: AutomationRule, accountUrl: String): PreparedRule = PreparedRule(
        valid = rule.enabled && validate(rule).isEmpty() &&
            (rule.accountUrl.isBlank() || rule.accountUrl == accountUrl),
        extension = rule.extension.takeIf { it.isNotBlank() }?.removePrefix("."),
        containsText = rule.containsText.takeIf { it.isNotBlank() },
        minSizeBytes = rule.minSizeBytes,
        maxSizeBytes = rule.maxSizeBytes,
        modifiedBeforeMillis = rule.modifiedBeforeMillis,
        modifiedAfterMillis = rule.modifiedAfterMillis,
        pathPrefixRoot = rule.pathPrefix.takeIf { it.isNotBlank() }?.let { normalizePath(it) }
    )

    private fun matchesPrepared(prepared: PreparedRule, item: FileItem): Boolean {
        if (!prepared.valid || item.isDirectory || !isSafeAbsolutePath(item.path)) return false
        if (prepared.extension != null &&
            !item.name.substringAfterLast('.', "").equals(prepared.extension, true)
        ) return false
        if (prepared.containsText != null && !item.name.contains(prepared.containsText, true)) return false
        if (prepared.minSizeBytes != null && (item.size < 0L || item.size < prepared.minSizeBytes)) return false
        if (prepared.maxSizeBytes != null && (item.size < 0L || item.size > prepared.maxSizeBytes)) return false
        if (prepared.pathPrefixRoot != null && !isWithinPath(item.path, prepared.pathPrefixRoot)) return false
        if (prepared.modifiedBeforeMillis != null || prepared.modifiedAfterMillis != null) {
            val modified = parseModifiedMillis(item.modified) ?: return false
            if (prepared.modifiedBeforeMillis != null && modified > prepared.modifiedBeforeMillis) return false
            if (prepared.modifiedAfterMillis != null && modified < prepared.modifiedAfterMillis) return false
        }
        return true
    }

    fun ordered(rules: List<AutomationRule>): List<AutomationRule> =
        // Lowercase each name once instead of once per comparison; the sort
        // keys, tie-breaking and stability are exactly as before.
        rules.map { rule -> rule to rule.name.lowercase(Locale.ROOT) }
            .sortedWith(
                compareByDescending<Pair<AutomationRule, String>> { it.first.priority }
                    .thenBy { it.second }
                    .thenBy { it.first.id }
            )
            .map { it.first }

    private fun isWithinPath(path: String, root: String): Boolean {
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
        // Same segment check as split('/').none { it == "." || it == ".." },
        // without allocating the segment list for every candidate file.
        var segmentStart = 0
        while (true) {
            val slash = path.indexOf('/', segmentStart)
            val segmentEnd = if (slash < 0) path.length else slash
            val segmentLength = segmentEnd - segmentStart
            if (segmentLength == 1 && path[segmentStart] == '.') return false
            if (segmentLength == 2 && path[segmentStart] == '.' && path[segmentStart + 1] == '.') return false
            if (slash < 0) return true
            segmentStart = slash + 1
        }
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
