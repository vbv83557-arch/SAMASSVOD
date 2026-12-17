package com.samavod.vod

sealed interface VodPlaybackTarget {
    data class Local(val item: MediaItem) : VodPlaybackTarget
    data class Remote(val entry: RemoteEntry) : VodPlaybackTarget
    data class RequiresConnection(val path: String) : VodPlaybackTarget
}

/** Resolves a library row to the exact existing local or OpenList playback path. */
object VodPlaybackTargetResolver {
    fun resolve(
        item: FileItem,
        localItems: List<MediaItem>,
        activeAccount: String,
        isConnected: Boolean
    ): VodPlaybackTarget {
        localItems.firstOrNull { sameLocalTarget(it.uri, item.path) }?.let {
            return VodPlaybackTarget.Local(it)
        }
        if (activeAccount.isBlank() || !isConnected) {
            return VodPlaybackTarget.RequiresConnection(item.path)
        }
        return VodPlaybackTarget.Remote(
            RemoteEntry(item.name, item.path, false, item.size, item.modified)
        )
    }

    // A library row and its local copy can spell one target two ways:
    // padded, or a plain path with repeated/trailing slashes. Scheme
    // URIs (content://...) keep exact identity after trimming, since
    // path canonicalisation would mangle their authority; plain paths
    // share RemoteInventoryPolicy.canonicalPath, and blank never matches.
    private fun sameLocalTarget(uri: String, path: String): Boolean {
        val left = uri.trim()
        val right = path.trim()
        if (left.isBlank() || right.isBlank()) return false
        if (left == right) return true
        if ("://" in left || "://" in right) return false
        return RemoteInventoryPolicy.canonicalPath(left) ==
            RemoteInventoryPolicy.canonicalPath(right)
    }
}
