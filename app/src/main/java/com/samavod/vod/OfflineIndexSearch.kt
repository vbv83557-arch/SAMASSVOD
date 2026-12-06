package com.samavod.vod

/** Searches saved metadata only; it never opens or downloads file content. */
internal object OfflineIndexSearch {
    fun filter(
        entries: List<Pair<AccountProfile, FileItem>>,
        query: String,
        accountUrl: String? = null,
        limit: Int = 500
    ): List<Pair<AccountProfile, FileItem>> {
        val term = query.trim()
        return entries.asSequence()
            .filter { accountUrl.isNullOrBlank() || it.first.baseUrl == accountUrl }
            .filter { term.isBlank() ||
                it.second.name.contains(term, ignoreCase = true) ||
                it.second.path.contains(term, ignoreCase = true) ||
                it.first.name.contains(term, ignoreCase = true)
            }
            .take(limit.coerceAtLeast(0))
            .toList()
    }
}
