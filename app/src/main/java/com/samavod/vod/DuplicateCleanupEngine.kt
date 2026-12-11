package com.samavod.vod

internal data class DuplicateCleanupResult(
    val deletedUris: Set<String>,
    val failedUris: Set<String>,
    val skippedUris: Set<String>,
    val retainedUris: Set<String>
)

class DuplicateCleanupEngine(private val db: ScanDatabase, private val ops: FileOps) {
    fun groups() = db.dupes()

    fun reclaimable(group: List<MediaItem>): Long {
        val survivor = group.maxWithOrNull(compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri
        return group.filterNot { it.uri == survivor }.sumOf { it.size }
    }

    fun keepNewest(group: List<MediaItem>) =
        group.maxWithOrNull(compareBy<MediaItem> { it.modified }.thenBy { it.uri })?.uri

    fun previewDuplicates(uris: Set<String>): LocalDuplicateCleanupPlan =
        DuplicateCleanupPolicy.plan(groups(), uris)

    /**
     * Duplicate-only deletion is deliberately stricter than the general Library delete action.
     * Rebuilds the verified groups before every delete, so a stale selection or an unavailable
     * SAF document cannot cause the last remaining copy to be deleted.
     */
    fun removeDuplicates(uris: Set<String>): DuplicateCleanupResult {
        val pending = uris.toMutableSet()
        val deleted = linkedSetOf<String>()
        val failed = linkedSetOf<String>()
        val skipped = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        while (pending.isNotEmpty()) {
            val verifiedGroups = groups()
                .map { group -> group.filter { ops.exists(it) } }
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

            val item = db.items().firstOrNull { it.uri == nextUri }
            if (item == null || !ops.exists(item)) {
                skipped += nextUri
                pending.remove(nextUri)
                continue
            }

            if (ops.delete(item)) deleted += nextUri else failed += nextUri
            pending.remove(nextUri)
        }

        return DuplicateCleanupResult(deleted, failed, skipped, retained)
    }

    /** Existing general Library deletion semantics; not used by duplicate-only cleanup UI. */
    fun remove(uris: Set<String>): Int {
        val safe = DuplicateCleanupPolicy.safeSelection(groups(), uris)
        var count = 0
        db.items().filter { it.uri in safe }.forEach { if (ops.delete(it)) count++ }
        return count
    }

    fun autoSelect(group: List<MediaItem>) =
        group.filter { it.uri != keepNewest(group) }.map { it.uri }.toSet()
}
