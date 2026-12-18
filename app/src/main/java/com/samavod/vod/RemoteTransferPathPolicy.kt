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
        // One pass over the items instead of three firstOrNull scans
        // (ported from the deferred p0 patch onto the current semantics:
        // canonical account identity, slash-collapsing normalize, and the
        // Arabic messages). Error priority is unchanged: the first unsafe
        // item anywhere in the list still wins over the folder/same-parent
        // findings, because the scan returns immediately on it (exactly
        // the item the old first scan reported) and otherwise only records
        // the other findings as flags while continuing to look for an
        // unsafe item; invalid-folder still beats same-parent after it.
        val sameAccount = AccountTokenKey.normalize(sourceAccount) == AccountTokenKey.normalize(targetAccount)
        val target = if (sameAccount) normalize(targetPath) else ""
        var invalidFolder = false
        var sameParent = false
        for (item in items) {
            if (!isSafeSegment(item.name) ||
                !isSafeAbsolutePath(item.path) ||
                item.path.substringAfterLast('/') != item.name
            ) {
                return if (arabic) "أحد العناصر المحددة له مسار مصدر غير صالح: ${item.path}" else "A selected item has an invalid source path: ${item.path}"
            }
            if (!sameAccount) continue
            if (!invalidFolder && item.isDir) {
                val folder = normalize(item.path)
                if (target == folder || target.startsWith("$folder/")) invalidFolder = true
            }
            if (!sameParent &&
                normalize(item.path.substringBeforeLast('/').ifBlank { "/" }) == target
            ) {
                sameParent = true
            }
        }
        if (invalidFolder) return if (arabic) "لا يمكن نسخ مجلد أو نقله إلى داخل نفسه؛ اختر وجهة خارج هذا المجلد." else "A folder cannot be copied or moved inside itself"
        return if (sameParent) { if (arabic) "المصدر والوجهة هما المجلد نفسه؛ اختر مجلدًا آخر." else "Source and destination are the same folder" } else null
    }

    private fun isSafeSegment(value: String): Boolean =
        RemoteRenamePolicy.isSafeSegment(value)

    private fun isSafeAbsolutePath(value: String): Boolean {
        val path = value.trim()
        if (!path.startsWith('/') ||
            path.any { (it != '/' && RemoteRenamePolicy.isSeparator(it)) || RemoteRenamePolicy.isControlCharacter(it) }
        ) return false
        // Walk the segments in place instead of split('/').drop(1), which
        // allocated a list for every item path. Each non-empty segment is
        // still judged by isSafeSegment above, i.e. by the full
        // RemoteRenamePolicy.isSafeSegment delegation -- the deferred
        // patch's range re-implementation of the old simple segment check
        // is deliberately not ported, as it would diverge from that
        // delegation. Empty segments (repeated/trailing slashes) pass,
        // exactly as with split.
        var start = 1
        while (true) {
            val end = path.indexOf('/', start)
            val segmentEnd = if (end == -1) path.length else end
            if (segmentEnd > start && !isSafeSegment(path.substring(start, segmentEnd))) return false
            if (end == -1) return true
            start = end + 1
        }
    }

    // Same path identity as ScanDatabase.normalizedEntryPath for the
    // spellings isSafeAbsolutePath lets through (repeated slashes);
    // "." and ".." segments are already rejected above.
    private fun normalize(path: String): String {
        val segments = path.trim().split('/').filter { it.isNotEmpty() }
        return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
    }
}
