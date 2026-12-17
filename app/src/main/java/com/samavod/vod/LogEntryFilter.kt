package com.samavod.vod

/**
 * Pure filtering policy for the Logs screen.
 *
 * Keeps the existing MainActivity behavior: the "all" filter accepts every
 * category, category and query matching are case-insensitive substring checks,
 * and an empty query matches every entry.
 */
internal object LogEntryFilter {
    fun filter(entries: List<String>, category: String, query: String): List<String> =
        // The branch is chosen once: the old predicate re-checked
        // category == "all" and scanned contains("") for every entry.
        when {
            category == "all" && query.isEmpty() -> ArrayList(entries)
            category == "all" -> entries.filter { it.contains(query, ignoreCase = true) }
            query.isEmpty() -> entries.filter { it.contains(category, ignoreCase = true) }
            else -> entries.filter {
                it.contains(category, ignoreCase = true) &&
                    it.contains(query, ignoreCase = true)
            }
        }
}
