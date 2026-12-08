package com.samavod.vod

/** Computes the next one-based remote page from the number of items already loaded. */
internal object RemotePagination {
    fun nextPage(loadedCount: Int, pageSize: Int): Int {
        require(loadedCount >= 0) { "Loaded item count cannot be negative" }
        require(pageSize > 0) { "Page size must be positive" }
        return loadedCount / pageSize + 1
    }

    /** Appends a page without duplicating paths, preserving the first-seen order. */
    fun appendDistinct(existing: List<RemoteEntry>, incoming: List<RemoteEntry>): MutableList<RemoteEntry> {
        val result = existing.toMutableList()
        val paths = existing.asSequence().map { it.path }.toHashSet()
        incoming.forEach { item ->
            if (paths.add(item.path)) result.add(item)
        }
        return result
    }
    fun page(items: List<RemoteEntry>, offset: Int, pageSize: Int): List<RemoteEntry> {
        require(offset >= 0) { "Page offset cannot be negative" }
        require(pageSize > 0) { "Page size must be positive" }
        return items.drop(offset).take(pageSize)
    }
}
