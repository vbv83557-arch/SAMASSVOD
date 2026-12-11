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

        val verifiedGroups = groupsProvider()
            .map { group -> group.filter(existsItem).distinctBy { it.uri } }
            .filter { it.isNotEmpty() }
        val multiCopyGroups = verifiedGroups.filter { it.size > 1 }
        val singleCopyGroups = verifiedGroups.filter { it.size == 1 }
        val singleCopyUris = singleCopyGroups.flatten().mapTo(linkedSetOf()) { it.uri }
        val multiCopyUris = multiCopyGroups.flatten().mapTo(linkedSetOf()) { it.uri }
        val plan = DuplicateCleanupPolicy.plan(multiCopyGroups, uris)

        singleCopyGroups.flatten().filter { it.uri in uris }.forEach { item ->
            if (existsItem(item)) retained += item.uri else skipped += item.uri
        }
        skipped += uris - multiCopyUris - singleCopyUris

        multiCopyGroups.forEach { initialGroup ->
            val initialUris = initialGroup.mapTo(linkedSetOf()) { it.uri }
            val selected = initialGroup.filter { it.uri in uris }
            if (selected.isEmpty()) return@forEach

            val deleteQueue = selected.filter { it.uri in plan.deletableUris }.toMutableList()
            while (deleteQueue.isNotEmpty()) {
                val candidate = deleteQueue.removeAt(0)
                val currentCandidate = itemsProvider().firstOrNull { it.uri == candidate.uri }
                if (currentCandidate == null || !existsItem(currentCandidate)) {
                    skipped += candidate.uri
                    continue
                }

                // Refresh the database duplicate group so a stale hash/group membership cannot
                // authorize deletion. SAF queries are limited to the candidate and one survivor.
                val currentGroup = groupsProvider().firstOrNull { group ->
                    group.any { it.uri == candidate.uri } &&
                        group.any { it.uri in initialUris && it.uri != candidate.uri }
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

                deleteQueue.removeAll { it.uri == survivor.uri }
                if (deleteItem(currentCandidate)) deleted += candidate.uri else failed += candidate.uri
            }

            // Report only policy-retained copies that still exist after all attempts.
            // A candidate whose deletion failed is reported in failedUris, not also retainedUris.
            // A planned survivor that disappears concurrently must never be reported as retained.
            val remainingUris = itemsProvider()
                .filter { it.uri in initialUris && it.uri !in failed && it.uri !in skipped && it.uri !in deleted && existsItem(it) }
                .mapTo(linkedSetOf()) { it.uri }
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