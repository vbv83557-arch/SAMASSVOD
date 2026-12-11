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
        val pending = uris.toMutableSet()
        val deleted = linkedSetOf<String>()
        val failed = linkedSetOf<String>()
        val skipped = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        while (pending.isNotEmpty()) {
            val verifiedGroups = groupsProvider()
                .map { group -> group.filter(existsItem).distinctBy { it.uri } }
                .filter { it.size > 1 }
            val plan = DuplicateCleanupPolicy.plan(verifiedGroups, pending)

            retained += plan.retainedUris
            skipped += plan.staleUris
            pending.removeAll(plan.retainedUris)
            pending.removeAll(plan.staleUris)

            val nextUri = plan.deletableUris.firstOrNull()
            if (nextUri == null) {
                skipped += pending
                pending.clear()
                break
            }

            val item = itemsProvider().firstOrNull { it.uri == nextUri }
            if (item == null || !existsItem(item)) {
                skipped += nextUri
                pending.remove(nextUri)
                continue
            }

            if (deleteItem(item)) deleted += nextUri else failed += nextUri
            pending.remove(nextUri)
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