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

/**
 * Deterministic, case-insensitive preflight policy. Conflicting names are
 * never overwritten.
 *
 * Name identity also trims: a destination listed as " movie.mkv " (or a
 * selected item spelled that way) is the same name the transfer would
 * collide with on the server, and two selections differing only by
 * padding are one duplicate selection, not two allowed copies. This is
 * the same trim + case-fold identity TransferConflictPolicy and
 * RemoteRenamePolicy already use; the direction is conservative only —
 * more conflicts reported, never fewer.
 */
internal object BulkTransferPreflightPolicy {
    private fun nameKey(name: String): String = name.trim().lowercase(Locale.ROOT)

    fun evaluate(items: List<RemoteEntry>, existingNames: Set<String>): BulkTransferPreflight {
        val existing = existingNames.mapTo(mutableSetOf()) { nameKey(it) }
        // Key each selected name once and reuse it for both the
        // duplicate counts and the classification pass below, instead of
        // keying every name twice (groupingBy, then the loop).
        val names = items.map { nameKey(it.name) }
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
