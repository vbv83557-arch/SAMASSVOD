package com.samavod.vod

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 32 (extension beyond the six gaps named in map 262):
 * deep edges of AnalyticsDashboardBuilder. The base test covers one
 * combined filter, the folder exclusion, one summary and account
 * spelling sharing; this pins the numeric parseModified boundaries,
 * fileType mime/extension edges, filter type spelling
 * normalisation, size-bucket boundaries with negative sizes,
 * largest-file tie-breaking and limit edges, and
 * recentOperationActivity window boundaries.
 *
 * summarize() byte totals saturate at Long.MAX_VALUE instead of
 * wrapping on overflow, and a filter type spelled "VIDEO" or
 * " video " matches what "video" matches. Live analytics on a
 * device stays NOT_RUN.
 */
class AnalyticsDashboardBuilderDeepTest {

    private fun record(
        account: String = "Cloud A",
        name: String,
        path: String = "/$name",
        size: Long = 0L,
        mime: String = "",
        modified: Long? = null,
        directory: Boolean = false
    ) = AnalyticsFileRecord(account, name, path, size, mime, modified, directory)

    @Test
    fun parseModifiedNumericBoundaries() {
        // Seconds range is 1..99_999_999_999; outside it the value is
        // taken as millis as-is, including 0 and negatives.
        assertEquals(0L, AnalyticsDashboardBuilder.parseModified("0"))
        assertEquals(-5L, AnalyticsDashboardBuilder.parseModified("-5"))
        assertEquals(1_000L, AnalyticsDashboardBuilder.parseModified("1"))
        assertEquals(
            99_999_999_999_000L,
            AnalyticsDashboardBuilder.parseModified("99999999999")
        )
        assertEquals(
            100_000_000_000L,
            AnalyticsDashboardBuilder.parseModified("100000000000")
        )
        // A leading plus is accepted by the numeric parse.
        assertEquals(
            1_700_000_000_000L,
            AnalyticsDashboardBuilder.parseModified("+1700000000")
        )
        // Surrounding space or a decimal point is not numeric and
        // matches no date shape either.
        assertNull(AnalyticsDashboardBuilder.parseModified(" 1700000000"))
        assertNull(AnalyticsDashboardBuilder.parseModified("1700000000.5"))
        assertNull(AnalyticsDashboardBuilder.parseModified(""))
        assertNull(AnalyticsDashboardBuilder.parseModified(null))
    }

    @Test
    fun fileTypeMimeAndExtensionEdges() {
        val builder = AnalyticsDashboardBuilder
        assertEquals("video", builder.fileType("VIDEO/MP4; codecs=\"avc1\"", "x.bin"))
        assertEquals("document", builder.fileType(" text/plain; charset=utf-8", "x.bin"))
        assertEquals("document", builder.fileType("application/pdf;version=1", "x.bin"))
        assertEquals("audio", builder.fileType("audio/", "x.bin"))
        // Archive is decided by extension only: an archive mime with a
        // non-archive name is "other", and the last extension wins.
        assertEquals("other", builder.fileType("application/zip", "a.bin"))
        assertEquals("archive", builder.fileType("", "a.TAR.GZ"))
        assertEquals("archive", builder.fileType("", ".zip"))
        assertEquals("other", builder.fileType("", "archive."))
        assertEquals("other", builder.fileType("", "noext"))
        // A bare "video" without the slash is not a video mime, and
        // the mp4 extension alone does not classify either.
        assertEquals("other", builder.fileType("video", "x.mp4"))
    }

    @Test
    fun filterTypeSpellingsAndBlankFields() {
        val rows = listOf(
            record(name = "movie.mp4", mime = "video/mp4", modified = 1_000L),
            record(name = "Season 1", directory = true)
        )
        fun names(filter: AnalyticsFilter) =
            AnalyticsDashboardBuilder.filter(rows, filter).map { it.name }

        assertEquals(listOf("Season 1"), names(AnalyticsFilter(type = "folder")))
        assertEquals(listOf("movie.mp4"), names(AnalyticsFilter(type = "video")))
        // Type spellings are normalised before matching: case and
        // surrounding whitespace do not change what matches.
        assertEquals(listOf("movie.mp4"), names(AnalyticsFilter(type = "VIDEO")))
        assertEquals(listOf("movie.mp4"), names(AnalyticsFilter(type = " video ")))
        assertEquals(listOf("Season 1"), names(AnalyticsFilter(type = " FOLDER ")))
        // Blank account/type are ignored, not matched literally,
        // including a type blank only after trimming.
        assertEquals(2, names(AnalyticsFilter(account = " ", type = "")).size)
        assertEquals(2, names(AnalyticsFilter(type = " ")).size)
        // The modification boundary itself is included.
        assertEquals(
            listOf("movie.mp4"),
            names(AnalyticsFilter(modifiedAfterMillis = 1_000L))
        )
        assertTrue(names(AnalyticsFilter(modifiedAfterMillis = 1_001L)).isEmpty())
        // The query also matches the name when the path does not.
        assertEquals(
            listOf("movie.mp4"),
            AnalyticsDashboardBuilder.filter(
                listOf(record(name = "movie.mp4", path = "/x/y")),
                AnalyticsFilter(pathQuery = " MOVIE ")
            ).map { it.name }
        )
    }

