package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class VodLibraryPresentationSinglePassTest {
    private fun file(name: String, path: String, size: Long, modified: String = "2026-12-01T00:00:00Z") =
        FileItem(name, path, false, size, modified)

    @Test
    fun movieSortTiesKeepPreviousTieBreakersAndStableOrder() {
        val movies = listOf(
            file("Same.2024.1080p.mkv", "/b/Same.mkv", 100),
            file("Same.2023.720p.mkv", "/a/Same.mkv", 100),
            file("Alpha.mkv", "/z/Alpha.mkv", 100),
        )
        // NAME: equal titles fall back to path.
        assertEquals(
            listOf("/z/Alpha.mkv", "/a/Same.mkv", "/b/Same.mkv"),
            VodLibraryPresentation.movies(movies, "", VodLibrarySort.NAME).map { it.path }
        )
        // SIZE: equal size and equal title keep the original order (stable sort).
        assertEquals(
            listOf("/z/Alpha.mkv", "/b/Same.mkv", "/a/Same.mkv"),
            VodLibraryPresentation.movies(movies, "", VodLibrarySort.SIZE).map { it.path }
        )
    }

    @Test
    fun seriesDuplicatePathKeepsLastRecordAndCountsDistinctRefs() {
        val videos = listOf(
            file("Show S01E01.mkv", "/Show/S01E01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("Show S01E01.mkv", "/Show/S01E01.mkv", 300, "2026-12-03T00:00:00Z"),
            file("Show S01E02.mkv", "/Show/S01E02.mkv", -50, "2026-12-02T00:00:00Z"),
        )
        val report = SeriesReport(
            title = "Show",
            seasons = mapOf(
                1 to listOf(
                    EpisodeRef(1, 1, "S01E01", "/Show/S01E01.mkv"),
                    EpisodeRef(1, 2, "S01E02", "/Show/S01E02.mkv"),
                    EpisodeRef(1, 3, "S01E03", "/Show/S01E03.mkv"),
                )
            ),
            unseasoned = listOf(EpisodeRef(null, 1, "S01E01 again", "/Show/S01E01.mkv")),
            expectedBySeason = emptyMap(),
            missingBySeason = emptyMap(),
            duplicates = emptyMap(),
        )
        val card = VodLibraryPresentation.series(listOf(report), videos, "", VodLibrarySort.NAME).single()
        // Three distinct referenced paths, two found; last /Show/S01E01.mkv record
        // wins (300 bytes) and the negative size is clamped to zero as before.
        assertEquals(3, card.episodeCount)
        assertEquals(2, card.episodes.size)
        assertEquals(300L, card.totalBytes)
        assertEquals(1_796_256_000_000L, card.latestModifiedMillis)
    }

    @Test
    fun largeMovieLibrarySortsByPrecomputedTitle() {
        val movies = (1..1_000).map { file("Film %04d.2024.1080p.mkv".format(1_001 - it), "/m/$it.mkv", it.toLong()) }
        val sorted = VodLibraryPresentation.movies(movies, "", VodLibrarySort.NAME)
        assertEquals(1_000, sorted.size)
        assertEquals("Film 0001.2024.1080p.mkv", sorted.first().name)
        assertEquals("Film 1000.2024.1080p.mkv", sorted.last().name)
    }
}
