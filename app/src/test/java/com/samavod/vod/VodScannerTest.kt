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
            item("Show S01E01.mp4", "/Series/Season 1/Show S01E01.mp4"),
            item("Show S01E01.srt", "/Series/Season 1/Show S01E01.srt"),
            item("Season 1", "/Series/Season 1", directory = true)
        ))

        assertEquals(2, report.videos.size)
        assertEquals(1, report.movies.size)
        assertEquals("Standalone Film.mkv", report.movies.single().name)
        assertEquals(1, report.subtitles.size)
        assertEquals(1, report.series.size)
    }
    @Test fun parsesArabicEpisodeLabelsWithArabicSeasonAndFinalMarker() {
        // Supply a complete season so this test isolates Arabic digit/season parsing
        // and final-marker detection instead of asserting that episodes 1..10 are absent.
        val firstTen = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "١٠")
            .map { number ->
                item(
                    "الحلقة $number.mkv",
                    "/مسلسلات/Show/الموسم ٢/الحلقة $number.mkv"
                )
            }
        val report = VodScanner.analyze(firstTen + listOf(
            item("الحلقة ١١.mkv", "/مسلسلات/Show/الموسم ٢/الحلقة ١١.mkv"),
            item("الحلقة ١٢ الأخيرة.mkv", "/مسلسلات/Show/الموسم ٢/الحلقة ١٢ الأخيرة.mkv")
        ))

        val series = report.series.single()
        assertEquals("Show", series.title)
        val season = series.seasons.getValue(2)
        assertEquals((1..12).toList(), season.map { it.episode })
        assertEquals(false, season.first { it.episode == 11 }.isFinal)
        assertEquals(true, season.first { it.episode == 12 }.isFinal)
        assertEquals(12, series.expectedBySeason[2])
        assertEquals(emptyList<Int>(), series.missingBySeason[2])
        assertTrue(report.movies.isEmpty())
        assertTrue(report.unclassifiedVideos.isEmpty())
    }

    @Test fun parsesArabicEpisodeWithoutSeasonAndSupportsEasternArabicIndicDigits() {
        val report = VodScanner.analyze(listOf(
            item("الحلقة ۱۲.mkv", "/Standalone/الحلقة ۱۲.mkv")
        ))

        val series = report.series.single()
        assertEquals("Standalone", series.title)
        assertEquals(1, series.unseasoned.size)
        assertEquals(12, series.unseasoned.single().episode)
        assertEquals(null, series.unseasoned.single().season)
        assertEquals(false, series.unseasoned.single().isFinal)
        assertTrue(report.movies.isEmpty())
        assertTrue(report.unclassifiedVideos.isEmpty())
    }

    @Test fun spellingTwinsOfOneFileAreNotDuplicateEpisodesOrMovies() {
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv"),
            item("Show S01E01.mkv", "//Show//Season 1//Show S01E01.mkv/"),
            item("Standalone Film.mkv", "/Movies/Standalone Film.mkv"),
            item("Standalone Film.mkv", " /Movies//Standalone Film.mkv ")
        ))

        assertEquals(2, report.videos.size)
        assertEquals(1, report.movies.size)
        val series = report.series.single()
        assertEquals(1, series.seasons.getValue(1).size)
        assertTrue(series.duplicates.isEmpty())
        assertTrue(report.unclassifiedVideos.isEmpty())
    }

    @Test fun paddedNameSpellingsAreStillVideosAndSubtitles() {
        val report = VodScanner.analyze(listOf(
            item("Show S01E01.mkv ", "/Show/Season 1/Show S01E01.mkv "),
            item(" Show S01E01.srt", "/Show/Season 1/ Show S01E01.srt"),
            item("Standalone Film 2024.mp4 ", "/Movies/Standalone Film 2024.mp4 ")
        ))

        assertEquals(2, report.videos.size)
        assertEquals(1, report.subtitles.size)
        assertEquals(1, report.series.size)
        assertEquals(1, report.movies.size)
    }
}
