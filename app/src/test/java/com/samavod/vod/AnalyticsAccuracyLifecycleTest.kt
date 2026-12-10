package com.samavod.vod

import java.time.LocalDate
import java.time.ZoneId
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Focused regression coverage for Analytics accuracy, stale-result lifecycle,
 * and the worker-thread contract used by MainActivity.
 */
class AnalyticsAccuracyLifecycleTest {
    private val zone = ZoneId.systemDefault()

    private fun at(day: LocalDate, hour: Int = 12): Long =
        day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun record(
        account: String,
        name: String,
        path: String,
        size: Long,
        mime: String,
        modified: Long?,
        folder: Boolean = false
    ) = AnalyticsFileRecord(account, name, path, size, mime, modified, folder)

    @Test
    fun periodFilterUsesInclusiveCutoffAndExcludesUnknownModificationDates() {
        val cutoff = 1_700_000_000_000L
        val rows = listOf(
            record("Cloud A", "at-cutoff.mp4", "/Movies/at-cutoff.mp4", 100, "video/mp4", cutoff),
            record("Cloud A", "before-cutoff.mp4", "/Movies/before-cutoff.mp4", 200, "video/mp4", cutoff - 1),
            record("Cloud A", "unknown-date.mp4", "/Movies/unknown-date.mp4", 300, "video/mp4", null),
            record("Cloud B", "other-account.mp4", "/Movies/other-account.mp4", 400, "video/mp4", cutoff + 1)
        )

        val result = AnalyticsDashboardBuilder.filter(
            rows,
            AnalyticsFilter(
                account = "cloud a",
                type = "video",
                pathQuery = "MOVIES",
                modifiedAfterMillis = cutoff
            )
        )

        assertEquals(listOf("at-cutoff.mp4"), result.map { it.name })
    }

    @Test
    fun folderFilterIsSeparateAndFolderBytesDoNotInflateFileTotals() {
        val rows = listOf(
            record("Cloud A", "Season 1", "/Series/Season 1", 9_999, "", null, folder = true),
            record("Cloud A", "episode.mp4", "/Series/Season 1/episode.mp4", 125, "video/mp4", 1_700_000_000_000L)
        )

        val folders = AnalyticsDashboardBuilder.filter(rows, AnalyticsFilter(type = "folder"))
        val summary = AnalyticsDashboardBuilder.summarize(rows)

        assertEquals(listOf("Season 1"), folders.map { it.name })
        assertEquals(1, summary.files)
        assertEquals(1, summary.folders)
        assertEquals(125L, summary.totalBytes)
        assertEquals(1, summary.byType.single { it.key == "video" }.count)
        assertEquals(1, summary.accountCounts.single().second)
    }

    @Test
    fun emptyAndPartialSnapshotsDoNotInventCountsOrHistoricalActivity() {
        val empty = AnalyticsDashboardBuilder.summarize(emptyList())
        assertEquals(0, empty.files)
        assertEquals(0, empty.folders)
        assertEquals(0L, empty.totalBytes)
        assertTrue(empty.largestFiles.isEmpty())
        assertTrue(empty.accountCounts.isEmpty())
        assertTrue(AnalyticsDashboardBuilder.recentOperationActivity(emptyList(), nowMillis = 1_700_000_000_000L).isEmpty())

        val partial = listOf(
            record("Cloud A", "known.mp4", "/known.mp4", 500, "video/mp4", 1_700_000_000_000L),
            record("Cloud B", "unknown.bin", "/unknown.bin", 75, "application/octet-stream", null)
        )
        val filtered = AnalyticsDashboardBuilder.filter(
            partial,
            AnalyticsFilter(modifiedAfterMillis = 1_699_000_000_000L)
        )
        val summary = AnalyticsDashboardBuilder.summarize(filtered)

        assertEquals(listOf("known.mp4"), filtered.map { it.name })
        assertEquals(1, summary.files)
        assertEquals(500L, summary.totalBytes)
        assertEquals(listOf("Cloud A" to 1), summary.accountCounts)
    }

    @Test
    fun summaryBreakdownsReconcileToTheSameFilteredFileSnapshot() {
        val rows = listOf(
            record("Cloud B", "movie.mp4", "/movie.mp4", 20L * 1024 * 1024, "video/mp4", 1_700_000_000_000L),
            record("Cloud A", "notes.txt", "/notes.txt", 10, "text/plain", 1_700_000_000_000L),
            record("Cloud A", "archive.zip", "/archive.zip", 5L * 1024 * 1024, "application/octet-stream", 1_700_000_000_000L),
            record("Cloud A", "Folder", "/Folder", 999_999, "", null, folder = true)
        )

        val summary = AnalyticsDashboardBuilder.summarize(rows)

        assertEquals(summary.files, summary.byType.sumOf { it.count })
        assertEquals(summary.files, summary.bySize.sumOf { it.count })
        assertEquals(summary.totalBytes, summary.bySize.sumOf { it.bytes })
        assertEquals(summary.files, summary.accountCounts.sumOf { it.second })
        assertEquals(3, summary.files)
        assertEquals(1, summary.folders)
        assertEquals(25L * 1024 * 1024 + 10, summary.totalBytes)
    }

