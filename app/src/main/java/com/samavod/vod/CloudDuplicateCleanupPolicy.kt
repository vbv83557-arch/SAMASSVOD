package com.samavod.vod

internal data class CloudDuplicateCleanupPlan(
    val deletableKeys: Set<String>,
    val retainedKeys: Set<String>,
    val reviewOnlyKeys: Set<String> = emptySet()
)

/** Keeps at least one verified cloud copy in every duplicate group touched by a delete request. */
internal object CloudDuplicateCleanupPolicy {
    fun key(item: CloudDuplicateItem): String = item.account.baseUrl + "::" + item.file.path

    private fun newest(items: List<CloudDuplicateItem>): CloudDuplicateItem? =
        items.maxWithOrNull(
            compareBy<CloudDuplicateItem> { RemoteEntrySorter.modifiedMillis(it.file.modified) ?: Long.MIN_VALUE }
                .thenBy { it.file.path }
                .thenBy { it.account.baseUrl }
        )

    /** Folder groups are name-only review suggestions, never deletion candidates. */
    fun olderKeys(groups: List<RemoteDuplicateGroup>): Set<String> = groups
        .filterNot { it.folder }
        .flatMap { group ->
            val distinct = group.items.distinctBy(::key)
            val survivor = newest(distinct) ?: return@flatMap emptyList()
            distinct.filterNot { key(it) == key(survivor) }.map(::key)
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
