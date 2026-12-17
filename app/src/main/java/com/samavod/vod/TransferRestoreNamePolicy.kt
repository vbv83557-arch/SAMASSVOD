package com.samavod.vod

/**
 * Prompt 13 (item 113): name used when a confirmed REPLACE is rolled back.
 *
 * Destination lookup is case-insensitive, so the existing item may be
 * `Movie.mkv` while the incoming target name is `movie.mkv`. Restoring the
 * preserved backup under the incoming name would silently rename the
 * original item (and could collide with a case-variant sibling). Rollback
 * must restore the exact original name; the incoming name is only a
 * fallback when the original is not a safe path segment.
 */
object TransferRestoreNamePolicy {
    fun restoreName(originalExistingName: String, incomingTargetName: String): String =
        if (RemoteRenamePolicy.isSafeSegment(originalExistingName)) originalExistingName
        else incomingTargetName
}