    @Test
    fun recentActivityUsesOnlyPersistedEventsInsideTheRequestedWindow() {
        val today = LocalDate.of(2026, 12, 10)
        val firstDay = today.minusDays(6)
        val tasks = listOf(
            FileOperation(1, "upload", "/", "/a", 1, 1, "Completed", "", at(firstDay, 9), at(firstDay, 9)),
            FileOperation(2, "download", "/", "/b", 1, 1, "Completed", "", at(today, 16), at(today, 16)),
            FileOperation(3, "delete", "/", "/old", 1, 1, "Completed", "", at(today.minusDays(7), 10), at(today.minusDays(7), 10)),
            FileOperation(4, "move", "/", "/future", 1, 1, "Completed", "", at(today.plusDays(1), 10), at(today.plusDays(1), 10)),
            FileOperation(5, "copy", "/", "/unknown", 1, 1, "Completed", "", 0, 0)
        )

        val activity = AnalyticsDashboardBuilder.recentOperationActivity(
            tasks,
            nowMillis = at(today, 18),
            days = 7
        )

        assertEquals(7, activity.size)
        assertEquals(firstDay, activity.first().date)
        assertEquals(today, activity.last().date)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 1), activity.map { it.count })
    }

    @Test
    fun concurrentRequestsLeaveExactlyOneCurrentGeneration() {
        val gate = AnalyticsRequestGate()
        val count = 16
        val ready = CountDownLatch(count)
        val start = CountDownLatch(1)
        val generations = Collections.synchronizedList(mutableListOf<Long>())
        val workerFailures = Collections.synchronizedList(mutableListOf<Throwable>())
        val workers = (0 until count).map { index ->
            Thread({
                ready.countDown()
                try {
                    if (start.await(5, TimeUnit.SECONDS)) generations += gate.begin()
                } catch (error: Throwable) {
                    workerFailures += error
                }
            }, "analytics-request-$index")
        }

        workers.forEach(Thread::start)
        assertTrue(ready.await(5, TimeUnit.SECONDS))
        start.countDown()
        workers.forEach { it.join(5_000) }
        assertTrue(workers.none { it.isAlive })
        assertTrue(workerFailures.toString(), workerFailures.isEmpty())
        assertEquals(count, generations.size)

        val current = generations.maxOrNull()
        assertNotNull(current)
        assertEquals(1, generations.count { gate.isCurrent(it) })
        assertTrue(gate.isCurrent(current!!))
    }

    @Test
    fun lifecycleInvalidationRejectsPriorScreenAndInFlightAggregationResults() {
        val gate = AnalyticsRequestGate()
        val firstScreenRequest = gate.begin()
        val inFlightFilterRequest = gate.begin()

        assertFalse(gate.isCurrent(firstScreenRequest))
        gate.invalidate()

        assertFalse(gate.isCurrent(firstScreenRequest))
        assertFalse(gate.isCurrent(inFlightFilterRequest))
        val nextActivityRequest = gate.begin()
        assertTrue(gate.isCurrent(nextActivityRequest))
    }

    @Test
    fun analyticsBuildersCanExecuteOnDedicatedWorkerThread() {
        val observedThread = AtomicReference<String>()
        val snapshotFiles = AtomicReference<Int>()
        val summaryFiles = AtomicReference<Int>()
        val workerFailure = AtomicReference<Throwable?>()
        val worker = Thread({
            try {
                val snapshot = AnalyticsSnapshotBuilder.build(
                    localItems = emptyList(),
                    cloudItems = listOf(AnalyticsCloudFile("https://cloud.example", "movie.mp4", false, 10)),
                    mimeForName = {
                        observedThread.set(Thread.currentThread().name)
                        "video/mp4"
                    }
                )
                val filtered = AnalyticsDashboardBuilder.filter(
                    listOf(record("Cloud", "movie.mp4", "/movie.mp4", 10, "video/mp4", 1_700_000_000_000L)),
                    AnalyticsFilter(type = "video")
                )
                val summary = AnalyticsDashboardBuilder.summarize(filtered)
                snapshotFiles.set(snapshot.videoCount)
                summaryFiles.set(summary.files)
            } catch (error: Throwable) {
                workerFailure.set(error)
            }
        }, "analytics-accuracy-worker")

        worker.start()
        worker.join(5_000)

        assertFalse(worker.isAlive)
        assertEquals(null, workerFailure.get())
        assertEquals(1, snapshotFiles.get())
        assertEquals(1, summaryFiles.get())
        assertEquals("analytics-accuracy-worker", observedThread.get())
    }
}
