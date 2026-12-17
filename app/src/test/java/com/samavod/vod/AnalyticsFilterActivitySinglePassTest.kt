package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AnalyticsFilterActivitySinglePassTest {
    private fun record(
        account: String,
        name: String,
        path: String,
        mime: String = "video/mp4",
        modified: Long? = 1_700_000_000_000L,
        isDirectory: Boolean = false
    ) = AnalyticsFileRecord(account, name, path, 10L, mime, modified, isDirectory)

    private val records = listOf(
        record("Cloud A", "Movie.MP4", "/Movies/Movie.MP4"),
        record("cloud a", "song.mp3", "/Music/song.mp3", mime = "audio/mpeg"),
        record("Cloud B", "cover.jpg", "/Series/cover.jpg", mime = "image/jpeg", modified = null),
        record("Cloud B", "Season 1", "/Series/Season 1", mime = "", isDirectory = true),
        record("Cloud C", "backup.zip", "/Backups/backup.zip", mime = "application/octet-stream", modified = 5L),
        record("Cloud C", "notes.txt", "/Docs/notes.txt", mime = "text/plain")
    )

    /** The pre-optimization predicates, evaluated for every record. */
    private fun oldFilter(filter: AnalyticsFilter): List<AnalyticsFileRecord> {
        val query = filter.pathQuery.trim().lowercase()
        return records.filter { record ->
            val accountMatches = filter.account.isNullOrBlank() ||
                record.account.trim().equals(filter.account!!.trim(), ignoreCase = true)
            val pathMatches = query.isBlank() || record.path.lowercase().contains(query) ||
                record.name.lowercase().contains(query)
            val dateMatches = filter.modifiedAfterMillis == null ||
                (record.modifiedAtMillis != null && record.modifiedAtMillis >= filter.modifiedAfterMillis)
            val typeMatches = filter.type.isNullOrBlank() ||
                if (filter.type == "folder") record.isDirectory
                else !record.isDirectory &&
                    AnalyticsDashboardBuilder.fileType(record.mime, record.name) == filter.type
            accountMatches && pathMatches && dateMatches && typeMatches
        }
    }

    @Test
    fun filterMatchesOldPredicatesForEveryFilterShape() {
        val filters = listOf(
            AnalyticsFilter(),
            AnalyticsFilter(account = "CLOUD A"),
            AnalyticsFilter(account = "  "),
            AnalyticsFilter(account = " Cloud A "),
            AnalyticsFilter(type = "folder"),
            AnalyticsFilter(type = "video"),
            AnalyticsFilter(type = "archive"),
            AnalyticsFilter(type = ""),
            AnalyticsFilter(pathQuery = "  MOVIE "),
            AnalyticsFilter(pathQuery = "series"),
            AnalyticsFilter(modifiedAfterMillis = 1_700_000_000_000L),
            AnalyticsFilter(
                account = "cloud b", type = "image", pathQuery = "cover",
                modifiedAfterMillis = 1L
            ),
            AnalyticsFilter(account = "nobody", type = "video", pathQuery = "movie")
        )
        for (filter in filters) {
            assertEquals(oldFilter(filter), AnalyticsDashboardBuilder.filter(records, filter))
        }
    }

    private fun task(created: Long) =
        FileOperation(1L, "copy", "src", "dst", 1, 0, "Completed", "", created, created)

    @Test
    fun activityBucketsByLocalDayBoundaries() {
        val zone = ZoneId.systemDefault()
        val now = 1_700_000_000_000L
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val firstDay = today.minusDays(6)
        fun startOf(offset: Long): Long =
            firstDay.plusDays(offset).atStartOfDay(zone).toInstant().toEpochMilli()

        val tasks = listOf(
            task(startOf(0)),            // first instant of the window
            task(startOf(0) - 1),        // just before the window
            task(startOf(3)),
            task(startOf(3) + 1),
            task(startOf(7) - 1),        // last instant of today
            task(startOf(7)),            // tomorrow: excluded
            task(0L),
            task(-5L)
        )

        val activity = AnalyticsDashboardBuilder.recentOperationActivity(tasks, nowMillis = now)

        assertEquals(7, activity.size)
        assertEquals((0L..6L).map { firstDay.plusDays(it) }, activity.map { it.date })
        assertEquals(listOf(1, 0, 0, 2, 0, 0, 1), activity.map { it.count })
    }

    @Test
    fun activityIsEmptyWithoutInWindowHistory() {
        val now = 1_700_000_000_000L
        assertTrue(AnalyticsDashboardBuilder.recentOperationActivity(emptyList(), now).isEmpty())
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(
                listOf(task(1L), task(0L)), now
            ).isEmpty()
        )
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(
                listOf(task(now)), now, days = 0
            ).isEmpty()
        )
    }

    @Test
    fun activitySingleDayWindowCountsOnlyToday() {
        val now = 1_700_000_000_000L
        val activity = AnalyticsDashboardBuilder.recentOperationActivity(
            listOf(task(now), task(now - 3L * 24 * 60 * 60 * 1000)), now, days = 1
        )
        assertEquals(1, activity.size)
        assertEquals(1, activity.single().count)
    }
}
