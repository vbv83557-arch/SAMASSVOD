package com.samavod.vod

internal data class LocalDuplicateCleanupPlan(
    val deletableUris: Set<String>,
    val retainedUris: Set<String>,
    val staleUris: Set<String>
)

internal data class LocalDocumentSnapshot(
    val name: String,
    val mime: String,
    val size: Long,
    val modified: Long,
    val contentHash: String
)

/** Prevents a bulk duplicate-cleanup selection from removing every indexed copy in a group. */
internal object DuplicateCleanupPolicy {
    /** A SAF document is eligible only while its indexed metadata and content hash still match. */
    fun matchesSnapshot(item: MediaItem, current: LocalDocumentSnapshot): Boolean =
        current.name == item.name &&
            current.mime == item.mime &&
            current.size == item.size &&
            current.modified == item.modified &&
            item.hash.isNotBlank() && current.contentHash == item.hash

    private fun newest(group: List<MediaItem>): MediaItem? =
        group.maxWithOrNull(compareBy<MediaItem> { it.modified }.thenBy { it.uri })

    /**
     * Plans duplicate-only deletion. Requested URIs which are no longer in a current duplicate
     * group are stale and must never be treated as ordinary delete requests.
     */
    fun plan(groups: List<List<MediaItem>>, requestedUris: Set<String>): LocalDuplicateCleanupPlan {
        val distinctGroups = groups
            .map { group -> group.distinctBy { it.uri } }
            .filter { it.size > 1 }
        val members = distinctGroups.flatten().mapTo(linkedSetOf()) { it.uri }
        val stale = requestedUris - members
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        distinctGroups.forEach { group ->
            val selected = group.filter { it.uri in requestedUris }
            if (selected.isEmpty()) return@forEach

            val unselected = group.filterNot { it.uri in requestedUris }
            if (unselected.isNotEmpty()) {
                // Every unselected copy remains untouched; list all of them in the confirmation.
                retained += unselected.map { it.uri }
                deletable += selected.map { it.uri }
            } else {
                val survivor = newest(group) ?: return@forEach
                retained += survivor.uri
                selected.filterNot { it.uri == survivor.uri }.forEach { deletable += it.uri }
            }
        }

        return LocalDuplicateCleanupPlan(deletable, retained, stale)
    }

    fun protectedUris(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> =
        groups.mapNotNull { group ->
            val distinct = group.distinctBy { it.uri }
            if (distinct.size > 1 && distinct.all { it.uri in requestedUris }) {
                newest(distinct)?.uri
            } else {
                null
            }
        }.toSet()

    /** General Library deletion keeps its existing semantics; duplicate-only deletion uses plan(). */
    fun safeSelection(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> =
        requestedUris - protectedUris(groups, requestedUris)
}
