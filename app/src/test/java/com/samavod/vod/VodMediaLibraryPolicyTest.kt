package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VodMediaLibraryPolicyTest {

    private fun file(
        name: String,
        path: String,
        size: Long = 100,
        modified: String = "2026-12-01T00:00:00Z",
        thumbnail: String? = null,
        isDirectory: Boolean = false
    ) = FileItem(name, path, isDirectory, size, modified, thumbnail = thumbnail)

    private fun showCard(): VodSeriesCard {
        val videos = listOf(
            file("Show S01E02.mkv", "/Show/Season 1/Show S01E02.mkv", 200, "2026-12-02T00:00:00Z"),
            file("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv", 100, "2026-12-01T00:00:00Z"),
            file("Show S02E01.mp4", "/Show/Season 2/Show S02E01.mp4", 300, "2026-12-03T00:00:00Z"),
            file("Show Episode 05.mkv", "/Show/Show Episode 05.mkv", 50, "2026-12-04T00:00:00Z")
        )
        val report = VodScanner.analyze(videos)
        return VodLibraryPresentation.series(report.series, videos, "", VodLibrarySort.NAME).single()
    }

    // ---- Episode rows / browse ----

    @Test
    fun rowsKeepUnseasonedEpisodesWithoutInventingASeason() {
        val rows = VodEpisodeBrowser.rows(showCard())
        assertEquals(4, rows.size)
        assertEquals(listOf(1, 2), VodEpisodeBrowser.seasons(rows))
        assertTrue(VodEpisodeBrowser.hasUnseasoned(rows))
        assertEquals(5, rows.single { it.season == null }.episode)
        assertTrue(rows.all { it.isPlayableCandidate })
    }

    @Test
    fun spellingTwinReferencesMatchTheirIndexedFileOnce() {
        val canonical = file("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv", 100)
        val report = VodScanner.analyze(listOf(canonical)).series.single()
        val twinReport = report.copy(
            seasons = mapOf(1 to report.seasons.getValue(1) +
                EpisodeRef(1, 1, "Show S01E01.mkv", "//Show//Season 1//Show S01E01.mkv/"))
        )
        val twinFiles = listOf(
            file("Show S01E01.mkv", " /Show//Season 1/Show S01E01.mkv ", 100)
        )

        val card = VodLibraryPresentation.series(
            listOf(twinReport), twinFiles, "", VodLibrarySort.NAME
        ).single()
        assertEquals(1, card.episodeCount)
        assertEquals(1, card.episodes.size)
        assertEquals(100L, card.totalBytes)

        val rows = VodEpisodeBrowser.rows(twinReport, twinFiles)
        assertEquals(1, rows.size)
        assertTrue(rows.single().isPlayableCandidate)
    }

    @Test
    fun defaultSortIsSeasonThenEpisodeWithUnseasonedLast() {
        val rows = VodEpisodeBrowser.browse(showCard())
        assertEquals(
            listOf(1 to 1, 1 to 2, 2 to 1, null to 5),
            rows.map { it.season to it.episode }
        )
    }

    @Test
    fun descendingSortKeepsUnseasonedLast() {
        val rows = VodEpisodeBrowser.browse(showCard(), sort = VodEpisodeSort.SEASON_EPISODE_DESC)
        assertEquals(
            listOf(2 to 1, 1 to 2, 1 to 1, null to 5),
            rows.map { it.season to it.episode }
        )
    }

    @Test
    fun sortByModifiedAndSizeUseRealFileValues() {
        val byModified = VodEpisodeBrowser.browse(showCard(), sort = VodEpisodeSort.LAST_MODIFIED)
        assertEquals(listOf(5, 1, 2, 1), byModified.map { it.episode })
        assertEquals(null, byModified.first().season)

        val bySize = VodEpisodeBrowser.browse(showCard(), sort = VodEpisodeSort.SIZE)
        assertEquals(listOf(300L, 200L, 100L, 50L), bySize.map { it.file!!.size })
    }

    @Test
    fun seasonFilterSelectsOneSeasonOrOnlyUnseasoned() {
        val card = showCard()
        assertEquals(2, VodEpisodeBrowser.browse(card, seasonFilter = 1).size)
        val unseasoned = VodEpisodeBrowser.browse(card, seasonFilter = VodEpisodeBrowser.UNSEASONED)
        assertEquals(listOf(5), unseasoned.map { it.episode })
        assertTrue(VodEpisodeBrowser.browse(card, seasonFilter = 9).isEmpty())
    }

    @Test
    fun structuredQueriesMatchSeasonAndEpisodeNumerically() {
        val card = showCard()
        for (query in listOf("S01E02", "s1e2", "season 1 episode 2", "الموسم 1 الحلقة 2", "الموسم ١ الحلقة ٢")) {
            val result = VodEpisodeBrowser.browse(card, query = query)
            assertEquals(query, listOf(1 to 2), result.map { it.season to it.episode })
        }
        // Episode-only queries match that episode in any season.
        val episodeOnes = VodEpisodeBrowser.browse(card, query = "حلقة 1")
        assertEquals(listOf(1 to 1, 2 to 1), episodeOnes.map { it.season to it.episode })
        assertTrue(VodEpisodeBrowser.browse(card, query = "S03E01").isEmpty())
    }

    @Test
    fun arabicSearchFoldsDiacriticsTehMarbutaAndDigits() {
        val videos = listOf(
            file("الحلقة ٠١ النُّور.mkv", "/مسلسلات/مسلسل النور/الموسم 1/الحلقة ٠١ النُّور.mkv"),
            file("الحلقة 02.mkv", "/مسلسلات/مسلسل النور/الموسم 1/الحلقة 02.mkv")
        )
        val report = VodScanner.analyze(videos)
        val card = VodLibraryPresentation.series(report.series, videos, "", VodLibrarySort.NAME).single()

        assertEquals(2, VodEpisodeBrowser.browse(card, query = "النور").size)
        assertEquals(2, VodEpisodeBrowser.browse(card, query = "الحلقه").size)
        assertEquals(
            listOf(1),
            VodEpisodeBrowser.browse(card, query = "الحلقة ١").map { it.episode }
        )
        // AND semantics: both tokens must match.
        assertTrue(VodEpisodeBrowser.browse(card, query = "النور غائب").isEmpty())
    }

    @Test
    fun englishSearchMatchesNameAndPathTokens() {
        val card = showCard()
        assertEquals(1, VodEpisodeBrowser.browse(card, query = "episode 05").size)
        assertEquals(4, VodEpisodeBrowser.browse(card, query = "show").size)
        assertTrue(VodEpisodeBrowser.browse(card, query = "show missing").isEmpty())
        assertEquals(4, VodEpisodeBrowser.browse(card, query = "   ").size)
    }

    @Test
    fun groupBySeasonOrdersGroupsAndPreservesRowOrder() {
        val rows = VodEpisodeBrowser.browse(showCard(), sort = VodEpisodeSort.SIZE)
        val groups = VodEpisodeBrowser.groupBySeason(rows)
        assertEquals(listOf(1, 2, null), groups.map { it.season })
        // Size order inside season 1 is preserved (E02 before E01).
        assertEquals(listOf(2, 1), groups[0].rows.map { it.episode })
    }

    @Test
    fun rowWithoutIndexedFileIsNotPlayableAndSortsLastBySize() {
        val report = SeriesReport(
            title = "Show",
            seasons = mapOf(1 to listOf(
                EpisodeRef(1, 1, "Show S01E01.mkv", "/Show/Show S01E01.mkv"),
                EpisodeRef(1, 2, "Show S01E02.mkv", "/Show/Show S01E02.mkv")
            )),
            unseasoned = emptyList(),
            expectedBySeason = mapOf(1 to 2),
            missingBySeason = emptyMap(),
            duplicates = emptyMap()
        )
        val episodes = listOf(file("Show S01E02.mkv", "/Show/Show S01E02.mkv", 10))
        val rows = VodEpisodeBrowser.browse(
            VodEpisodeBrowser.rows(report, episodes), sort = VodEpisodeSort.SIZE
        )
        assertEquals(listOf(2, 1), rows.map { it.episode })
        assertFalse(rows.last().isPlayableCandidate)
        assertNull(rows.last().file)
    }

    @Test
    fun normalizeFoldsArabicVariantsAndSeparators() {
        assertEquals("الحلقه 12", VodEpisodeBrowser.normalize("الحلقة_١٢"))
        assertEquals("show s01e02", VodEpisodeBrowser.normalize("Show.S01E02"))
        assertEquals("الاخيره", VodEpisodeBrowser.normalize("الأخيرة"))
    }

    // ---- Thumbnail policy ----

    @Test
    fun validThumbnailUrlAcceptsOnlyHttpAndHttps() {
        assertEquals(
            "https://cdn.example.com/a.jpg",
            VodThumbnailPolicy.validUrl(" https://cdn.example.com/a.jpg ")
        )
        assertEquals("http://example.com/a.jpg", VodThumbnailPolicy.validUrl("http://example.com/a.jpg"))
        // Only unsigned thumbnails may be persisted in the saved index.
        assertEquals(
            "https://image.example/p.jpg",
            VodThumbnailPolicy.persistableThumbnail("https://image.example/p.jpg")
        )
        assertEquals("/thumbs/p.jpg", VodThumbnailPolicy.persistableThumbnail("/thumbs/p.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("https://h.example/d/a.mp4?sign=x"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("/thumbs/p.jpg?sign=x"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("https://image.example/p.jpg#frag"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("https://user@image.example/p.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail(null))
        assertNull(VodThumbnailPolicy.validUrl(null))
        assertNull(VodThumbnailPolicy.validUrl("  "))
        assertNull(VodThumbnailPolicy.validUrl("file:///sdcard/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("data:image/png;base64,AAAA"))
        assertNull(VodThumbnailPolicy.validUrl("javascript:alert(1)"))
        assertNull(VodThumbnailPolicy.validUrl("content://media/1"))
        assertNull(VodThumbnailPolicy.validUrl("https:///no-host.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://example.com/a b.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("//example.com/a.jpg"))
    }

    @Test
    fun rootRelativeThumbnailNeedsAValidBaseUrl() {
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg"))
        assertEquals(
            "https://openlist.example.com/thumb/a.jpg",
            VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://openlist.example.com/")
        )
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "ftp://example.com"))
        assertNull(VodThumbnailPolicy.validUrl("thumb/a.jpg", "https://example.com"))
    }

    @Test
    fun malformedAbsoluteAuthoritiesAreRejected() {
        // No host at all, empty host with port, non-numeric/oversized/zero
        // ports, underscore host (registry-based authority), broken IPv6.
        assertNull(VodThumbnailPolicy.validUrl("https://"))
        assertNull(VodThumbnailPolicy.validUrl("https://:8080/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://example.com:abc/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://example.com:99999/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://example.com:0/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://ho_st.example.com/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://[::1/a.jpg"))
        // Embedded user-info credentials are rejected, including empty
        // user-info and user:password forms that mask the real host.
        assertNull(VodThumbnailPolicy.validUrl("https://user@example.com/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://user:pass@example.com/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https://@example.com/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("http://user@[::1]:8080/a.jpg"))
        assertNull(VodThumbnailPolicy.validUrl("https:\\\\example.com\\a.jpg"))
        // Well-formed authorities with explicit port / IPv6 still pass.
        assertEquals(
            "https://example.com:8443/a.jpg",
            VodThumbnailPolicy.validUrl("https://example.com:8443/a.jpg")
        )
        assertEquals(
            "http://[::1]:8080/a.jpg",
            VodThumbnailPolicy.validUrl("http://[::1]:8080/a.jpg")
        )
    }

    @Test
    fun malformedBaseUrlsAreRejectedForRootRelativeThumbnails() {
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://:8080"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://example.com:99999"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://ho_st.example.com"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://example.com?x=1"))
        // A base URL carrying user-info credentials is rejected too.
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://user@example.com"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://user:pass@example.com/openlist"))
        assertNull(VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://@example.com"))
        assertEquals(
            "https://example.com:8443/openlist/thumb/a.jpg",
            VodThumbnailPolicy.validUrl("/thumb/a.jpg", "https://example.com:8443/openlist/")
        )
    }

    @Test
    fun movieThumbnailDecisionDistinguishesMissingFromInvalid() {
        val withThumb = file("Film 2024.mkv", "/Movies/Film 2024.mkv",
            thumbnail = "https://cdn.example.com/film.jpg")
        assertEquals(
            VodThumbnailDecision.Remote("https://cdn.example.com/film.jpg", VodThumbnailKind.MOVIE),
            VodThumbnailPolicy.forFile(withThumb)
        )

        val missing = VodThumbnailPolicy.forFile(file("Film.mkv", "/Movies/Film.mkv"))
        assertTrue(missing is VodThumbnailDecision.Placeholder)
        assertEquals(
            VodThumbnailPlaceholderReason.MISSING,
            (missing as VodThumbnailDecision.Placeholder).reason
        )

        val invalid = VodThumbnailPolicy.forFile(
            file("Film.mkv", "/Movies/Film.mkv", thumbnail = "file:///tmp/x.jpg")
        )
        assertEquals(
            VodThumbnailPlaceholderReason.INVALID_URL,
            (invalid as VodThumbnailDecision.Placeholder).reason
        )

        val directory = VodThumbnailPolicy.forFile(
            file("Movies", "/Movies", isDirectory = true, thumbnail = "https://x.example.com/a.jpg")
        )
        assertEquals(
            VodThumbnailPlaceholderReason.DIRECTORY,
            (directory as VodThumbnailDecision.Placeholder).reason
        )
    }

    @Test
    fun seriesThumbnailPicksFirstEpisodeInSeasonEpisodeOrder() {
        val videos = listOf(
            file("Show S02E01.mkv", "/Show/Season 2/Show S02E01.mkv",
                thumbnail = "https://cdn.example.com/s2.jpg"),
            file("Show S01E02.mkv", "/Show/Season 1/Show S01E02.mkv",
                thumbnail = "https://cdn.example.com/s1e2.jpg"),
            file("Show S01E01.mkv", "/Show/Season 1/Show S01E01.mkv", thumbnail = null)
        )
        val report = VodScanner.analyze(videos)
        val card = VodLibraryPresentation.series(report.series, videos, "", VodLibrarySort.NAME).single()
        assertEquals(
            VodThumbnailDecision.Remote("https://cdn.example.com/s1e2.jpg", VodThumbnailKind.SERIES),
            VodThumbnailPolicy.forSeries(card)
        )
    }

    @Test
    fun seriesWithoutUsableThumbnailGetsPlaceholderFromRealTitle() {
        val decision = VodThumbnailPolicy.forSeries(showCard())
        assertTrue(decision is VodThumbnailDecision.Placeholder)
        val placeholder = decision as VodThumbnailDecision.Placeholder
        assertEquals(VodThumbnailKind.SERIES, placeholder.kind)
        assertEquals(VodThumbnailPlaceholderReason.MISSING, placeholder.reason)
        assertEquals("SH", placeholder.initials)
    }

    @Test
    fun initialsComeFromTheRealTitleOnly() {
        assertEquals("FN", VodThumbnailPolicy.initials("Film Name"))
        // First letters of the two Arabic words (م + ا).
        assertEquals("ما", VodThumbnailPolicy.initials("مسلسل النور"))
        assertEquals("?", VodThumbnailPolicy.initials("---"))
        assertEquals("?", VodThumbnailPolicy.initials(""))
    }

    @Test
    fun timeSortingBasisIsHonestlyLastModifiedOnly() {
        // Guard against silently inventing an addedAt basis: the data model
        // exposes modified only, and the policy says so explicitly.
        assertEquals(VodTimeSortBasis.LAST_MODIFIED_ONLY, VodTimeSortBasis.values().single())
    }
}
