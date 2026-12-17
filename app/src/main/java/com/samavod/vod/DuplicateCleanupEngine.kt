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

    // One pass over the group (first copy of a URI wins, as distinctBy did)
    // tracks the survivor — newest modified, URI breaking ties, exactly the
    // old comparator — and the distinct size total, instead of building the
    // distinct list, allocating a comparator and rescanning to sum.
    private fun survivorAndDistinctSize(group: List<MediaItem>): Pair<MediaItem?, Long> {
        val seen = HashSet<String>()
        var survivor: MediaItem? = null
        var total = 0L
        for (item in group) {
            if (!seen.add(item.uri)) continue
            total += item.size
            val current = survivor
            if (current == null || item.modified > current.modified ||
                (item.modified == current.modified && item.uri > current.uri)
            ) survivor = item
        }
        return survivor to total
    }

    fun reclaimable(group: List<MediaItem>): Long {
        val (survivor, total) = survivorAndDistinctSize(group)
        return if (survivor == null) 0L else total - survivor.size
    }

    fun keepNewest(group: List<MediaItem>) = survivorAndDistinctSize(group).first?.uri

    internal fun previewDuplicates(uris: Set<String>): LocalDuplicateCleanupPlan =
        DuplicateCleanupPolicy.plan(groupsProvider(), uris)

    /**
     * Verifies SAF availability once for the initial groups, then refreshes the candidate's
     * current duplicate group and verifies both candidate and survivor before every deletion.
     * A stale selection is skipped; one failed item does not stop other safe deletions.
     */
    internal fun removeDuplicates(uris: Set<String>): DuplicateCleanupResult {
        val deleted = linkedSetOf<String>()
        val failed = linkedSetOf<String>()
        val skipped = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        // existsItem is still consulted for every provided copy in the same
        // order as before; only the pure collection passes are fused: one
        // walk partitions verified groups and collects both URI sets instead
        // of filter/flatten/map rescans of the whole verified inventory.
        val multiCopyGroups = ArrayList<List<MediaItem>>()
        val singleCopyItems = ArrayList<MediaItem>()
        val singleCopyUris = linkedSetOf<String>()
        val multiCopyUris = linkedSetOf<String>()
        for (group in groupsProvider()) {
            val verified = group.filter(existsItem).distinctBy { it.uri }
            when {
                verified.size > 1 -> {
                    multiCopyGroups += verified
                    for (item in verified) multiCopyUris += item.uri
                }
                verified.size == 1 -> {
                    singleCopyItems += verified[0]
                    singleCopyUris += verified[0].uri
                }
            }
        }
        val plan = DuplicateCleanupPolicy.plan(multiCopyGroups, uris)

        for (item in singleCopyItems) {
            if (item.uri in uris) {
                if (existsItem(item)) retained += item.uri else skipped += item.uri
            }
        }
        skipped += uris - multiCopyUris - singleCopyUris

        multiCopyGroups.forEach { initialGroup ->
            val initialUris = linkedSetOf<String>()
            val deleteQueue = ArrayList<MediaItem>()
            var anySelected = false
            for (item in initialGroup) {
                initialUris += item.uri
                if (item.uri in uris) {
                    anySelected = true
                    if (item.uri in plan.deletableUris) deleteQueue += item
                }
            }
            if (!anySelected) return@forEach

            // Index pointer plus a suppressed set replaces removeAt(0) and
            // removeAll(survivor): a queued copy of a survivor is skipped
            // silently when reached, with no exists/delete calls, exactly
            // as removing it from the queue behaved.
            val suppressedUris = HashSet<String>()
            var queueIndex = 0
            while (queueIndex < deleteQueue.size) {
                val candidate = deleteQueue[queueIndex++]
                if (candidate.uri in suppressedUris) continue
                val currentCandidate = itemsProvider().firstOrNull { it.uri == candidate.uri }
                if (currentCandidate == null || !existsItem(currentCandidate)) {
                    skipped += candidate.uri
                    continue
                }

                // Refresh the database duplicate group so a stale hash/group membership cannot
                // authorize deletion. SAF queries are limited to the candidate and one survivor.
                val currentGroup = groupsProvider().firstOrNull { group ->
                    var hasCandidate = false
                    var hasOtherInitial = false
                    for (item in group) {
                        if (item.uri == candidate.uri) hasCandidate = true
                        else if (item.uri in initialUris) hasOtherInitial = true
                        if (hasCandidate && hasOtherInitial) break
                    }
                    hasCandidate && hasOtherInitial
                }
                if (currentGroup == null) {
                    skipped += candidate.uri
                    continue
                }

                val preferredSurvivor = currentGroup.firstOrNull {
                    it.uri in plan.retainedUris && it.uri != candidate.uri && existsItem(it)
                }
                val survivor = preferredSurvivor ?: currentGroup.firstOrNull {
                    it.uri != candidate.uri && existsItem(it)
                }
                if (survivor == null) {
                    skipped += candidate.uri
                    continue
                }

                suppressedUris += survivor.uri
                if (deleteItem(currentCandidate)) deleted += candidate.uri else failed += candidate.uri
            }

            // Report only policy-retained copies that still exist after all attempts.
            // A candidate whose deletion failed is reported in failedUris, not also retainedUris.
            // A planned survivor that disappears concurrently must never be reported as retained.
            val remainingUris = linkedSetOf<String>()
            for (item in itemsProvider()) {
                if (item.uri in initialUris && item.uri !in failed &&
                    item.uri !in skipped && item.uri !in deleted && existsItem(item)
                ) remainingUris += item.uri
            }
            retained.removeAll(initialUris)
            retained += remainingUris
            skipped += plan.retainedUris.intersect(initialUris) - remainingUris
        }

        return DuplicateCleanupResult(deleted, failed, skipped, retained)
    }

    /** Existing general Library deletion semantics; duplicate-only cleanup uses removeDuplicates(). */
    fun remove(uris: Set<String>): Int {
        val safe = DuplicateCleanupPolicy.safeSelection(groupsProvider(), uris)
        var count = 0
        for (item in itemsProvider()) {
            if (item.uri in safe && deleteItem(item)) count++
        }
        return count
    }

    /** Unknown or tied modification times are not enough evidence to auto-select an "older" copy. */
    fun autoSelect(group: List<MediaItem>): Set<String> {
        val seen = HashSet<String>()
        val distinct = ArrayList<MediaItem>()
        var newestModified = Long.MIN_VALUE
        for (item in group) {
            if (!seen.add(item.uri)) continue
            if (item.modified <= 0L) return emptySet()
            distinct += item
            if (item.modified > newestModified) newestModified = item.modified
        }
        if (distinct.size < 2) return emptySet()
        val selected = linkedSetOf<String>()
        for (item in distinct) {
            if (item.modified < newestModified) selected += item.uri
        }
        return selected
    }
}