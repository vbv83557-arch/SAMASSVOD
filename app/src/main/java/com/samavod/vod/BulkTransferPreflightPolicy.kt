package com.samavod.vod

import java.util.Locale

internal enum class BulkTransferConflictReason {
    DESTINATION_EXISTS,
    DUPLICATE_SELECTION
}

internal data class BulkTransferConflict(
    val item: RemoteEntry,
    val reason: BulkTransferConflictReason
)

internal data class BulkTransferPreflight(
    val allowed: List<RemoteEntry>,
    val conflicts: List<BulkTransferConflict>
)

/** Deterministic, case-insensitive preflight policy. Conflicting names are never overwritten. */
internal object BulkTransferPreflightPolicy {
    fun evaluate(items: List<RemoteEntry>, existingNames: Set<String>): BulkTransferPreflight {
        val existing = existingNames.mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }
        // Lowercase each selected name once and reuse it for both the
        // duplicate counts and the classification pass below, instead of
        // lowercasing every name twice (groupingBy, then the loop).
        val names = items.map { it.name.lowercase(Locale.ROOT) }
        val counts = mutableMapOf<String, Int>()
        for (name in names) counts[name] = (counts[name] ?: 0) + 1
        val allowed = mutableListOf<RemoteEntry>()
        val conflicts = mutableListOf<BulkTransferConflict>()

        items.forEachIndexed { index, item ->
            val name = names[index]
            when {
                name in existing -> conflicts += BulkTransferConflict(item, BulkTransferConflictReason.DESTINATION_EXISTS)
                (counts[name] ?: 0) > 1 -> conflicts += BulkTransferConflict(item, BulkTransferConflictReason.DUPLICATE_SELECTION)
                else -> allowed += item
            }
        }
        return BulkTransferPreflight(allowed, conflicts)
    }
}
