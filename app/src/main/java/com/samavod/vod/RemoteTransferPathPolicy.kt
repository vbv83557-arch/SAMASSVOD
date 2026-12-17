package com.samavod.vod

/**
 * Validates same-account transfer destinations before any OpenList
 * mutation.
 *
 * The same-account guards (into itself, same folder) only ran when
 * the two account strings were literally equal, so the same account
 * spelled another way ("https://Example.COM:443/" against
 * "https://example.com", e.g. a rule account restored from backup
 * against the active account) skipped them entirely and a folder
 * could be moved into itself. Account identity is the canonical
 * one every table now uses; a different host, non-default port or
 * base path stays a different account and keeps the cross-account
 * allowance. Path comparison likewise collapsed only a trailing
 * slash, so "//Movies//Series" as destination missed the folder
 * "/Movies/Series" it names.
 */
internal object RemoteTransferPathPolicy {
    fun validate(
        sourceAccount: String,
        sourcePath: String,
        items: List<RemoteEntry>,
        targetAccount: String,
        targetPath: String,
        arabic: Boolean = false,
    ): String? {
        if (!isSafeAbsolutePath(sourcePath) || !isSafeAbsolutePath(targetPath)) {
            return if (arabic) "مسار المصدر أو الوجهة يحتوي مقطعًا غير صالح؛ اختر مجلدًا آخر." else "Source or destination path contains an invalid path segment"
        }
        val unsafeItem = items.firstOrNull { item ->
            !isSafeSegment(item.name) ||
                !isSafeAbsolutePath(item.path) ||
                item.path.substringAfterLast('/') != item.name
        }
        if (unsafeItem != null) return if (arabic) "أحد العناصر المحددة له مسار مصدر غير صالح: ${unsafeItem.path}" else "A selected item has an invalid source path: ${unsafeItem.path}"
        if (AccountTokenKey.normalize(sourceAccount) != AccountTokenKey.normalize(targetAccount)) return null
        val target = normalize(targetPath)
        val invalidFolder = items.firstOrNull { item ->
            if (!item.isDir) false else {
                val folder = normalize(item.path)
                target == folder || target.startsWith("$folder/")
            }
        }
        if (invalidFolder != null) return if (arabic) "لا يمكن نسخ مجلد أو نقله إلى داخل نفسه؛ اختر وجهة خارج هذا المجلد." else "A folder cannot be copied or moved inside itself"
        val sameParentItem = items.firstOrNull { item ->
            normalize(item.path.substringBeforeLast('/').ifBlank { "/" }) == target
        }
        return if (sameParentItem != null) { if (arabic) "المصدر والوجهة هما المجلد نفسه؛ اختر مجلدًا آخر." else "Source and destination are the same folder" } else null
    }

    private fun isSafeSegment(value: String): Boolean =
        value.isNotBlank() &&
            value != "." &&
            value != ".." &&
            value.none { it == '/' || it == '\\' || it.code < 32 || it.code == 127 }

    private fun isSafeAbsolutePath(value: String): Boolean {
        val path = value.trim()
        if (!path.startsWith('/') || path.contains('\\') || path.any { it.code < 32 || it.code == 127 }) return false
        val segments = path.split('/').drop(1)
        return segments.all { it.isEmpty() || isSafeSegment(it) }
    }

    // Same path identity as ScanDatabase.normalizedEntryPath for the
    // spellings isSafeAbsolutePath lets through (repeated slashes);
    // "." and ".." segments are already rejected above.
    private fun normalize(path: String): String {
        val segments = path.trim().split('/').filter { it.isNotEmpty() }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }
}
