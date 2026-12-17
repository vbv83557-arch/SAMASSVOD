package com.samavod.vod

/**
 * Prompt 14: how a tapped favorite opens. The favorites screen treated
 * only kind == "file" as a file and navigated everything else as a
 * folder. But a favorite's kind is not always "file": re-adding and
 * restored backups can carry a MIME kind such as "video/mp4" (the same
 * values recent files store), and those favorites were opened as if
 * their file path were a folder. A MIME kind, or the plain "file"
 * marker, opens as a file; "folder"/"account" and unknown legacy kinds
 * keep navigating, so nothing that worked before changes.
 */
internal object FavoriteOpenTarget {
    fun opensAsFile(kind: String): Boolean {
        val normalized = kind.trim().lowercase()
        return normalized == "file" || '/' in normalized
    }
}
