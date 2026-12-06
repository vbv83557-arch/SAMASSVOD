package com.samavod.vod

/**
 * Immutable projection of one indexed OpenList entry needed by Analytics.
 * It deliberately contains no Activity, database, or network dependencies.
 */
data class AnalyticsCloudFile(
    val accountUrl: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val path: String = name
)

data class AnalyticsLargestFile(
    val accountLabel: String,
    val name: String,
    val path: String,
    val size: Long
)

/** Returns real indexed files only; folders never contribute to the largest-file ranking. */
object AnalyticsLargestFiles {
    fun top(
        localItems: List<MediaItem>,
        cloudItems: List<Pair<String, AnalyticsCloudFile>>,
        limit: Int = 10
    ): List<AnalyticsLargestFile> {
        if (limit <= 0) return emptyList()
        val local = localItems.map { AnalyticsLargestFile("Device", it.name, it.uri, it.size) }
        val cloud = cloudItems.filterNot { it.second.isDirectory }.map { (account, item) ->
            AnalyticsLargestFile(account, item.name, item.path, item.size)
        }
        return (local + cloud)
            .sortedWith(compareByDescending<AnalyticsLargestFile> { it.size }
                .thenBy { it.accountLabel.lowercase() }
                .thenBy { it.path.lowercase() })
            .take(limit)
    }
}

data class AnalyticsCounts(
    val files: Int,
    val folders: Int,
    val localFileCount: Int,
    val cloudEntryCount: Int,
    val totalBytes: Long,
    val videoCount: Int,
    val audioCount: Int,
    val imageCount: Int,
    val documentCount: Int,
    val otherCount: Int
)

/**
 * Pure aggregation for the Analytics screen. Inputs are snapshots already read
 * by the caller; this object never accesses Android, SQLite, or OpenList.
 */
object AnalyticsSnapshotBuilder {
    fun build(
        localItems: List<MediaItem>,
        cloudItems: List<AnalyticsCloudFile>,
        mimeForName: (String) -> String
    ): AnalyticsCounts {
        val cloudFiles = cloudItems.filterNot { it.isDirectory }
        val videoCount = localItems.count { it.mime.startsWith("video/") } +
            cloudFiles.count { mimeForName(it.name).startsWith("video/") }
        val audioCount = localItems.count { it.mime.startsWith("audio/") } +
            cloudFiles.count { mimeForName(it.name).startsWith("audio/") }
        val imageCount = localItems.count { it.mime.startsWith("image/") } +
            cloudFiles.count { mimeForName(it.name).startsWith("image/") }
        val documentCount = localItems.count {
            it.mime.startsWith("text/") || it.mime == "application/pdf"
        } + cloudFiles.count {
            val mime = mimeForName(it.name)
            mime.startsWith("text/") || mime == "application/pdf"
        }
        val files = localItems.size + cloudFiles.size

        return AnalyticsCounts(
            files = files,
            folders = cloudItems.count { it.isDirectory },
            localFileCount = localItems.size,
            cloudEntryCount = cloudItems.size,
            totalBytes = localItems.sumOf { it.size } + cloudFiles.sumOf { it.size },
            videoCount = videoCount,
            audioCount = audioCount,
            imageCount = imageCount,
            documentCount = documentCount,
            otherCount = (files - videoCount - audioCount - imageCount - documentCount)
                .coerceAtLeast(0)
        )
    }
}
