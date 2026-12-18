package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 52: deep edges of [VodScanner] beyond VodScannerTest and
 * VodScannerSinglePassTest. Remaining quirks are pinned as-is; the gap
 * 51/52 fixes (token-boundary son/ep, untruncated numbers, directory rows
 * not hiding file twins, unseasoned duplicates, case-insensitive series
 * grouping) are pinned to the corrected behaviour.
 */
class VodScannerDeepTest {
    private fun item(name: String, path: String, directory: Boolean = false) =
        FileItem(name, path, directory, 100L, "2026-12-05T10:00:00Z")

    @Test
    fun emptyAndNonMediaInventoriesStayEmpty() {
        val empty = VodScanner.analyze(emptyList())
        assertTrue(empty.videos.isEmpty() && empty.movies.isEmpty())
        assertTrue(empty.unclassifiedVideos.isEmpty() && empty.subtitles.isEmpty())
        assertTrue(empty.series.isEmpty())

        val report = VodScanner.analyze(listOf(
            item("notes.txt", "/Show/notes.txt"),
            item("cover.jpg", "/Show/cover.jpg"),
            item("noextension", "/Show/noextension"),
            item("movie.mkv.backup", "/Show/movie.mkv.backup"),
            item("movie.", "/Show/movie.")
        ))
        assertTrue(report.videos.isEmpty() && report.subtitles.isEmpty() && report.series.isEmpty())
    }

