package com.samavod.vod

internal data class DuplicateCleanupResult(
    val deletedUris: Set<String>,
    val failedUris: Set<String>,
    val skippedUris: Set<String>,
    val retainedUris: Set<String>
)

class DuplicateCleanupEngine(
    private val groupsProvider: () -> List<List<MediaItem>>,
    private val itemsProvider: () -> List<MediaItem>,
    private val existsItem: (MediaItem) -> Boolean,
    private val deleteItem: (MediaItem) -> Boolean,
) {
    constructor(db: ScanDatabase, ops: FileOps) :
        this(db::dupes, db::items, ops::exists, ops::delete)

    fun groups() = groupsProvider()

    fun reclaimable(group: List<MediaItem>): Long {
        val distinct = group.distinctBy { it.uri }
        val survivor = distinct.maxWithOrNull(compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri
        return distinct.filterNot { it.uri == survivor }.sumOf { it.size }
    }

    fun keepNewest(group: List<MediaItem>) =
        group.distinctBy { it.uri }
            .maxWithOrNull(compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri

    fun previewDuplicates(uris: Set<String>): LocalDuplicateCleanupPlan =
        DuplicateCleanupPolicy.plan(groupsProvider(), uris)

    /**
     * Rebuilds duplicate groups and verifies SAF availability before every deletion.
     * A stale selection is skipped; one failed item does not stop other safe deletions.
     */
    fun removeDuplicates(uris: Set<String>): DuplicateCleanupResult {
        val deleted = linkedSetOf<String>()
        val failed = linkedSetOf<String>()
        val skipped = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        // Verify current indexed groups once up front; do not issue a SAF query for every
        // duplicate in every group after each individual deletion.
        val verifiedGroups = groups().map { group -> group.filter { ops.exists(it) } }
        val multiCopyGroups = verifiedGroups.filter { it.size > 1 }
        val singleCopyUris = verifiedGroups.filter { it.size == 1 }.flatten().mapTo(linkedSetOf()) { it.uri }
        val multiCopyUris = multiCopyGroups.flatten().mapTo(linkedSetOf()) { it.uri }
        val plan = DuplicateCleanupPolicy.plan(multiCopyGroups, uris)

        retained += plan.retainedUris
        retained += singleCopyUris.intersect(uris)
        skipped += uris - multiCopyUris - singleCopyUris

        multiCopyGroups.forEach { group ->
            val groupUris = group.mapTo(linkedSetOf()) { it.uri }
            val selected = group.filter { it.uri in uris }
            if (selected.isEmpty()) return@forEach

            var survivor = plan.retainedUris.firstOrNull { it in groupUris }
                ?.let { uri -> group.firstOrNull { it.uri == uri } }
                ?: return@forEach
            val deleteQueue = selected.filter { it.uri in plan.deletableUris }.toMutableList()

            while (deleteQueue.isNotEmpty()) {
                val candidate = deleteQueue.removeAt(0)
                if (!ops.exists(candidate)) {
                    skipped += candidate.uri
                    continue
                }

                // Recheck the survivor immediately before each delete. If it disappeared,
                // promote another still-existing copy and remove it from the delete queue.
                if (survivor.uri == candidate.uri || !ops.exists(survivor)) {
                    retained.remove(survivor.uri)
                    val alternative = group
                        .filterNot { it.uri == candidate.uri || it.uri in deleted }
                        .sortedWith(compareByDescending<MediaItem> { it.modified }.thenByDescending { it.uri })
                        .firstOrNull { ops.exists(it) }
                    if (alternative == null) {
                        skipped += candidate.uri
                        continue
                    }
                    survivor = alternative
                    retained += survivor.uri
                    deleteQueue.removeAll { it.uri == survivor.uri }
                }

                if (ops.delete(candidate)) deleted += candidate.uri else failed += candidate.uri
            }
        }

        return DuplicateCleanupResult(deleted, failed, skipped, retained)
    }

    /** Existing general Library deletion semantics; duplicate-only cleanup uses removeDuplicates(). */
    fun remove(uris: Set<String>): Int {
        val safe = DuplicateCleanupPolicy.safeSelection(groupsProvider(), uris)
        var count = 0
        itemsProvider().filter { it.uri in safe }.forEach { if (deleteItem(it)) count++ }
        return count
    }

    /** Unknown or tied modification times are not enough evidence to auto-select an "older" copy. */
    fun autoSelect(group: List<MediaItem>): Set<String> {
        val distinct = group.distinctBy { it.uri }
        if (distinct.size < 2 || distinct.any { it.modified <= 0L }) return emptySet()
        val newestModified = distinct.maxOf { it.modified }
        return distinct.filter { it.modified < newestModified }.mapTo(linkedSetOf()) { it.uri }
    }
}