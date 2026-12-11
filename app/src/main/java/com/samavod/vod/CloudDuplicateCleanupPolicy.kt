package com.samavod.vod

internal data class CloudDuplicateCleanupPlan(
    val deletableKeys: Set<String>,
    val retainedKeys: Set<String>,
    val reviewOnlyKeys: Set<String> = emptySet()
)

/** Keeps at least one verified cloud copy in every duplicate group touched by a delete request. */
internal object CloudDuplicateCleanupPolicy {
    /** Cancellation from a repository verification must stop the whole destructive batch. */
    fun throwIfCancelled(result: ApiResult<*>) {
        if (result == ApiResult.Cancelled) throw InterruptedException("Cloud duplicate verification cancelled")
    }

    fun key(item: CloudDuplicateItem): String = item.account.baseUrl + "::" + item.file.path

    private fun newest(items: List<CloudDuplicateItem>): CloudDuplicateItem? =
        items.maxWithOrNull(
            compareBy<CloudDuplicateItem> { RemoteEntrySorter.modifiedMillis(it.file.modified) ?: Long.MIN_VALUE }
                .thenBy { it.file.path }
                .thenBy { it.account.baseUrl }
        )

    /**
     * Auto-select only when every file has a parseable timestamp and at least one is strictly
     * older. Unknown or tied timestamps require explicit manual selection.
     */
    fun olderKeys(groups: List<RemoteDuplicateGroup>): Set<String> = groups
        .filter { !it.folder && it.confidence == "hash match" }
        .flatMap { group ->
            val distinct = group.items.distinctBy(::key)
            if (distinct.size < 2) return@flatMap emptyList()
            val timestamps = distinct.map { RemoteEntrySorter.modifiedMillis(it.file.modified) }
            if (timestamps.any { it == null }) return@flatMap emptyList()
            val newestMillis = timestamps.filterNotNull().maxOrNull() ?: return@flatMap emptyList()
            distinct.filterIndexed { index, _ -> timestamps[index]!! < newestMillis }.map(::key)
        }.toSet()

    fun plan(groups: List<RemoteDuplicateGroup>, requestedKeys: Set<String>): CloudDuplicateCleanupPlan {
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()
        val reviewOnly = linkedSetOf<String>()
        groups.forEach { group ->
            val distinct = group.items.distinctBy(::key)
            if (group.folder) {
                reviewOnly += distinct.map(::key).filter { it in requestedKeys }
                return@forEach
            }
            val selected = distinct.filter { key(it) in requestedKeys }
            if (selected.isEmpty()) return@forEach
            val unselected = distinct.filterNot { key(it) in requestedKeys }
            val survivor = newest(unselected.ifEmpty { distinct }) ?: return@forEach
            val survivorKey = key(survivor)
            retained += survivorKey
            selected.filterNot { key(it) == survivorKey }.forEach { deletable += key(it) }
        }
        return CloudDuplicateCleanupPlan(deletable, retained, reviewOnly)
    }

    /** Snapshot guard used both before the batch and immediately before each cloud deletion. */
    fun matchesSnapshot(candidate: CloudDuplicateItem, current: FileItem): Boolean =
        current.path == candidate.file.path &&
            current.isDirectory == candidate.file.isDirectory &&
            (current.isDirectory || current.size == candidate.file.size) &&
            current.modified == candidate.file.modified &&
            (candidate.file.hash.isNullOrBlank() || current.hash == candidate.file.hash)
}

/**
 * Executes each cloud duplicate deletion independently. A failed revalidation or delete is
 * reported for that candidate without preventing later safe candidates from being attempted.
 * Cancellation is control flow and must stop the batch immediately.
 */
internal object CloudDuplicateCleanupExecutor {
    fun <T> execute(
        candidates: List<T>,
        attempt: (T) -> String?,
        onFailure: (T, String) -> Unit,
        onProgress: (Int) -> Unit
    ) {
        candidates.forEachIndexed { index, candidate ->
            val failure = try {
                attempt(candidate)
            } catch (cancelled: InterruptedException) {
                throw cancelled
            } catch (error: Exception) {
                error.message ?: "Delete failed"
            }
            if (failure != null) onFailure(candidate, failure)
            onProgress(index + 1)
        }
    }

    /** Re-check cancellation after the final snapshot verification and immediately before delete. */
    fun <T> executeAfterVerification(
        verify: () -> Unit,
        checkpoint: () -> Unit,
        delete: () -> T
    ): T {
        verify()
        checkpoint()
        return delete()
    }
}