    @Test
    fun directoryRowDoesNotHideItsFileTwin() {
        // A directory row never claims the path identity, so the same-path
        // file row counts whichever order they are listed in. True file
        // twins at one path still deduplicate to one video.
        val dirFirst = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Show S01E01.mkv", directory = true),
            item("Show S01E01.mkv", "/Show/Show S01E01.mkv")
        ))
        assertEquals(1, dirFirst.videos.size)
        assertEquals(listOf(1), dirFirst.series.single().seasons.getValue(1).map { it.episode })

        val fileFirst = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/Show/Show S01E01.mkv"),
            item("Show S01E01.mkv", "/Show/Show S01E01.mkv", directory = true),
            item("Show S01E01.mkv", "/Show/Show S01E01.mkv")
        ))
        assertEquals(1, fileFirst.videos.size)
        assertEquals(1, fileFirst.series.single().seasons.getValue(1).size)
    }

    @Test
    fun blankAndRootPathsKeepLiteralIdentity() {
        // Blank-path identity is the literal path plus name, so a padded
        // blank path is a distinct row; "/" canonicalizes to one identity
        // regardless of name. Pinned.
        val report = VodScanner.analyze(listOf(
            item("A 2024.mkv", ""),
            item("A 2024.mkv", ""),
            item("A 2024.mkv", "  "),
            item("B 2024.mkv", ""),
            item("C 2024.mkv", "/"),
            item("D 2024.mkv", "//")
        ))
        assertEquals(
            listOf("A 2024.mkv", "A 2024.mkv", "B 2024.mkv", "C 2024.mkv"),
            report.videos.map { it.name }
        )
    }

    @Test
    fun extensionEdgesDotfileUppercaseAndSubtitle() {
        // A dotfile named ".mkv" counts as a video (extension is the text
        // after the last dot), uppercase extensions match, and an
        // episode-named subtitle is never parsed as an episode. Pinned.
        val report = VodScanner.analyze(listOf(
            item(".mkv", "/Loose/.mkv"),
            item("FILM 2024.MKV", "/Loose/FILM 2024.MKV"),
            item("Show S01E01.srt", "/Show/Show S01E01.srt"),
            item("Show S01E01.ass", "/Show/Show S01E01.ass")
        ))
        assertEquals(listOf(".mkv", "FILM 2024.MKV"), report.videos.map { it.name })
        assertEquals(listOf("FILM 2024.MKV"), report.movies.map { it.name })
        assertEquals(listOf(".mkv"), report.unclassifiedVideos.map { it.name })
        assertEquals(2, report.subtitles.size)
        assertTrue(report.series.isEmpty())
    }

    @Test
    fun seasonEpisodeFormsAndDigitWidthEdges() {
        val report = VodScanner.analyze(listOf(
            item("Show Season 2 Episode 3.mkv", "/Show/Show Season 2 Episode 3.mkv"),
            item("Show S1E2.mkv", "/Show/Show S1E2.mkv"),
            // Numbers are read in full, never truncated: E1234 is episode
            // 1234 and S123E01 is season 123 episode 1.
            item("Show S01E1234.mkv", "/Show/Show S01E1234.mkv"),
            item("Show S123E01.mkv", "/Show/Show S123E01.mkv"),
            // A digit run longer than six is rejected outright rather
            // than parsed truncated.
            item("Show S01E1234567.mkv", "/Show/Show S01E1234567.mkv")
        ))
        val series = report.series.single()
        assertEquals(listOf(3), series.seasons.getValue(2).map { it.episode })
        assertEquals(listOf(2, 1234), series.seasons.getValue(1).map { it.episode })
        assertEquals(1234, series.expectedBySeason[1])
        assertEquals(1232, series.missingBySeason.getValue(1).size)
        assertEquals(listOf(1), series.seasons.getValue(123).map { it.episode })
        assertEquals(listOf("Show S01E1234567.mkv"), report.unclassifiedVideos.map { it.name })
    }

    @Test
    fun seasonAndEpisodeZeroAreRealValues() {
        val report = VodScanner.analyze(listOf(
            item("Show S00E00.mkv", "/Show/Show S00E00.mkv"),
            item("Show S00E02.mkv", "/Show/Show S00E02.mkv")
        ))
        val series = report.series.single()
        assertEquals(listOf(0, 2), series.seasons.getValue(0).map { it.episode })
        assertEquals(2, series.expectedBySeason[0])
        assertEquals(listOf(1), series.missingBySeason[0])
    }

    @Test
    fun sonFinalMarkerNeedsATokenBoundary() {
        // "son" inside "Jackson" is not a final marker; a standalone
        // "son" (separate or digit-adjacent) and "finale" still are.
        val report = VodScanner.analyze(listOf(
            item("Jackson S01E05.mkv", "/Jackson/Jackson S01E05.mkv"),
            item("Show S01E01 finale.mkv", "/Show/Show S01E01 finale.mkv"),
            item("Show S01E02 son.mkv", "/Show/Show S01E02 son.mkv"),
            item("Show S01E03 son2.mkv", "/Show/Show S01E03 son2.mkv")
        ))
        val jackson = report.series.first { it.title == "Jackson" }
        assertEquals(false, jackson.seasons.getValue(1).single().isFinal)
        assertEquals(5, jackson.expectedBySeason[1])
        assertEquals(listOf(1, 2, 3, 4), jackson.missingBySeason[1])
        val show = report.series.first { it.title == "Show" }
        assertEquals(listOf(true, true, true), show.seasons.getValue(1).map { it.isFinal })
    }

    @Test
    fun turkishEpisodesTakeSeasonFromPrefixFolder() {
        val report = VodScanner.analyze(listOf(
            item("Bölüm 5 final.mkv", "/My Show/S2/Bölüm 5 final.mkv"),
            item("Bolum 6 son.mkv", "/My Show/S2/Bolum 6 son.mkv"),
            item("Bölüm 7.mkv", "/My Show/S2/Bölüm 7.mkv"),
            // "son" inside "Jackson" is not a Turkish final marker either.
            item("Bolum 8 Jackson.mkv", "/My Show/S2/Bolum 8 Jackson.mkv")
        ))
        val series = report.series.single()
        assertEquals("My Show", series.title)
        val season = series.seasons.getValue(2)
        assertEquals(listOf(5, 6, 7, 8), season.map { it.episode })
        assertEquals(listOf(true, true, false, false), season.map { it.isFinal })
        // The highest final episode (6) caps expected below episode 7.
        assertEquals(6, series.expectedBySeason[2])
        assertEquals(listOf(1, 2, 3, 4), series.missingBySeason[2])
    }

    @Test
    fun arabicEpisodeVariantsAndFinalWord() {
        val report = VodScanner.analyze(listOf(
            item("حلقة 3 نهائي.mkv", "/Show/موسم 1/حلقة 3 نهائي.mkv"),
            item("الحلقه ٤.mkv", "/Show/موسم 1/الحلقه ٤.mkv"),
            // Arabic episode numbers are not truncated either.
            item("الحلقة 1234.mkv", "/Show/موسم 1/الحلقة 1234.mkv")
        ))
        val series = report.series.single()
        assertEquals("Show", series.title)
        val season = series.seasons.getValue(1)
        assertEquals(listOf(3, 4, 1234), season.map { it.episode })
        assertEquals(listOf(true, false, false), season.map { it.isFinal })
        assertEquals(3, series.expectedBySeason[1])
        assertEquals(listOf(1, 2), series.missingBySeason[1])
    }

    @Test
    fun genericEpisodeNeedsATokenBoundaryAndNeverMarksFinal() {
        // "ep" inside "Deep"/"Step" is not an episode marker; standalone
        // "Episode"/"Ep"/"ep8" forms still parse. The generic branch
        // hardcodes isFinal=false even with "final" present. Pinned.
        val report = VodScanner.analyze(listOf(
            item("Deep 5.mkv", "/Show/Deep 5.mkv"),
            item("Step 9.mkv", "/Show/Step 9.mkv"),
            item("Episode 6 final.mkv", "/Show/Episode 6 final.mkv"),
            item("Ep 7.mkv", "/Show/Ep 7.mkv"),
            item("Show ep8.mkv", "/Show/Show ep8.mkv"),
            // A three-digit season folder is read in full too.
            item("Episode 9.mkv", "/Show/Season 123/Episode 9.mkv")
        ))
        val series = report.series.single()
        assertEquals("Show", series.title)
        assertEquals(listOf(9), series.seasons.getValue(123).map { it.episode })
        assertEquals(listOf(6, 7, 8), series.unseasoned.map { it.episode })
        assertEquals(listOf(false, false, false), series.unseasoned.map { it.isFinal })
        assertEquals(
            listOf("Deep 5.mkv", "Step 9.mkv"),
            report.unclassifiedVideos.map { it.name }
        )
    }

    @Test
    fun episodeMarkerInFolderSegmentParsesTheFile() {
        // The deepest matching segment wins, even when it is a folder and
        // the file name itself carries no marker.
        val report = VodScanner.analyze(listOf(
            item("movie.mkv", "/Show S01E02/movie.mkv")
        ))
        val series = report.series.single()
        assertEquals("Show", series.title)
        assertEquals(listOf(2), series.seasons.getValue(1).map { it.episode })
        assertTrue(report.movies.isEmpty() && report.unclassifiedVideos.isEmpty())
    }

    @Test
    fun untitledEpisodeFallsBackToUnclassifiedAndFolderBecomesTitle() {
        // With no folder and no title in the name the episode is dropped
        // from series and reclassified as a plain video; but any
        // non-generic folder, even "Movies", becomes the series title.
        // Pinned.
        val report = VodScanner.analyze(listOf(
            item("S01E01.mkv", "/S01E01.mkv"),
            item("S01E02.mkv", "/Movies/S01E02.mkv")
        ))
        assertEquals(listOf("Movies"), report.series.map { it.title })
        assertEquals(listOf(2), report.series.single().seasons.getValue(1).map { it.episode })
        assertTrue(report.movies.isEmpty())
        assertEquals(listOf("S01E01.mkv"), report.unclassifiedVideos.map { it.name })
    }

    @Test
    fun movieYearBoundaries() {
        val names = listOf(
            "Film 1899.mkv", "Film 1900.mkv", "Film 2099.mkv",
            "Film 2100.mkv", "Film 12024.mkv", "Film 20245.mkv"
        )
        val report = VodScanner.analyze(names.map { item(it, "/Loose/$it") })
        assertEquals(listOf("Film 1900.mkv", "Film 2099.mkv"), report.movies.map { it.name })
        assertEquals(4, report.unclassifiedVideos.size)
    }

    @Test
    fun movieFolderBeatsSeriesContainerButYearDoesNot() {
        val report = VodScanner.analyze(listOf(
            item("Film.mkv", "/Series/Movies/Film.mkv"),
            item("Film 2024.mkv", "/Movies/Series/Film 2024.mkv"),
            item("Other.mkv", "/أفلام/Other.mkv"),
            item("Suppressed 2024.mkv", "/Series/Suppressed 2024.mkv"),
            item("Seasoned 2024.mkv", "/Show/Season 1/Seasoned 2024.mkv")
        ))
        assertEquals(
            listOf("Film.mkv", "Film 2024.mkv", "Other.mkv"),
            report.movies.map { it.name }
        )
        assertEquals(
            listOf("Suppressed 2024.mkv", "Seasoned 2024.mkv"),
            report.unclassifiedVideos.map { it.name }
        )
        assertTrue(report.series.isEmpty())
    }

    @Test
    fun unseasonedDuplicatesAreReportedAndTitleCaseGroupsTogether() {
        // Unseasoned duplicates are reported like seasoned ones, under
        // the sentinel key -1, and "Show"/"show" are one series keeping
        // the first spelling seen.
        val report = VodScanner.analyze(listOf(
            item("Episode 1.mkv", "/Show/Episode 1.mkv"),
            item("Episode 1 copy.mkv", "/Show/Episode 1 copy.mkv"),
            item("Show S01E01.mkv", "/show/Show S01E01.mkv")
        ))
        val series = report.series.single()
        assertEquals("Show", series.title)
        assertEquals(2, series.unseasoned.size)
        assertEquals(2, series.duplicates.getValue(-1).size)
        assertEquals(listOf(1), series.seasons.getValue(1).map { it.episode })

        val reversed = VodScanner.analyze(listOf(
            item("Show S01E01.mkv", "/show/Show S01E01.mkv"),
            item("Episode 1.mkv", "/Show/Episode 1.mkv")
        ))
        assertEquals("show", reversed.series.single().title)
    }
}
