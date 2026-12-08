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
        entries.filter { entry ->
            (category == "all" || entry.contains(category, ignoreCase = true)) &&
                entry.contains(query, ignoreCase = true)
        }
}
