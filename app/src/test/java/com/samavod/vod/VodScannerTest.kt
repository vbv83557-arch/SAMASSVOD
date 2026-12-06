package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VodScannerTest {
    private fun item(name: String, path: String, directory: Boolean = false) =
        FileItem(name, path, directory, 100L, "2026-12-05T10:00:00Z")

    @Test fun groupsSeasonsAndReportsMissingEpisodeNumbers() {
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv"),
            item("Show S01E03.mkv", "/Show/Season 1/Show S01E03.mkv"),
            item("Show S02E01.mkv", "/Show/Season 2/Show S02E01.mkv")
        ))

        val series = report.series.single()
        assertEquals("Show", series.title)
        assertEquals(listOf(1, 2), series.seasons.keys.sorted())
        assertEquals(listOf(2), series.missingBySeason[1])
        assertEquals(emptyList<Int>(), series.missingBySeason[2])
    }

    @Test fun reportsDuplicateEpisodesWithoutInventingMissingOnes() {
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv"),
            item("Show S01E01 copy.mkv", "/Show/Season 1/Show S01E01 copy.mkv"),
            item("Show S01E02.mkv", "/Show/Season 1/Show S01E02.mkv")
        ))

        val season = report.series.single().seasons.getValue(1)
        assertEquals(3, season.size)
        assertEquals(2, report.series.single().duplicates.getValue(1).size)
        assertEquals(emptyList<Int>(), report.series.single().missingBySeason[1])
    }

    @Test fun separatesMoviesAndSubtitlesFromEpisodicVideos() {
        val report = VodScanner.analyze(listOf(
            item("Standalone Film.mkv", "/Movies/Standalone Film.mkv"),
            item("Episode S01E01.mp4", "/Series/Season 1/Episode S01E01.mp4"),
            item("Episode S01E01.srt", "/Series/Season 1/Episode S01E01.srt"),
            item("Season 1", "/Series/Season 1", directory = true)
        ))

        assertEquals(2, report.videos.size)
        assertEquals(1, report.movies.size)
        assertEquals("Standalone Film.mkv", report.movies.single().name)
        assertEquals(1, report.subtitles.size)
        assertEquals(1, report.series.size)
    }
}
