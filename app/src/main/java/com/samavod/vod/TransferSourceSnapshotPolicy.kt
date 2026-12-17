package com.samavod.vod

import java.util.Locale

/**
 * Move-safety snapshot comparison (Prompt 13, item 113).
 *
 * A cross-account directory copy enumerates the source children page by page.
 * If the source folder changes while copying (a file is added, removed,
 * resized, or replaced by a folder), the destination no longer mirrors the
 * source, so a move must retain the source folder instead of deleting a
 * version that was never fully copied. The same applies to a single file
 * whose size changed after it was verified at the destination.
 *
 * Pure and deterministic: callers supply the before/after observations.
 * A stale (cached) listing can never prove "unchanged", so it is treated as
 * changed by [directoryChanged] callers via [isProvablyUnchanged].
 */
internal object TransferSourceSnapshotPolicy {

    /** One observed child: name (case-insensitive), kind, and file size. */
    data class Child(val name: String, val isDirectory: Boolean, val size: Long)

    fun childOf(item: FileItem): Child =
        Child(item.name.lowercase(Locale.ROOT), item.isDirectory, if (item.isDirectory) 0L else item.size)

    /** True when the two child observations differ in any name, kind, or size. */
    fun directoryChanged(before: List<Child>, after: List<Child>): Boolean {
        if (before.size != after.size) return true
        val beforeByName = before.associateBy { it.name }
        if (beforeByName.size != before.size) return true // duplicate names: cannot prove a match
        return after.any { child -> beforeByName[child.name] != child }
    }

    /**
     * A directory may only be treated as fully copied (and, for a move, its
     * source deleted) when both listings were fresh and identical.
     */
    fun isProvablyUnchanged(
        before: List<Child>,
        beforeStale: Boolean,
        after: List<Child>,
        afterStale: Boolean
    ): Boolean = !beforeStale && !afterStale && !directoryChanged(before, after)

    /** True when a copied file's source size no longer matches what was verified. */
    fun fileChanged(copiedSize: Long, currentSourceSize: Long): Boolean =
        copiedSize != currentSourceSize
}
