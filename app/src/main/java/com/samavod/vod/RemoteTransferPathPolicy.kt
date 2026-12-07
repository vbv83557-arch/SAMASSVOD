package com.samavod.vod

/** Validates same-account transfer destinations before any OpenList mutation. */
internal object RemoteTransferPathPolicy {
    fun validate(
        sourceAccount: String,
        sourcePath: String,
        items: List<RemoteEntry>,
        targetAccount: String,
        targetPath: String,
    ): String? {
        if (!isSafeAbsolutePath(sourcePath) || !isSafeAbsolutePath(targetPath)) {
            return "Source or destination path contains an invalid path segment"
        }
        val unsafeItem = items.firstOrNull { item ->
            !isSafeSegment(item.name) ||
                !isSafeAbsolutePath(item.path) ||
                item.path.substringAfterLast('/') != item.name
        }
        if (unsafeItem != null) return "A selected item has an invalid source path: ${unsafeItem.path}"
        if (sourceAccount != targetAccount) return null
        val target = normalize(targetPath)
        val invalidFolder = items.firstOrNull { item ->
            if (!item.isDir) false else {
                val folder = normalize(item.path)
                target == folder || target.startsWith("$folder/")
            }
        }
        if (invalidFolder != null) return "A folder cannot be copied or moved inside itself"
        val sameParentItem = items.firstOrNull { item ->
            normalize(item.path.substringBeforeLast('/').ifBlank { "/" }) == target
        }
        return if (sameParentItem != null) "Source and destination are the same folder" else null
    }

    private fun isSafeSegment(value: String): Boolean =
        value.isNotBlank() &&
            value != "." &&
            value != ".." &&
            value.none { it == '/' || it == '\\\\' || it.code < 32 || it.code == 127 }

    private fun isSafeAbsolutePath(value: String): Boolean {
        val path = value.trim()
        if (!path.startsWith('/') || path.contains('\\\\') || path.any { it.code < 32 || it.code == 127 }) return false
        val segments = path.split('/').drop(1)
        return segments.all { it.isEmpty() || isSafeSegment(it) }
    }

    private fun normalize(path: String): String = path.trim().trimEnd('/').ifBlank { "/" }
}
