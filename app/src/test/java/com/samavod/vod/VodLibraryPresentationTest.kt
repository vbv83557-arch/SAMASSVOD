package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VodLibraryPresentationTest {
    private fun file(name: String, path: String, size: Long, modified: String) =
        FileItem(name, path, false, size, modified)

    @Test
    fun movieSearchMatchesArabicNameAndPathWithoutChangingSourceRecords() {
        val movies = listOf(
            file("فيلم جميل.mkv", "/Movies/Arabic/فيلم جميل.mkv", 500, "2026-12-01T00:00:00Z"),
            file("Other Film.mp4", "/Movies/Foreign/Other Film.mp4", 100, "2026-12-02T00:00:00Z")
        )

        val result = VodLibraryPresentation.movies(movies, "جميل", VodLibrarySort.NAME)

        assertEquals(listOf("/Movies/Arabic/فيلم جميل.mkv"), result.map { it.path })
        assertEquals(2, movies.size)
    }

    @Test
    fun moviesSortByNameModifiedDateAndSize() {
        val movies = listOf(
            file("Zulu.mkv", "/Movies/Zulu.mkv", 500, "2026-12-02T00:00:00Z"),
            file("Alpha.mp4", "/Movies/Alpha.mp4", 100, "2026-12-01T00:00:00Z"),
            file("Beta.mkv", "/Movies/Beta.mkv", 300, "2026-12-03T00:00:00Z")
        )

        assertEquals(listOf("Alpha.mp4", "Beta.mkv", "Zulu.mkv"), VodLibraryPresentation.movies(movies, "", VodLibrarySort.NAME).map { it.name })
        assertEquals(listOf("Beta.mkv", "Zulu.mkv", "Alpha.mp4"), VodLibraryPresentation.movies(movies, "", VodLibrarySort.LAST_MODIFIED).map { it.name })
        assertEquals(listOf("Zulu.mkv", "Beta.mkv", "Alpha.mp4"), VodLibraryPresentation.movies(movies, "", VodLibrarySort.SIZE).map { it.name })
        // Item 79: recently-added uses first-seen stamps; unknown last.
        val addedAt = mapOf("/Movies/Alpha.mp4" to 300L, "/Movies/Zulu.mkv" to 100L)
        assertEquals(
            listOf("Alpha.mp4", "Zulu.mkv", "Beta.mkv"),
            VodLibraryPresentation.movies(movies, "", VodLibrarySort.RECENTLY_ADDED, addedAt).map { it.name }
        )
    }

    @Test
    fun extractsOnlyMetadataActuallyPresentInFileName() {
        assertEquals("Film Name", VodLibraryPresentation.title("Film.Name.2024.1080p.mkv"))
        assertEquals(2024, VodLibraryPresentation.year("Film.Name.2024.1080p.mkv"))
        assertEquals("1080P", VodLibraryPresentation.quality("Film.Name.2024.1080p.mkv"))
        assertEquals("MKV", VodLibraryPresentation.format("Film.Name.2024.1080p.mkv"))
        assertNull(VodLibraryPresentation.year("عنوان عربي.mkv"))
        assertNull(VodLibraryPresentation.quality("عنوان عربي.mkv"))
    }

    @Test
    fun seriesCardsAggregateOnlyIndexedEpisodeFilesAcrossSeasons() {
        val videos = listOf(
            file("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("Show S01E02.mkv", "/Show/Season 1/Show S01E02.mkv", 200, "2026-12-02T00:00:00Z"),
            file("Show S02E01.mp4", "/Show/Season 2/Show S02E01.mp4", 300, "2026-12-03T00:00:00Z"),
            file("Standalone Film.mkv", "/Movies/Standalone Film.mkv", 900, "2026-12-04T00:00:00Z")
        )
        val report = VodScanner.analyze(videos)
        val cards = VodLibraryPresentation.series(report.series, videos, "S02E01", VodLibrarySort.SIZE)

        assertEquals(1, cards.size)
        assertEquals("Show", cards.single().report.title)
        assertEquals(2, cards.single().seasonCount)
        assertEquals(3, cards.single().episodeCount)
        assertEquals(600L, cards.single().totalBytes)
        assertEquals(1_796_256_000_000L, cards.single().latestModifiedMillis)
    }
    @Test
    fun recognizesTurkishAndGenericEpisodeNamingPatterns() {
        val videos = listOf(
            file("Bölüm 01 Final.mp4", "/Dizi/Show/Season 1/Bölüm 01 Final.mp4", 100, "2026-12-01T00:00:00Z"),
            file("Episode 02.mkv", "/Dizi/Show/Season 1/Episode 02.mkv", 200, "2026-12-02T00:00:00Z")
        )

        val report = VodScanner.analyze(videos)

        assertEquals(1, report.series.size)
        assertEquals("Show", report.series.single().title)
        assertEquals(2, report.series.single().seasons.getValue(1).size)
        assertEquals(emptyList<Int>(), report.series.single().missingBySeason[1])
    }

    @Test
    fun keepsVideosWithoutMovieOrEpisodeEvidenceInUnclassifiedBucket() {
        val report = VodScanner.analyze(listOf(
            file("Known Film.mkv", "/Movies/Known Film.mkv", 100, "2026-12-01T00:00:00Z"),
            file("فيلم عربي.mkv", "/أفلام/فيلم عربي.mkv", 150, "2026-12-01T12:00:00Z"),
            file("Film With Year 2024.mp4", "/Downloads/Film With Year 2024.mp4", 200, "2026-12-02T00:00:00Z"),
            file("Random Clip.mp4", "/Downloads/Random Clip.mp4", 300, "2026-12-03T00:00:00Z"),
            file("Show S01E01.mkv", "/Series/Season 1/Show S01E01.mkv", 400, "2026-12-04T00:00:00Z")
        ))

        assertEquals(listOf("Film With Year 2024.mp4", "Known Film.mkv", "فيلم عربي.mkv").sorted(), report.movies.map { it.name }.sorted())
        assertEquals(listOf("Random Clip.mp4"), report.unclassifiedVideos.map { it.name })
        assertEquals(1, report.series.size)
    }

    @Test
    fun doesNotTreatGenericSeriesContainerAsTheSeriesTitle() {
        val report = VodScanner.analyze(listOf(
            file("Show S01E01.mkv", "/Series/Season 1/Show S01E01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("Another Show S01E01.mkv", "/Series/Season 1/Another Show S01E01.mkv", 100, "2026-12-01T00:00:00Z")
        ))

        assertEquals(listOf("Another Show", "Show"), report.series.map { it.title })
    }
    @Test
    fun recognizesArabicEpisodeAndSeasonNamesAndFinalEpisodeMarker() {
        val report = VodScanner.analyze(listOf(
            file("الحلقة 01.mkv", "/مسلسلات/مسلسل النور/الموسم 1/الحلقة 01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("الحلقة 02 الأخيرة.mkv", "/مسلسلات/مسلسل النور/الموسم 1/الحلقة 02 الأخيرة.mkv", 200, "2026-12-02T00:00:00Z")
        ))

        assertEquals(1, report.series.size)
        assertEquals("مسلسل النور", report.series.single().title)
        assertEquals(2, report.series.single().seasons.getValue(1).size)
        assertEquals(2, report.series.single().expectedBySeason.getValue(1))
        assertEquals(emptyList<Int>(), report.series.single().missingBySeason[1])
    }
    @Test
    fun episodePatternWithoutDefensibleSeriesTitleStaysUnclassified() {
        val report = VodScanner.analyze(listOf(
            file("Episode 01.mkv", "/Series/Season 1/Episode 01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("Episode S01E02.mp4", "/Series/Season 1/Episode S01E02.mp4", 100, "2026-12-02T00:00:00Z"),
            file("الحلقة 03.mkv", "/مسلسلات/الموسم 1/الحلقة 03.mkv", 100, "2026-12-03T00:00:00Z")
        ))

        assertTrue(report.series.isEmpty())
        assertEquals(3, report.unclassifiedVideos.size)
    }
    @Test
    fun yearInFilenameDoesNotTurnUnclassifiedSeriesFolderVideoIntoMovie() {
        val report = VodScanner.analyze(listOf(
            file("Unknown 2024 Clip.mp4", "/Series/Season 1/Unknown 2024 Clip.mp4", 100, "2026-12-01T00:00:00Z")
        ))

        assertTrue(report.movies.isEmpty())
        assertEquals(1, report.unclassifiedVideos.size)
    }
}
