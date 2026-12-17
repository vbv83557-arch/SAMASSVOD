package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnalyticsDashboardBuilderTest {
    private val records = listOf(
        AnalyticsFileRecord("Cloud A", "movie.mp4", "/Movies/movie.mp4", 20L * 1024 * 1024, "video/mp4", 1_700_000_000_000L),
        AnalyticsFileRecord("Cloud A", "archive.zip", "/Backups/archive.zip", 5L * 1024 * 1024, "application/octet-stream", 1_700_000_000_000L),
        AnalyticsFileRecord("Cloud B", "cover.jpg", "/Series/cover.jpg", 2L * 1024 * 1024, "image/jpeg", null),
        AnalyticsFileRecord("Cloud B", "Season 1", "/Series/Season 1", 0L, "", null, isDirectory = true)
    )

    @Test
    fun filtersByAccountTypePathAndModificationPeriodTogether() {
        val result = AnalyticsDashboardBuilder.filter(
            records,
            AnalyticsFilter(
                account = "Cloud A",
                type = "video",
                pathQuery = "movies",
                modifiedAfterMillis = 1_699_000_000_000L
            )
        )

        assertEquals(listOf("movie.mp4"), result.map { it.name })
    }

    @Test
    fun dateFilterExcludesRecordsWithoutModificationTime() {
        val result = AnalyticsDashboardBuilder.filter(
            records,
            AnalyticsFilter(modifiedAfterMillis = 1_699_000_000_000L)
        )

        assertEquals(listOf("movie.mp4", "archive.zip"), result.map { it.name })
    }

    @Test
    fun summaryBuildsTypeAndSizeBreakdownsAndExcludesFoldersFromFileTotals() {
        val summary = AnalyticsDashboardBuilder.summarize(records, largestLimit = 2)

        assertEquals(3, summary.files)
        assertEquals(1, summary.folders)
        assertEquals(27L * 1024 * 1024, summary.totalBytes)
        assertEquals(1, summary.byType.single { it.key == "video" }.count)
        assertEquals(1, summary.byType.single { it.key == "image" }.count)
        assertEquals(1, summary.byType.single { it.key == "archive" }.count)
        assertEquals(1, summary.bySize.single { it.key == "10_to_100_mb" }.count)
        assertEquals(2, summary.bySize.single { it.key == "under_10_mb" }.count)
        assertEquals(listOf("movie.mp4", "archive.zip"), summary.largestFiles.map { it.name })
        assertEquals(listOf("Cloud A" to 2, "Cloud B" to 1), summary.accountCounts)
    }

    @Test
    fun accountSpellingsShareOneFilterAndOneSummaryRow() {
        val rows = listOf(
            AnalyticsFileRecord(" Main ", "a.mp4", "/a.mp4", 10L, "video/mp4", null),
            AnalyticsFileRecord("main", "b.mp4", "/b.mp4", 10L, "video/mp4", null),
            AnalyticsFileRecord("Other", "c.mp4", "/c.mp4", 10L, "video/mp4", null)
        )
        assertEquals(
            listOf("a.mp4", "b.mp4"),
            AnalyticsDashboardBuilder.filter(rows, AnalyticsFilter(account = " MAIN ")).map { it.name }
        )
        assertEquals(
            listOf("Main" to 2, "Other" to 1),
            AnalyticsDashboardBuilder.summarize(rows).accountCounts
        )
    }

    @Test
    fun parsesIsoDatesAndRejectsUnknownDates() {
        assertEquals(1_700_000_000_000L, AnalyticsDashboardBuilder.parseModified("2023-11-14T22:13:20Z"))
        assertNull(AnalyticsDashboardBuilder.parseModified("not-a-date"))
    }
}
