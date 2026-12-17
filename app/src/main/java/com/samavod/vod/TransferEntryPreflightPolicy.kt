package com.samavod.vod

/**
 * Pure preflight for a cross-account transfer batch (Prompt 13, item 113).
 *
 * Every top-level entry is validated before the first server mutation, so an
 * invalid later entry (mismatched source parent, unsafe destination name,
 * unsafe path, or a file whose size is negative/unknown) can no longer leave
 * earlier entries already copied -- or, for a move, already deleted from the
 * source -- before the batch fails. A negative size also used to reach
 * setFixedLengthStreamingMode only after the destination folder was created
 * and, on replace, after the existing destination was renamed to a backup.
 */
internal object TransferEntryPreflightPolicy {
    data class Invalid(val index: Int, val reason: String)

    /** First invalid entry, or null when the whole batch may proceed. */
    fun firstInvalid(entries: List<CrossAccountTransfer.PathEntry>): Invalid? {
        entries.forEachIndexed { index, entry ->
            invalidReason(entry)?.let { return Invalid(index, it) }
        }
        return null
    }

    /** Reason [entry] must not be attempted, or null when it is safe to try. */
    fun invalidReason(entry: CrossAccountTransfer.PathEntry): String? {
        val item = entry.item
        val expectedParent = item.path.substringBeforeLast('/').trimEnd('/').ifBlank { "/" }
        val normalizedSourceParent = entry.sourceParent.trimEnd('/').ifBlank { "/" }
        if (expectedParent != normalizedSourceParent) {
            return "Source parent does not match selected item path: ${item.path}"
        }
        if (!RemoteRenamePolicy.isSafeSegment(entry.targetName)) {
            return "Destination name is not a safe path segment"
        }
        if (!item.isDirectory && item.size < 0L) {
            return "Source file size is unknown for ${item.name}; transfer was not started"
        }
        return RemoteTransferPathPolicy.validate(
            "source-account", entry.sourceParent,
            listOf(RemoteEntry(item.name, item.path, item.isDirectory, item.size, item.modified)),
            "target-account", entry.targetParent
        )
    }
}
