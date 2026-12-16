package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VodScannerSinglePassTest {
    private fun item(name: String, path: String, directory: Boolean = false) =
        FileItem(name, path, directory, 100L, "2026-12-05T10:00:00Z")

    @Test fun folderTitleFallbacksKeepTheirMeaning() {
        // A separator-only folder and a folder that only becomes generic after
        // separator replacement both fall back to the title inside the file name.
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/___/Show S01E01.mkv"),
            item("Other S01E01.mkv", "/tv.shows/Other S01E01.mkv"),
            item("Named S01E01.mkv", "/Named Show/Season 1/Named S01E01.mkv")
        ))
        assertEquals(listOf("Named Show", "Other", "Show"), report.series.map { it.title })
    }

    @Test fun finalEpisodeDrivesExpectedMissingAndDuplicates() {
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv"),
            item("Show S01E01 copy.mkv", "/Show/Season 1/Show S01E01 copy.mkv"),
            item("Show S01E03 final.mkv", "/Show/Season 1/Show S01E03 final.mkv"),
            item("Show S02E05.mkv", "/Show/Season 2/Show S02E05.mkv"),
            item("Show S02E03 final.mkv", "/Show/Season 2/Show S02E03 final.mkv")
        ))
        val series = report.series.single()
        assertEquals(3, series.expectedBySeason[1])
        assertEquals(listOf(2), series.missingBySeason[1])
        assertEquals(2, series.duplicates.getValue(1).size)
        // A final marker below the highest episode still caps the expected count.
        assertEquals(3, series.expectedBySeason[2])
        assertEquals(listOf(1, 2), series.missingBySeason[2])
        assertEquals(emptyList<EpisodeRef>(), series.duplicates[2])
    }

    @Test fun inventoryPartitionKeepsOrderAndSkipsDirectories() {
        val report = VodScanner.analyze(listOf(
            item("Film 2024.mkv", "/Movies/Film 2024.mkv"),
            item("Show S01E01.srt", "/Show/Show S01E01.srt"),
            item("Loose.mkv", "/Loose.mkv"),
            item("Fake.mkv", "/Fake.mkv", directory = true),
            item("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv")
        ))
        assertEquals(listOf("Film 2024.mkv", "Loose.mkv", "Show S01E01.mkv"), report.videos.map { it.name })
        assertEquals(listOf("Film 2024.mkv"), report.movies.map { it.name })
        assertEquals(listOf("Loose.mkv"), report.unclassifiedVideos.map { it.name })
        assertEquals(listOf("Show S01E01.srt"), report.subtitles.map { it.name })
    }

    @Test fun largeLibraryGroupsEverySeriesOnce() {
        val items = (1..50).flatMap { series ->
            (1..20).map { episode ->
                val name = "Series$series S01E%02d.mkv".format(episode)
                item(name, "/Series$series/Season 1/$name")
            }
        }
        val report = VodScanner.analyze(items)
        assertEquals(1000, report.videos.size)
        assertEquals(50, report.series.size)
        assertTrue(report.series.all { it.seasons.getValue(1).size == 20 })
        assertTrue(report.series.all { it.missingBySeason.getValue(1).isEmpty() })
        assertTrue(report.movies.isEmpty() && report.unclassifiedVideos.isEmpty())
    }
}
