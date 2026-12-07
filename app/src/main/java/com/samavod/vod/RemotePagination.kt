package com.samavod.vod

/** Computes the next one-based remote page from the number of items already loaded. */
internal object RemotePagination {
    fun nextPage(loadedCount: Int, pageSize: Int): Int {
        require(loadedCount >= 0) { "Loaded item count cannot be negative" }
        require(pageSize > 0) { "Page size must be positive" }
        return loadedCount / pageSize + 1
    }

    /** Appends a page without duplicating paths, preserving the first-seen order. */
    fun appendDistinct(existing: List<RemoteEntry>, incoming: List<RemoteEntry>): List<RemoteEntry> {
        val paths = existing.asSequence().map { it.path }.toHashSet()
        return existing + incoming.filter { paths.add(it.path) }
    }
}
