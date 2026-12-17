package com.samavod.vod

/**
 * Prompt 13 (item 113): before a move deletes the source file, prove the
 * source is still the item that was copied. A same-size replacement by
 * another client during the copy passes a size-only check, so the fresh
 * source identity must also match on exact name, type and — when the
 * server reports it — modification stamp. Hash comparison is handled by
 * the caller with the same comparable-algorithm rule as upload
 * verification. Any doubt retains the source.
 */
internal object TransferSourceRecheckPolicy {
    fun isSameCopiedFile(original: FileItem, fresh: FileItem?): Boolean {
        if (fresh == null) return false
        if (original.isDirectory || fresh.isDirectory) return false
        if (fresh.name != original.name) return false
        if (fresh.size != original.size) return false
        val originalModified = original.modified.trim()
        val freshModified = fresh.modified.trim()
        if (originalModified.isNotEmpty() || freshModified.isNotEmpty()) {
            if (originalModified != freshModified) return false
        }
        return true
    }
}
