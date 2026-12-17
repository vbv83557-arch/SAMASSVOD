package com.samavod.vod

/**
 * Pure decision for the last check before a move deletes its source.
 *
 * Copy verification proves the destination was correct at upload time, but
 * another client can delete or replace it before the source is removed.
 * Deleting the source on the stale verification could lose the only copy,
 * so the destination is observed once more and only [VERIFIED] allows the
 * source deletion to proceed. Every other outcome retains the source.
 */
internal enum class TransferDestinationRecheck {
    /** Destination still matches what was copied; source may be deleted. */
    VERIFIED,
    /** Destination no longer exists. */
    MISSING,
    /** Destination exists but is not what was copied (kind, size or hash). */
    CHANGED,
    /** Destination could not be observed; never delete on a guess. */
    UNVERIFIABLE
}

internal object TransferDestinationRecheckPolicy {
    /**
     * @param observedIsDirectory null when the destination was not found.
     * @param hashMatch true/false when both sides expose a comparable hash,
     *   null when size is the only available check (same rule as upload
     *   verification). Ignored for directories, whose children were each
     *   verified during the copy; only the folder itself is re-observed.
     */
    fun decide(
        expectedIsDirectory: Boolean,
        expectedSize: Long,
        hashMatch: Boolean?,
        observedIsDirectory: Boolean?,
        observedSize: Long?
    ): TransferDestinationRecheck {
        if (observedIsDirectory == null) return TransferDestinationRecheck.MISSING
        if (observedIsDirectory != expectedIsDirectory) return TransferDestinationRecheck.CHANGED
        if (expectedIsDirectory) return TransferDestinationRecheck.VERIFIED
        if (observedSize == null || observedSize != expectedSize) return TransferDestinationRecheck.CHANGED
        if (hashMatch == false) return TransferDestinationRecheck.CHANGED
        return TransferDestinationRecheck.VERIFIED
    }

    /** Source deletion is allowed only on a fresh verified destination. */
    fun mayDeleteSource(recheck: TransferDestinationRecheck): Boolean =
        recheck == TransferDestinationRecheck.VERIFIED
}
