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
        if (sourceAccount != targetAccount) return null
        val source = normalize(sourcePath)
        val target = normalize(targetPath)
        if (source == target) return "Source and destination are the same folder"
        val invalidFolder = items.firstOrNull { item ->
            if (!item.isDir) false else {
                val folder = normalize(item.path)
                target == folder || target.startsWith("$folder/")
            }
        }
        if (invalidFolder != null) return "A folder cannot be copied or moved inside itself"
        val sameParentFile = items.firstOrNull { item ->
            if (item.isDir) false else normalize(item.path.substringBeforeLast('/').ifBlank { "/" }) == target
        }
        return if (sameParentFile != null) "Source and destination are the same folder" else null
    }

    private fun normalize(path: String): String = path.trim().trimEnd('/').ifBlank { "/" }
}
