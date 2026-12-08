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
        localItems.firstOrNull { it.uri == item.path }?.let {
            return VodPlaybackTarget.Local(it)
        }
        if (activeAccount.isBlank() || !isConnected) {
            return VodPlaybackTarget.RequiresConnection(item.path)
        }
        return VodPlaybackTarget.Remote(
            RemoteEntry(item.name, item.path, false, item.size, item.modified)
        )
    }
}
