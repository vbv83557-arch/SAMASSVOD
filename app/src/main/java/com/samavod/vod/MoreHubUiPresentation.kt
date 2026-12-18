package com.samavod.vod

internal enum class MoreHubLanguage { ENGLISH, ARABIC }
internal enum class MoreHubCategory(val order: Int) {
    FILE_TOOLS(0), SCAN_TOOLS(1), ORGANIZATION(2), BACKUP(3),
    ANALYTICS(4), ACCOUNTS(5), HELP(6), SETTINGS(7)
}
internal enum class MoreHubAvailability { AVAILABLE, UNAVAILABLE }

/** Host-owned input. Missing features are absent; unavailable entries need an explicit reason. */
internal data class MoreHubFeatureInput(
    val id: String,
    val category: MoreHubCategory,
    val titleEnglish: String,
    val titleArabic: String,
    val descriptionEnglish: String,
    val descriptionArabic: String,
    val availability: MoreHubAvailability,
    val unavailableReasonEnglish: String? = null,
    val unavailableReasonArabic: String? = null,
    val onAction: (() -> Unit)? = null
)
internal data class MoreHubFeatureCard(
    val id: String,
    val category: MoreHubCategory,
    val title: String,
    val description: String,
    val availabilityLabel: String,
    val unavailableReason: String?,
    val isEnabled: Boolean,
    val contentDescription: String,
    val onAction: (() -> Unit)?
)
internal data class MoreHubCategoryGroup(
    val category: MoreHubCategory,
    val title: String,
    val features: List<MoreHubFeatureCard>
)
internal data class MoreHubUiModel(
    val groups: List<MoreHubCategoryGroup>,
    val emptyMessage: String
)

internal object MoreHubUiPresentation {
    fun present(features: List<MoreHubFeatureInput>, language: MoreHubLanguage): MoreHubUiModel {
        val duplicateIds = features.groupingBy { it.id.trim().lowercase() }
            .eachCount().filterValues { it > 1 }.keys
        val accepted = features.filterNot { it.id.trim().lowercase() in duplicateIds }
            .mapNotNull { input ->
            val id = input.id.trim()
            if (id.isBlank()) return@mapNotNull null
            val available = input.availability == MoreHubAvailability.AVAILABLE
            val reason = localizedReason(
                input.unavailableReasonEnglish, input.unavailableReasonArabic, language
            )
            if (available && input.onAction == null) return@mapNotNull null
            if (!available && reason.isNullOrBlank()) return@mapNotNull null

            val title = localized(input.titleEnglish, input.titleArabic, language)
            val description = localized(input.descriptionEnglish, input.descriptionArabic, language)
            if (title.isBlank() || description.isBlank()) return@mapNotNull null
            val status = if (available) {
                if (language == MoreHubLanguage.ARABIC) "متاحة" else "Available"
            } else {
                if (language == MoreHubLanguage.ARABIC) "غير متاحة" else "Unavailable"
            }
            val normalizedReason = reason?.takeUnless { available }
            val accessible = accessibleText(title, description, status, normalizedReason)
            MoreHubFeatureCard(
                id = id, category = input.category, title = title, description = description,
                availabilityLabel = status, unavailableReason = normalizedReason,
                isEnabled = available, contentDescription = accessible,
                onAction = if (available) input.onAction else null
            )
        }
        val groups = MoreHubCategory.values().sortedBy { it.order }.mapNotNull { category ->
            val cards = accepted.filter { it.category == category }
            if (cards.isEmpty()) null else MoreHubCategoryGroup(category, categoryTitle(category, language), cards)
        }
        return MoreHubUiModel(
            groups = groups,
            emptyMessage = if (language == MoreHubLanguage.ARABIC) {
                "لا توجد وظائف إضافية متاحة حاليًا"
            } else "No additional features are available right now"
        )
    }

    /** Current-language text, falling back to the other language when blank. */
    private fun localized(english: String, arabic: String, language: MoreHubLanguage): String {
        val primary = if (language == MoreHubLanguage.ARABIC) arabic else english
        val fallback = if (language == MoreHubLanguage.ARABIC) english else arabic
        return primary.trim().ifBlank { fallback.trim() }
    }

    private fun localizedReason(
        english: String?,
        arabic: String?,
        language: MoreHubLanguage
    ): String? {
        val primary = if (language == MoreHubLanguage.ARABIC) arabic else english
        val fallback = if (language == MoreHubLanguage.ARABIC) english else arabic
        return primary?.trim()?.takeIf { it.isNotBlank() }
            ?: fallback?.trim()?.takeIf { it.isNotBlank() }
    }

    /**
     * Joins the accessible parts with ". " without doubling a period a part
     * already ends with, and folds embedded line breaks to a single space.
     */
    private fun accessibleText(vararg parts: String?): String =
        parts.filterNotNull()
            .map { it.replace(Regex("[ \\t]*\\r?\\n[ \\t\\r\\n]*"), " ").trim() }
            .filter { it.isNotEmpty() }
            .fold(StringBuilder()) { builder, part ->
                when {
                    builder.isEmpty() -> builder.append(part)
                    builder.endsWith('.') -> builder.append(' ').append(part)
                    else -> builder.append(". ").append(part)
                }
            }.toString()

    private fun categoryTitle(category: MoreHubCategory, language: MoreHubLanguage): String {
        val ar = language == MoreHubLanguage.ARABIC
        return when (category) {
            MoreHubCategory.FILE_TOOLS -> if (ar) "أدوات الملفات" else "File tools"
            MoreHubCategory.SCAN_TOOLS -> if (ar) "أدوات الفحص" else "Scan tools"
            MoreHubCategory.ORGANIZATION -> if (ar) "أدوات التنظيم" else "Organization tools"
            MoreHubCategory.BACKUP -> if (ar) "النسخ الاحتياطي" else "Backup"
            MoreHubCategory.ANALYTICS -> if (ar) "التحليلات" else "Analytics"
            MoreHubCategory.ACCOUNTS -> if (ar) "الحسابات" else "Accounts"
            MoreHubCategory.HELP -> if (ar) "مركز التعليمات" else "Help Center"
            MoreHubCategory.SETTINGS -> if (ar) "الإعدادات" else "Settings"
        }
    }
}
