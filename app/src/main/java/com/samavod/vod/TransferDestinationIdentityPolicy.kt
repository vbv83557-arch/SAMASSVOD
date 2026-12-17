package com.samavod.vod

/**
 * Pure decision for the immediate verification after a cross-account upload
 * (Prompt 13, item 113).
 *
 * Size alone is not proof that the destination is the copied file: an empty
 * file and a directory both report size 0, and a server response with a
 * blank or different name (OpenList parses `name`/`is_dir`/`size` with
 * opt* defaults, so a malformed payload yields name="" / is_dir=false /
 * size=0) would previously pass verification for a zero-byte source and be
 * reported COMPLETED — and, on a move, would let the source be deleted
 * against a destination that was never shown to be that file. The observed
 * item must therefore be a non-directory carrying the expected target name
 * (case-insensitively, matching the destination lookup) at the expected
 * size before hash comparison or any source deletion.
 */
internal enum class TransferDestinationIdentity {
    VERIFIED,
    WRONG_KIND,
    WRONG_NAME,
    SIZE_MISMATCH
}

internal object TransferDestinationIdentityPolicy {
    fun decide(
        expectedName: String,
        expectedSize: Long,
        observedName: String,
        observedIsDirectory: Boolean,
        observedSize: Long
    ): TransferDestinationIdentity {
        if (observedIsDirectory) return TransferDestinationIdentity.WRONG_KIND
        if (observedName.isBlank() ||
            !observedName.equals(expectedName, ignoreCase = true)
        ) return TransferDestinationIdentity.WRONG_NAME
        if (observedSize != expectedSize) return TransferDestinationIdentity.SIZE_MISMATCH
        return TransferDestinationIdentity.VERIFIED
    }

    /**
     * A freshly created destination folder is only trusted once it can be
     * listed: a create call that reported success without leaving a listable
     * directory must not let an empty-folder copy (or move, which then
     * deletes the source folder) report COMPLETED.
     */
    fun folderVerified(listSucceeded: Boolean): Boolean = listSucceeded
}
