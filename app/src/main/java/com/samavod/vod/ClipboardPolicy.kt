package com.samavod.vod

import java.util.Locale

/**
 * Prompt 12 app-clipboard canonicalisation outside MainActivity.
 *
 * The live copy/cut path only ever writes operation COPY or MOVE, a
 * non-blank source account, and the selected entries, but the row is
 * read back after process death (and any older/hand-edited row is read
 * raw) while the paste path compares literally
 * (operation == "MOVE" in MainActivity):
 * - " move " / "Move" was not "MOVE", so a cut silently pasted as a
 *   copy, and an unknown operation ("DELETE") also copied;
 * - each entry's signed raw URL (RemoteEntry.url, filled from rawUrl)
 *   was persisted in SQLite indefinitely, although paste re-resolves
 *   everything from account + path and never reads it;
 * - blank/root/duplicate-spelled item paths ("", "/",
 *   "//Movies//a.mkv" beside "/Movies/a.mkv") pasted nothing, the
 *   whole root, or the same file twice;
 * - a blank source account showed a ready-to-paste banner whose paste
 *   could only fail.
 *
 * Canonical form honours a clear COPY/MOVE spelling and fails inert
 * otherwise: an unknown operation, a blank account, or no usable item
 * means no clipboard at all instead of a copy the user never asked
 * for. The signed URL is dropped on save and on read. The account is
 * only trimmed, never respelled: the paste lookup still compares it
 * literally against the stored account URL, so canonicalising its
 * spelling here could break a paste that works today (that lookup is
 * MainActivity's to normalise on both sides). A padded segment
 * ("/Movies ") is a real folder name and is kept; ".." is kept as
 * written, exactly as in ScanDatabase.normalizedEntryPath.
 */
internal object ClipboardPolicy {

    fun canonical(
        snapshot: ClipboardSnapshot,
        now: Long = System.currentTimeMillis()
    ): ClipboardSnapshot? {
        val operation = when (snapshot.operation.trim().uppercase(Locale.ROOT)) {
            "COPY" -> "COPY"
            "MOVE" -> "MOVE"
            else -> return null
        }
        val account = snapshot.sourceAccount.trim()
        if (account.isBlank()) return null
        val items = snapshot.items
            .mapNotNull { item ->
                val path = normalizePath(item.path)
                // Blank and root entries have nothing pasteable.
                if (path.isBlank() || path == "/") return@mapNotNull null
                item.copy(
                    name = item.name.ifBlank { path.substringAfterLast('/') },
                    path = path,
                    size = item.size.coerceAtLeast(0L),
                    modified = item.modified.trim(),
                    // Signed raw URL: never persisted, never read back.
                    url = "",
                    hash = item.hash?.trim()?.ifBlank { null }
                )
            }
            .distinctBy { it.path }
        if (items.isEmpty()) return null
        return snapshot.copy(
            sourceAccount = account,
            sourcePath = normalizePath(snapshot.sourcePath).ifBlank { "/" },
            operation = operation,
            created = snapshot.created.coerceIn(0L, now),
            items = items
        )
    }

    /** Same path identity as ScanDatabase.normalizedEntryPath. */
    fun normalizePath(path: String): String {
        if (path.isBlank()) return ""
        // Only leading padding is outer padding; a trailing space can
        // be part of the last segment's real folder name.
        val trimmed = path.trimStart()
        val segments = trimmed.split('/').filter { it.isNotEmpty() && it != "." }
        return when {
            segments.isEmpty() -> if (trimmed.startsWith('/')) "/" else trimmed
            trimmed.startsWith('/') -> "/" + segments.joinToString("/")
            else -> segments.joinToString("/")
        }
    }
}
