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
    private fun survivorAndDistinctSize(group: List<MediaItem>): Triple<MediaItem?, Long, Boolean> {
        val seen = HashSet<String>()
        var survivor: MediaItem? = null
        var total = 0L
        var unknownTime = false
        for (item in group) {
            val key = DuplicateCleanupPolicy.uriKey(item.uri)
            if (key.isBlank() || !seen.add(key)) continue
            if (item.modified <= 0L) unknownTime = true
            // A corrupt negative size contributes nothing, never a
            // negative reclaimable total.
            total += item.size.coerceAtLeast(0L)
            val current = survivor
            if (current == null || item.modified > current.modified ||
                (item.modified == current.modified && item.uri > current.uri)
            ) survivor = item
        }
        return Triple(survivor, total, unknownTime)
    }

    fun reclaimable(group: List<MediaItem>): Long {
        val (survivor, total, _) = survivorAndDistinctSize(group)
        return if (survivor == null) 0L
        else (total - survivor.size.coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    /**
     * The survivor to keep, or null when any distinct copy has an unknown
     * (non-positive) modification time: as in [autoSelect], an unknown
     * time is not enough evidence to rank copies for deletion.
     */
    fun keepNewest(group: List<MediaItem>): String? {
        val (survivor, _, unknownTime) = survivorAndDistinctSize(group)
        return if (unknownTime) null else survivor?.uri
    }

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
        // walk partitions verified groups and collects both URI key sets
        // instead of filter/flatten/map rescans of the whole verified
        // inventory. Twin URI spellings are one copy (uriKey).
        val requestedKeys = uris.mapTo(linkedSetOf()) { DuplicateCleanupPolicy.uriKey(it) }
        val multiCopyGroups = ArrayList<List<MediaItem>>()
        val singleCopyItems = ArrayList<MediaItem>()
        val singleCopyKeys = linkedSetOf<String>()
        val multiCopyKeys = linkedSetOf<String>()
        for (group in groupsProvider()) {
            val verified = DuplicateCleanupPolicy.distinctCopies(group.filter(existsItem))
            when {
                verified.size > 1 -> {
                    multiCopyGroups += verified
                    for (item in verified) multiCopyKeys += DuplicateCleanupPolicy.uriKey(item.uri)
                }
                verified.size == 1 -> {
                    singleCopyItems += verified[0]
                    singleCopyKeys += DuplicateCleanupPolicy.uriKey(verified[0].uri)
                }
            }
        }
        val plan = DuplicateCleanupPolicy.plan(multiCopyGroups, uris)

        for (item in singleCopyItems) {
            if (DuplicateCleanupPolicy.uriKey(item.uri) in requestedKeys) {
                if (existsItem(item)) retained += item.uri else skipped += item.uri
            }
        }
        skipped += uris.filter { val key = DuplicateCleanupPolicy.uriKey(it); key !in multiCopyKeys && key !in singleCopyKeys }

        multiCopyGroups.forEach { initialGroup ->
            val initialKeys = linkedSetOf<String>()
            val deletableKeys = plan.deletableUris.mapTo(linkedSetOf()) { DuplicateCleanupPolicy.uriKey(it) }
            val retainedKeys = plan.retainedUris.mapTo(linkedSetOf()) { DuplicateCleanupPolicy.uriKey(it) }
            val deleteQueue = ArrayList<MediaItem>()
            var anySelected = false
            for (item in initialGroup) {
                val key = DuplicateCleanupPolicy.uriKey(item.uri)
                initialKeys += key
                if (key in requestedKeys) {
                    anySelected = true
                    if (key in deletableKeys) deleteQueue += item
                }
            }
            if (!anySelected) return@forEach

            // Index pointer plus a suppressed set replaces removeAt(0) and
            // removeAll(survivor): a queued copy of a survivor is skipped
            // silently when reached, with no exists/delete calls, exactly
            // as removing it from the queue behaved.
            val suppressedKeys = HashSet<String>()
            var queueIndex = 0
            while (queueIndex < deleteQueue.size) {
                val candidate = deleteQueue[queueIndex++]
                val candidateKey = DuplicateCleanupPolicy.uriKey(candidate.uri)
                if (candidateKey in suppressedKeys) continue
                val currentCandidate = itemsProvider().firstOrNull { DuplicateCleanupPolicy.uriKey(it.uri) == candidateKey }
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
                        val key = DuplicateCleanupPolicy.uriKey(item.uri)
                        if (key == candidateKey) hasCandidate = true
                        else if (key in initialKeys) hasOtherInitial = true
                        if (hasCandidate && hasOtherInitial) break
                    }
                    hasCandidate && hasOtherInitial
                }
                if (currentGroup == null) {
                    skipped += candidate.uri
                    continue
                }

                val preferredSurvivor = currentGroup.firstOrNull {
                    DuplicateCleanupPolicy.uriKey(it.uri) in retainedKeys && DuplicateCleanupPolicy.uriKey(it.uri) != DuplicateCleanupPolicy.uriKey(candidate.uri) && existsItem(it)
                }
                val survivor = preferredSurvivor ?: currentGroup.firstOrNull {
                    DuplicateCleanupPolicy.uriKey(it.uri) != DuplicateCleanupPolicy.uriKey(candidate.uri) && existsItem(it)
                }
                if (survivor == null) {
                    skipped += candidate.uri
                    continue
                }

                suppressedKeys += DuplicateCleanupPolicy.uriKey(survivor.uri)
                if (deleteItem(currentCandidate)) deleted += candidate.uri else failed += candidate.uri
            }

            // Report only policy-retained copies that still exist after all attempts.
            // A candidate whose deletion failed is reported in failedUris, not also retainedUris.
            // A planned survivor that disappears concurrently must never be reported as retained.
            val failedKeys = failed.mapTo(HashSet()) { DuplicateCleanupPolicy.uriKey(it) }
            val skippedKeys = skipped.mapTo(HashSet()) { DuplicateCleanupPolicy.uriKey(it) }
            val deletedKeys = deleted.mapTo(HashSet()) { DuplicateCleanupPolicy.uriKey(it) }
            val remainingUris = linkedSetOf<String>()
            for (item in itemsProvider()) {
                val key = DuplicateCleanupPolicy.uriKey(item.uri)
                if (key in initialKeys && key !in failedKeys &&
                    key !in skippedKeys && key !in deletedKeys && existsItem(item)
                ) remainingUris += item.uri
            }
            retained.removeAll { DuplicateCleanupPolicy.uriKey(it) in initialKeys }
            retained += remainingUris
            skipped += plan.retainedUris.filter { DuplicateCleanupPolicy.uriKey(it) in initialKeys && DuplicateCleanupPolicy.uriKey(it) !in remainingUris.map { r -> DuplicateCleanupPolicy.uriKey(r) } }
        }

        return DuplicateCleanupResult(deleted, failed, skipped, retained)
    }

    /** Existing general Library deletion semantics; duplicate-only cleanup uses removeDuplicates(). */
    fun remove(uris: Set<String>): Int {
        val safeKeys = DuplicateCleanupPolicy.safeSelection(groupsProvider(), uris)
            .mapTo(linkedSetOf()) { DuplicateCleanupPolicy.uriKey(it) }
        var count = 0
        // Twin spellings of one document are one copy (uriKey, first
        // spelling wins as in distinctCopies): never attempt or count
        // the same document twice.
        val attemptedKeys = HashSet<String>()
        for (item in itemsProvider()) {
            val key = DuplicateCleanupPolicy.uriKey(item.uri)
            if (key in safeKeys && attemptedKeys.add(key) && deleteItem(item)) count++
        }
        return count
    }

    /** Unknown or tied modification times are not enough evidence to auto-select an "older" copy. */
    fun autoSelect(group: List<MediaItem>): Set<String> {
        val seen = HashSet<String>()
        val distinct = ArrayList<MediaItem>()
        var newestModified = Long.MIN_VALUE
        for (item in group) {
            val key = DuplicateCleanupPolicy.uriKey(item.uri)
            if (key.isBlank() || !seen.add(key)) continue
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