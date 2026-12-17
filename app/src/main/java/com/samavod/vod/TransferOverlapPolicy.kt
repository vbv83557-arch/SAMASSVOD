package com.samavod.vod

import java.util.Locale

internal enum class TransferOverlapReason {
    DUPLICATE_DESTINATION,
    COVERED_BY_SELECTED_FOLDER,
    OVERLAPS_SELECTED_ITEM_ON_MOVE
}

internal data class TransferOverlapInput(
    val sourcePath: String,
    val isDirectory: Boolean,
    val targetParent: String,
    val targetName: String
)

internal data class TransferOverlapDrop(
    val index: Int,
    val coveredByIndex: Int,
    val reason: TransferOverlapReason
)

internal data class TransferOverlapPlan(
    val keptIndices: List<Int>,
    val dropped: List<TransferOverlapDrop>
)

/**
 * Guards a multi-item transfer against entries that cover each other.
 *
 * Selecting a folder together with one of its children (or the same item
 * twice) used to process the child twice: on copy the second pass hit a
 * destination conflict, and on move the folder pass deleted the source
 * before the child pass ran, failing the batch after data had moved.
 * The first entry wins; later covered entries are dropped and reported
 * as skipped by the caller instead of being processed again.
 *
 * Copying the same source to two different destinations stays allowed,
 * as does copying a child elsewhere alongside its folder. On move any
 * source overlap is dropped, because the first pass removes the source
 * the second pass would need.
 */
internal object TransferOverlapPolicy {
    fun plan(entries: List<TransferOverlapInput>, move: Boolean): TransferOverlapPlan {
        val kept = mutableListOf<Int>()
        val dropped = mutableListOf<TransferOverlapDrop>()
        entries.forEachIndexed { index, entry ->
            val cover = kept.firstOrNull { keptIndex ->
                reason(entries[keptIndex], entry, move) != null
            }
            if (cover == null) {
                kept += index
            } else {
                dropped += TransferOverlapDrop(
                    index = index,
                    coveredByIndex = cover,
                    reason = reason(entries[cover], entry, move)!!
                )
            }
        }
        return TransferOverlapPlan(kept, dropped)
    }

    private fun reason(
        kept: TransferOverlapInput,
        later: TransferOverlapInput,
        move: Boolean
    ): TransferOverlapReason? {
        val keptSource = normalize(kept.sourcePath)
        val laterSource = normalize(later.sourcePath)
        val keptDestination = destination(kept)
        val laterDestination = destination(later)
        if (keptDestination == laterDestination) {
            return TransferOverlapReason.DUPLICATE_DESTINATION
        }
        val sourceOverlap = overlaps(keptSource, kept.isDirectory, laterSource, later.isDirectory)
        if (!sourceOverlap) return null
        if (move) return TransferOverlapReason.OVERLAPS_SELECTED_ITEM_ON_MOVE
        // Copy: only a duplicate when the destination nesting mirrors the
        // source nesting, i.e. the folder copy already creates this item.
        val destinationOverlap = overlaps(
            keptDestination, kept.isDirectory, laterDestination, later.isDirectory
        )
        return if (destinationOverlap) {
            TransferOverlapReason.COVERED_BY_SELECTED_FOLDER
        } else {
            null
        }
    }

    /** True when either path equals the other or sits inside it as a folder. */
    private fun overlaps(
        first: String,
        firstIsDirectory: Boolean,
        second: String,
        secondIsDirectory: Boolean
    ): Boolean =
        first == second ||
            (firstIsDirectory && isDescendant(second, first)) ||
            (secondIsDirectory && isDescendant(first, second))

    private fun isDescendant(path: String, ancestor: String): Boolean =
        if (ancestor == "/") path != "/" else path.startsWith("$ancestor/")

    private fun destination(entry: TransferOverlapInput): String {
        val parent = normalize(entry.targetParent)
        val name = entry.targetName.trim().lowercase(Locale.ROOT)
        return if (parent == "/") "/$name" else "$parent/$name"
    }

    private fun normalize(path: String): String {
        val trimmed = path.trim().trimEnd('/')
        val rooted = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return rooted.ifBlank { "/" }.lowercase(Locale.ROOT)
    }
}