    @Test
    fun summarizeBucketBoundariesAndNegativeSizes() {
        val mib = 1024L * 1024
        val sizes = listOf(
            10 * mib - 1, 10 * mib, 100 * mib - 1, 100 * mib,
            1024 * mib - 1, 1024 * mib, -5L
        )
        val summary = AnalyticsDashboardBuilder.summarize(
            sizes.mapIndexed { i, size -> record(name = "f$i", size = size) }
        )
        assertEquals(7, summary.files)
        // A negative size is floored to 0 bytes and lands in the
        // smallest bucket; each boundary size opens its bucket.
        assertEquals(
            listOf(2, 2, 2, 1),
            summary.bySize.map { it.count }
        )
        assertEquals(
            listOf("under_10_mb", "10_to_100_mb", "100_mb_to_1_gb", "1_gb_plus"),
            summary.bySize.map { it.key }
        )
        assertEquals(sizes.filter { it > 0 }.sum(), summary.totalBytes)
    }

    @Test
    fun largestTieBreakingAndLimitEdges() {
        val rows = listOf(
            record(account = "B", name = "x", path = "/x", size = 100L),
            record(account = "a", name = "y", path = "/y", size = 100L),
            record(account = "a", name = "z", path = "/a", size = 100L),
            record(account = "a", name = "first", path = "/same", size = 100L),
            record(account = "a", name = "second", path = "/same", size = 100L),
            record(account = "a", name = "big", path = "/big", size = 200L)
        )
        // Size descending, then account/path lowercase, then input order.
        assertEquals(
            listOf("big", "z", "first", "second", "y", "x"),
            AnalyticsDashboardBuilder.summarize(rows).largestFiles.map { it.name }
        )
        assertEquals(
            listOf("big", "z"),
            AnalyticsDashboardBuilder.summarize(rows, largestLimit = 2)
                .largestFiles.map { it.name }
        )
        // A zero or negative limit keeps no largest files but still counts.
        for (limit in listOf(0, -3)) {
            val summary = AnalyticsDashboardBuilder.summarize(rows, largestLimit = limit)
            assertTrue(summary.largestFiles.isEmpty())
            assertEquals(6, summary.files)
        }
        // A limit above the file count keeps everything.
        assertEquals(
            6,
            AnalyticsDashboardBuilder.summarize(rows, largestLimit = 100)
                .largestFiles.size
        )
    }

    @Test
    fun summarizeByteTotalsSaturateOnOverflow() {
        // Byte sums saturate at Long.MAX_VALUE instead of wrapping
        // negative: two maximal files do not total -2, in the grand
        // total, the per-type bytes, or the per-bucket bytes.
        val summary = AnalyticsDashboardBuilder.summarize(
            listOf(
                record(name = "a.mp4", size = Long.MAX_VALUE, mime = "video/mp4"),
                record(name = "b.mp4", size = Long.MAX_VALUE, mime = "video/mp4"),
                record(name = "c.mp3", size = 1L, mime = "audio/mpeg")
            )
        )
        assertEquals(3, summary.files)
        assertEquals(Long.MAX_VALUE, summary.totalBytes)
        assertEquals(Long.MAX_VALUE, summary.byType.single { it.key == "video" }.bytes)
        // A type total that does not overflow stays exact.
        assertEquals(1L, summary.byType.single { it.key == "audio" }.bytes)
        assertEquals(2, summary.bySize.single { it.key == "1_gb_plus" }.count)
        assertEquals(Long.MAX_VALUE, summary.bySize.single { it.key == "1_gb_plus" }.bytes)
    }

    @Test
    fun recentOperationActivityWindowBoundaries() {
        val zone = ZoneId.systemDefault()
        val today = Instant.now().atZone(zone).toLocalDate()
        val firstDay = today.minusDays(6)
        fun startOf(offset: Long) =
            firstDay.plusDays(offset).atStartOfDay(zone).toInstant().toEpochMilli()
        val now = startOf(6) + 12 * 3_600_000L
        fun task(created: Long) = FileOperation(
            id = created, type = "copy", source = "/a", target = "/b",
            total = 1, completed = 1, status = "Completed", error = "",
            created = created, updated = created
        )
        val activity = AnalyticsDashboardBuilder.recentOperationActivity(
            listOf(
                task(startOf(0)),          // first day, boundary included
                task(startOf(6)),          // today
                task(startOf(7) - 1),      // last millisecond of today
                task(startOf(7)),          // tomorrow, excluded
                task(startOf(0) - 1),      // before the window, excluded
                task(0L),                  // unknown time, excluded
                task(-5L)                  // negative time, excluded
            ),
            nowMillis = now, days = 7
        )
        assertEquals(7, activity.size)
        assertEquals(firstDay, activity.first().date)
        assertEquals(today, activity.last().date)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 2), activity.map { it.count })

        // No tasks, a non-positive window, or nothing counted: no chart.
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(emptyList(), now, 7).isEmpty()
        )
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(
                listOf(task(startOf(6))), now, days = 0
            ).isEmpty()
        )
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(
                listOf(task(startOf(6))), now, days = -1
            ).isEmpty()
        )
        assertTrue(
            AnalyticsDashboardBuilder.recentOperationActivity(
                listOf(task(startOf(0) - 1)), now, days = 7
            ).isEmpty()
        )
    }
}
