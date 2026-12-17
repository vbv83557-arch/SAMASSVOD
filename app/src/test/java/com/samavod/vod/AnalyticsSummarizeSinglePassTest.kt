package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsSummarizeSinglePassTest {
    private fun record(
        account: String,
        name: String,
        path: String,
        size: Long,
        mime: String = "video/mp4",
        isDirectory: Boolean = false
    ) = AnalyticsFileRecord(account, name, path, size, mime, null, isDirectory)

    @Test
    fun largestKeepsOldTieOrderAndRawSizeRanking() {
        val records = listOf(
            record("B", "first", "/x", 10L),
            record("a", "second", "/X", 10L),
            record("A", "third", "/x", 10L),
            record("a", "fourth", "/a", 10L),
            record("z", "negative", "/n", -5L),
            record("z", "folder", "/f", 999L, isDirectory = true)
        )

        val summary = AnalyticsDashboardBuilder.summarize(records, largestLimit = 3)

        // size desc, account lowercase, path lowercase, then input order:
        // fourth(a,/a), second(a,/x idx1), third(A,/x idx2).
        assertEquals(listOf("fourth", "second", "third"), summary.largestFiles.map { it.name })
        assertEquals(5, summary.files)
        assertEquals(1, summary.folders)
        // Negative size contributes 0 to totals/buckets as before.
        assertEquals(40L, summary.totalBytes)
        assertEquals(5, summary.bySize.single { it.key == "under_10_mb" }.count)
    }

    @Test
    fun zeroAndNegativeLimitsReturnNoLargestFiles() {
        val records = listOf(record("A", "one", "/one", 1L))
        assertEquals(
            emptyList<AnalyticsFileRecord>(),
            AnalyticsDashboardBuilder.summarize(records, largestLimit = 0).largestFiles
        )
        assertEquals(
            emptyList<AnalyticsFileRecord>(),
            AnalyticsDashboardBuilder.summarize(records, largestLimit = -3).largestFiles
        )
    }

    @Test
    fun largeInputMatchesNaiveReference() {
        val records = (0 until 5000).map { i ->
            record(
                account = "acct${i % 7}",
                name = "f$i",
                path = "/dir${i % 13}/f$i",
                size = ((i * 2654435761L) % 2000L) - 100L,
                mime = if (i % 3 == 0) "audio/mpeg" else "video/mp4",
                isDirectory = i % 101 == 0
            )
        }
        val summary = AnalyticsDashboardBuilder.summarize(records, largestLimit = 10)
        val files = records.filterNot { it.isDirectory }
        val expectedLargest = files.sortedWith(
            compareByDescending<AnalyticsFileRecord> { it.size }
                .thenBy { it.account.lowercase() }
                .thenBy { it.path.lowercase() }
        ).take(10)

        assertEquals(expectedLargest, summary.largestFiles)
        assertEquals(files.size, summary.files)
        assertEquals(files.sumOf { it.size.coerceAtLeast(0) }, summary.totalBytes)
        assertEquals(
            files.count { AnalyticsDashboardBuilder.fileType(it.mime, it.name) == "audio" },
            summary.byType.single { it.key == "audio" }.count
        )
        assertEquals(
            files.groupBy { it.account }.map { it.key to it.value.size }
                .sortedBy { it.first.lowercase() },
            summary.accountCounts
        )
    }

    @Test
    fun sizeBucketBoundariesUnchanged() {
        val mb = 1024L * 1024
        val records = listOf(
            record("A", "a", "/a", 10 * mb - 1),
            record("A", "b", "/b", 10 * mb),
            record("A", "c", "/c", 100 * mb),
            record("A", "d", "/d", 1024 * mb)
        )
        val bySize = AnalyticsDashboardBuilder.summarize(records).bySize
        assertEquals(listOf(1, 1, 1, 1), bySize.map { it.count })
    }
}
