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

    /**
     * Plans duplicate-only deletion. Requested URIs which are no longer in a current duplicate
     * group are stale and must never be treated as ordinary delete requests.
     *
     * One pass per group: de-duplication by URI (first occurrence wins, as
     * distinctBy did), the selected/unselected split, and the survivor
     * (newest modified, then largest URI) are all tracked together instead
     * of materializing distinct/flattened/filtered copies of every group.
     * Insertion order into deletable/retained is unchanged.
     */
    fun plan(groups: List<List<MediaItem>>, requestedUris: Set<String>): LocalDuplicateCleanupPlan {
        val members = HashSet<String>()
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        for (group in groups) {
            val seen = HashSet<String>()
            var distinctCount = 0
            var selected: MutableList<String>? = null
            var unselected: MutableList<String>? = null
            var survivor: MediaItem? = null
            for (item in group) {
                if (!seen.add(item.uri)) continue
                distinctCount++
                if (item.uri in requestedUris) {
                    (selected ?: mutableListOf<String>().also { selected = it }).add(item.uri)
                } else {
                    (unselected ?: mutableListOf<String>().also { unselected = it }).add(item.uri)
                }
                val current = survivor
                if (current == null || item.modified > current.modified ||
                    (item.modified == current.modified && item.uri > current.uri)
                ) {
                    survivor = item
                }
            }
            if (distinctCount <= 1) continue
            members.addAll(seen)
            val selectedUris = selected ?: continue
            val unselectedUris = unselected
            if (!unselectedUris.isNullOrEmpty()) {
                // Every unselected copy remains untouched; list all of them in the confirmation.
                retained.addAll(unselectedUris)
                deletable.addAll(selectedUris)
            } else {
                val keep = survivor ?: continue
                retained += keep.uri
                for (uri in selectedUris) {
                    if (uri != keep.uri) deletable += uri
                }
            }
        }

        return LocalDuplicateCleanupPlan(deletable, retained, requestedUris - members)
    }

    fun protectedUris(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> {
        val protected = linkedSetOf<String>()
        for (group in groups) {
            val seen = HashSet<String>()
            var distinctCount = 0
            var allSelected = true
            var survivor: MediaItem? = null
            for (item in group) {
                if (!seen.add(item.uri)) continue
                distinctCount++
                if (item.uri !in requestedUris) {
                    // One unselected distinct copy settles this group: nothing is protected.
                    allSelected = false
                    break
                }
                val current = survivor
                if (current == null || item.modified > current.modified ||
                    (item.modified == current.modified && item.uri > current.uri)
                ) {
                    survivor = item
                }
            }
            if (allSelected && distinctCount > 1) {
                survivor?.let { protected += it.uri }
            }
        }
        return protected
    }

    /** General Library deletion keeps its existing semantics; duplicate-only deletion uses plan(). */
    fun safeSelection(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> =
        requestedUris - protectedUris(groups, requestedUris)
}
