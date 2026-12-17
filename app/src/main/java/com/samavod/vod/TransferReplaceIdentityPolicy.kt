package com.samavod.vod

/**
 * A confirmed REPLACE is consent to destroy one specific destination item:
 * the one shown to the conflict resolver. Between that decision and the
 * rename that parks the old item as `.samavod-backup-*`, another client can
 * replace the destination with a different file under the same name. Parking
 * and later deleting that foreign file would destroy data nobody confirmed
 * replacing, so the destination is re-listed fresh immediately before the
 * rename and must still be the confirmed item.
 *
 * Identity is the exact name, kind, size and modified stamp from the
 * listing, plus the hash when both listings expose one. A missing item, or
 * any difference, means the confirmation no longer describes what is there:
 * abort before any mutation and let the user decide again. This narrows the
 * race window; it cannot remove it (live-server behaviour stays Prompt 17).
 */
internal object TransferReplaceIdentityPolicy {
    fun isSameConfirmedItem(confirmed: FileItem, fresh: FileItem?): Boolean {
        if (fresh == null) return false
        if (fresh.name != confirmed.name) return false
        if (fresh.isDirectory != confirmed.isDirectory) return false
        if (fresh.size != confirmed.size) return false
        if (fresh.modified != confirmed.modified) return false
        val confirmedHash = confirmed.hash?.trim()?.lowercase(java.util.Locale.ROOT)
            ?.takeIf { it.isNotEmpty() }
        val freshHash = fresh.hash?.trim()?.lowercase(java.util.Locale.ROOT)
            ?.takeIf { it.isNotEmpty() }
        if (confirmedHash != null && freshHash != null && confirmedHash != freshHash) return false
        return true
    }
}
