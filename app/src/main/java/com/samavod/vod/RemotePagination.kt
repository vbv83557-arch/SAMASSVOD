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
        // Presized for the whole append: the previous sequence-toHashSet
        // grew and rehashed from the default capacity on large pages, and
        // toMutableList copied without room for the incoming page.
        val result = ArrayList<RemoteEntry>(existing.size + incoming.size)
        result.addAll(existing)
        val paths = HashSet<String>(existing.size + incoming.size)
        for (item in existing) paths.add(item.path)
        for (item in incoming) {
            if (paths.add(item.path)) result.add(item)
        }
        return result
    }
    fun page(items: List<RemoteEntry>, offset: Int, pageSize: Int): List<RemoteEntry> {
        require(offset >= 0) { "Page offset cannot be negative" }
        require(pageSize > 0) { "Page size must be positive" }
        // drop(offset).take(pageSize) copied every remaining item before
        // keeping one page; copy only the page window instead. The end
        // index is computed without offset + pageSize overflow.
        if (offset >= items.size) return emptyList()
        val remaining = items.size - offset
        val end = if (pageSize >= remaining) items.size else offset + pageSize
        return items.subList(offset, end).toList()
    }
}
