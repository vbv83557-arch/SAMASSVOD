package com.samavod.vod

/**
 * Bounds the two recursions in a cross-account transfer.
 *
 * Copying a folder recurses once per nesting level, and creating a missing
 * destination folder recurses once per missing ancestor. A source tree (or a
 * destination path) nested thousands of levels deep — corrupt, hostile, or
 * simply pathological — would overflow the operation thread's stack instead
 * of failing cleanly with the source retained. The caps are far above any
 * real media library layout; hitting one stops the transfer before the
 * too-deep entry is created on the destination, and a move never deletes
 * the source because deletion only follows a fully copied top-level entry.
 */
internal object TransferDepthPolicy {
    /** Deepest nesting below a selected top-level entry (depth 0) that may be copied. */
    const val MAX_ENTRY_DEPTH = 128

    /** Most missing destination ancestors that may be created by recursion. */
    const val MAX_MISSING_ANCESTOR_DEPTH = 256

    fun entryDepthAllowed(depth: Int): Boolean = depth in 0..MAX_ENTRY_DEPTH

    fun requireEntryDepth(depth: Int, name: String) {
        require(entryDepthAllowed(depth)) {
            "Transfer stopped: \"$name\" is nested deeper than $MAX_ENTRY_DEPTH folders; " +
                "the source item was retained"
        }
    }

    fun requireMissingAncestorDepth(depth: Int, path: String) {
        require(depth in 0..MAX_MISSING_ANCESTOR_DEPTH) {
            "Destination folder is nested too deeply to create safely: $path"
        }
    }
}
