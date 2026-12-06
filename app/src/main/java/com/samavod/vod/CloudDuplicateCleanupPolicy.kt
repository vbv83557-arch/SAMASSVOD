package com.samavod.vod

internal data class CloudDuplicateCleanupPlan(
    val deletableKeys: Set<String>,
    val retainedKeys: Set<String>,
)

/** Keeps at least one verified cloud copy in every duplicate group touched by a delete request. */
internal object CloudDuplicateCleanupPolicy {
    fun key(item: CloudDuplicateItem): String = item.account.baseUrl + "::" + item.file.path

    fun plan(groups: List<RemoteDuplicateGroup>, requestedKeys: Set<String>): CloudDuplicateCleanupPlan {
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()
        groups.forEach { group ->
            val distinct = group.items.distinctBy(::key)
            val selected = distinct.filter { key(it) in requestedKeys }
            if (selected.isEmpty()) return@forEach
            val unselected = distinct.filterNot { key(it) in requestedKeys }
            val survivor = (unselected.ifEmpty { distinct }).maxWithOrNull(
                compareBy<CloudDuplicateItem> { RemoteEntrySorter.modifiedMillis(it.file.modified) ?: Long.MIN_VALUE }
                    .thenBy { it.file.path }
                    .thenBy { it.account.baseUrl }
            ) ?: return@forEach
            val survivorKey = key(survivor)
            retained += survivorKey
            selected.filterNot { key(it) == survivorKey }.forEach { deletable += key(it) }
        }
        return CloudDuplicateCleanupPlan(deletable, retained)
    }
}
