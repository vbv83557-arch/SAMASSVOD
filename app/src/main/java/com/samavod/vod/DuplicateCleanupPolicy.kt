package com.samavod.vod

/** Prevents a bulk duplicate-cleanup selection from removing every indexed copy in a group. */
internal object DuplicateCleanupPolicy {
    fun protectedUris(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> =
        groups.mapNotNull { group ->
            val uris = group.map { it.uri }.toSet()
            if (uris.size > 1 && uris.all { it in requestedUris }) {
                group.maxByOrNull { it.modified }?.uri
            } else {
                null
            }
        }.toSet()

    fun safeSelection(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> =
        requestedUris - protectedUris(groups, requestedUris)
}
