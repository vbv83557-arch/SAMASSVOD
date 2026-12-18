package com.samavod.vod

import java.util.PriorityQueue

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
    // Ranking is size descending, then account label and path ascending
    // (case-insensitive), then original input order for full ties. The heap
    // keeps only [limit] candidates with the worst of them at its head, so a
    // large library is neither copied into one list nor fully sorted.
    private class Candidate(
        val file: AnalyticsLargestFile,
        val accountKey: String,
        val pathKey: String,
        val sequence: Int
    )

    private fun compareRank(a: Candidate, b: Candidate): Int {
        if (a.file.size != b.file.size) return if (a.file.size > b.file.size) -1 else 1
        val byAccount = a.accountKey.compareTo(b.accountKey)
        if (byAccount != 0) return byAccount
        val byPath = a.pathKey.compareTo(b.pathKey)
        if (byPath != 0) return byPath
        return a.sequence.compareTo(b.sequence)
    }

    fun top(
        localItems: List<MediaItem>,
        cloudItems: List<Pair<String, AnalyticsCloudFile>>,
        limit: Int = 10
    ): List<AnalyticsLargestFile> {
        if (limit <= 0) return emptyList()
        // Worst candidate first, so it can be evicted in O(log limit).
        val heap = PriorityQueue<Candidate>(limit) { a, b -> compareRank(b, a) }
        var sequence = 0
        fun offer(file: AnalyticsLargestFile) {
            val candidate = Candidate(
                file,
                file.accountLabel.lowercase(),
                file.path.lowercase(),
                sequence++
            )
            if (heap.size < limit) {
                heap.add(candidate)
            } else if (compareRank(candidate, heap.peek()) < 0) {
                heap.poll()
                heap.add(candidate)
            }
        }
        for (item in localItems) {
            offer(AnalyticsLargestFile("Device", item.name, item.uri, item.size))
        }
        for ((account, item) in cloudItems) {
            if (!item.isDirectory) {
                offer(AnalyticsLargestFile(account, item.name, item.path, item.size))
            }
        }
        return heap.sortedWith { a, b -> compareRank(a, b) }.map { it.file }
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
    // Identity spelling only (P12): " Video/MP4; codecs=... " is the
    // same mime as "video/mp4". No name-based fallback here, so an
    // opaque/octet-stream row keeps its current classification.
    internal fun mimeSpelling(mime: String): String =
        mime.substringBefore(';').trim().lowercase()

    fun build(
        localItems: List<MediaItem>,
        cloudItems: List<AnalyticsCloudFile>,
        mimeForName: (String) -> String
    ): AnalyticsCounts {
        // One pass per input. Previously the cloud list was filtered into a
        // copy and then scanned once per category (calling mimeForName four
        // times per cloud file) plus again for folders and total bytes.
        var videoCount = 0
        var audioCount = 0
        var imageCount = 0
        var documentCount = 0
        var totalBytes = 0L

        fun classify(rawMime: String) {
            val mime = mimeSpelling(rawMime)
            when {
                mime.startsWith("video/") -> videoCount++
                mime.startsWith("audio/") -> audioCount++
                mime.startsWith("image/") -> imageCount++
                mime.startsWith("text/") || mime == "application/pdf" -> documentCount++
            }
        }

        for (item in localItems) {
            classify(item.mime)
            totalBytes = saturatingAdd(totalBytes, item.size)
        }
        var cloudFiles = 0
        var folders = 0
        for (item in cloudItems) {
            if (item.isDirectory) {
                folders++
            } else {
                cloudFiles++
                classify(mimeForName(item.name))
                totalBytes = saturatingAdd(totalBytes, item.size)
            }
        }
        val files = localItems.size + cloudFiles

        return AnalyticsCounts(
            files = files,
            folders = folders,
            localFileCount = localItems.size,
            cloudEntryCount = cloudItems.size,
            totalBytes = totalBytes,
            videoCount = videoCount,
            audioCount = audioCount,
            imageCount = imageCount,
            documentCount = documentCount,
            otherCount = (files - videoCount - audioCount - imageCount - documentCount)
                .coerceAtLeast(0)
        )
    }

    // Sizes are summed as-is (negatives subtract), so saturate at both
    // ends instead of wrapping: a corrupt near-max size must not flip
    // the total to a negative value, nor a near-min one to positive.
    private fun saturatingAdd(total: Long, bytes: Long): Long = when {
        bytes > 0L && total > Long.MAX_VALUE - bytes -> Long.MAX_VALUE
        bytes < 0L && total < Long.MIN_VALUE - bytes -> Long.MIN_VALUE
        else -> total + bytes
    }
}
