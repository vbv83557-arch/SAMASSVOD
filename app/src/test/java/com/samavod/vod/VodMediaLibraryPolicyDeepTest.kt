package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deep boundary tests for [VodEpisodeBrowser] and [VodThumbnailPolicy]
 * (the two pure policies in VodMediaLibraryPolicy.kt). These pin the
 * current behaviour at edges the original VodMediaLibraryPolicyTest
 * does not reach; quirks are documented, not fixed.
 */
class VodMediaLibraryPolicyDeepTest {

    private fun file(
        name: String,
        path: String,
        size: Long = 100,
        modified: String = "2026-12-01T00:00:00Z",
        thumbnail: String? = null,
        isDirectory: Boolean = false
    ) = FileItem(name, path, isDirectory, size, modified, thumbnail = thumbnail)

    private fun row(
        season: Int?,
        episode: Int,
        name: String = "Show.mkv",
        path: String = "/Show/$name",
        file: FileItem? = null
    ) = VodEpisodeRow(EpisodeRef(season, episode, name, path), file)

    private fun report(refs: List<EpisodeRef>) = SeriesReport(
        title = "Show",
        seasons = refs.filter { it.season != null }.groupBy { it.season!! },
        unseasoned = refs.filter { it.season == null },
        expectedBySeason = emptyMap(),
        missingBySeason = emptyMap(),
        duplicates = emptyMap()
    )

    @Test
    fun rowsExcludeDirectoriesAndLastFileForAPathWins() {
        val ref = EpisodeRef(1, 1, "First.mkv", "/Show/First.mkv")
        val duplicateRef = EpisodeRef(1, 1, "Second.mkv", "/Show/First.mkv")
        val rows = VodEpisodeBrowser.rows(
            report(listOf(ref, duplicateRef)),
            listOf(
                file("First.mkv", "/Show/First.mkv", size = 999, isDirectory = true),
                file("First.mkv", "/Show/First.mkv", size = 10),
                file("First.mkv", "/Show/First.mkv", size = 20)
            )
        )
        // References de-duplicate first-wins; indexed files last-wins
        // (associateBy), and a directory never becomes the episode file.
        assertEquals(1, rows.size)
        assertEquals("First.mkv", rows.single().ref.name)
        assertEquals(20L, rows.single().file!!.size)
        assertTrue(rows.single().isPlayableCandidate)
    }

    @Test
    fun seasonsAndHasUnseasonedHandleEmptyZeroAndDuplicates() {
        assertEquals(emptyList<Int>(), VodEpisodeBrowser.seasons(emptyList()))
        assertFalse(VodEpisodeBrowser.hasUnseasoned(emptyList()))

        val rows = listOf(row(2, 1), row(2, 2), row(0, 1), row(null, 5))
        assertEquals(listOf(0, 2), VodEpisodeBrowser.seasons(rows))
        assertTrue(VodEpisodeBrowser.hasUnseasoned(rows))
        assertEquals(
            emptyList<Int>(),
            VodEpisodeBrowser.seasons(listOf(row(null, 1)))
        )
        assertFalse(VodEpisodeBrowser.hasUnseasoned(listOf(row(0, 1))))
    }

    @Test
    fun seasonFilterZeroAndOtherNegativesMatchLiterally() {
        val rows = listOf(row(0, 1), row(-2, 2), row(null, 3), row(1, 4))
        assertEquals(
            listOf(1),
            VodEpisodeBrowser.browse(rows, seasonFilter = 0).map { it.episode }
        )
        // Only UNSEASONED (-1) means "no season"; any other negative
        // filter is a literal season number and matches nothing else.
        assertEquals(
            listOf(2),
            VodEpisodeBrowser.browse(rows, seasonFilter = -2).map { it.episode }
        )
        assertEquals(
            listOf(3),
            VodEpisodeBrowser.browse(rows, seasonFilter = VodEpisodeBrowser.UNSEASONED)
                .map { it.episode }
        )
        assertTrue(VodEpisodeBrowser.browse(rows, seasonFilter = -3).isEmpty())
    }

    @Test
    fun nameSortUsesFileNameWhenPresentAndPathBreaksTies() {
        val beta = row(1, 1, "Beta.mkv", "/b", file("Beta.mkv", "/b"))
        val alphaFile = row(1, 2, "Zulu.mkv", "/m", file("Alpha.mkv", "/m"))
        val alphaRefOnly = row(1, 3, "alpha.mkv", "/a")
        val sorted = VodEpisodeBrowser.sort(
            listOf(beta, alphaFile, alphaRefOnly), VodEpisodeSort.NAME
        )
        // The indexed file name wins over the reference name; equal
        // normalized names fall back to reference path order.
        assertEquals(listOf(3, 2, 1), sorted.map { it.episode })
    }

    @Test
    fun sizeSortFloorsNegativeSizesAtZeroAndMissingFileIsLast() {
        val rows = listOf(
            row(1, 1, file = file("a.mkv", "/a", size = -500)),
            row(1, 2, file = file("b.mkv", "/b", size = 0)),
            row(1, 3),
            row(1, 4, file = file("d.mkv", "/d", size = 5))
        )
        val sorted = VodEpisodeBrowser.sort(rows, VodEpisodeSort.SIZE)
        // A negative size is floored to 0 (tying with a real empty file,
        // season/episode order decides), while a missing file uses -1
        // and therefore sorts after both.
        assertEquals(listOf(4, 1, 2, 3), sorted.map { it.episode })
    }

    @Test
    fun modifiedSortTiesBreakBySeasonEpisodeAndGarbageIsLast() {
        val same = "2026-12-02T00:00:00Z"
        val rows = listOf(
            row(1, 3, file = file("c.mkv", "/c", modified = "not-a-date")),
            row(null, 1, file = file("u.mkv", "/u", modified = same)),
            row(1, 5, file = file("e.mkv", "/e", modified = "0")),
            row(2, 2, file = file("b.mkv", "/b", modified = same)),
            row(9, 9, file = file("n.mkv", "/n", modified = "2026-12-03T00:00:00Z")),
            row(1, 4, file = file("d.mkv", "/d", modified = "")),
            row(1, 1, file = file("a.mkv", "/a", modified = same))
        )
        val sorted = VodEpisodeBrowser.sort(rows, VodEpisodeSort.LAST_MODIFIED)
        // Newest first; equal instants by season (unseasoned last) then
        // episode. The epoch string "0" parses as 0 ms, so it sits above
        // unparseable/blank values, which share Long.MIN_VALUE last.
        assertEquals(
            listOf(9 to 9, 1 to 1, 2 to 2, null to 1, 1 to 5, 1 to 3, 1 to 4),
            sorted.map { it.season to it.episode }
        )
    }

    @Test
    fun structuredQueryDigitLimitsAreStrict() {
        val target = row(1, 2)
        assertTrue(VodEpisodeBrowser.matches(target, "s01e002"))
        assertTrue(VodEpisodeBrowser.matches(target, "s1 e2"))
        assertTrue(VodEpisodeBrowser.matches(target, "season 1 ep 2"))
        assertTrue(VodEpisodeBrowser.matches(target, "موسم 1 حلقة 2"))
        assertTrue(VodEpisodeBrowser.matches(target, "episode 002"))
        // Three-digit seasons / four-digit episodes are not structured
        // queries at all; they fall back to token search and miss.
        assertFalse(VodEpisodeBrowser.matches(target, "s100e2"))
        assertFalse(VodEpisodeBrowser.matches(target, "episode 1000"))
        assertFalse(VodEpisodeBrowser.matches(target, "season 100 episode 2"))
        // Season/episode zero are real structured values.
        assertTrue(VodEpisodeBrowser.matches(row(0, 0), "s0e0"))
        assertFalse(VodEpisodeBrowser.matches(row(null, 0), "s0e0"))
    }

    @Test
    fun matchesIsSubstringTokenAndBlankAfterNormalization() {
        val target = row(1, 12, "النور Show.mkv", "/Show/النور Show.mkv")
        assertTrue(VodEpisodeBrowser.matches(target, "   "))
        // A query of only Arabic diacritics normalizes to blank and
        // therefore matches everything, exactly like an empty query.
        assertTrue(VodEpisodeBrowser.matches(target, "ًٌ"))
        assertTrue(VodEpisodeBrowser.matches(target, "sho"))
        assertTrue(VodEpisodeBrowser.matches(target, "show.mkv"))
        // Tatweel in the query is ignored.
        assertTrue(VodEpisodeBrowser.matches(target, "النــور"))
        // Eastern Arabic-Indic digits form a structured episode query.
        assertTrue(VodEpisodeBrowser.matches(target, "episode ۱۲"))
        assertFalse(VodEpisodeBrowser.matches(target, "النور غائب"))

        // Remaining Arabic folds and Persian digits in normalize itself.
        assertEquals(
            "المومن ي 12 اخي الي",
            VodEpisodeBrowser.normalize("  المؤمن_ئ ۱۲-أخي.إلى ")
        )
        assertEquals("a b c d", VodEpisodeBrowser.normalize("A__B--C..D"))
        assertEquals("", VodEpisodeBrowser.normalize("ـًٌ"))
    }

    @Test
    fun groupBySeasonOrdersNegativeZeroThenUnseasonedLast() {
        assertEquals(
            emptyList<VodEpisodeSeasonGroup>(),
            VodEpisodeBrowser.groupBySeason(emptyList())
        )
        val rows = listOf(row(null, 9), row(2, 1), row(-1, 1), row(0, 1), row(2, 2))
        val groups = VodEpisodeBrowser.groupBySeason(rows)
        // A literal season -1 in the data is an ordinary group sorted
        // first; only a null season goes last. Input order is kept
        // inside each group.
        assertEquals(listOf(-1, 0, 2, null), groups.map { it.season })
        assertEquals(listOf(1, 2), groups[2].rows.map { it.episode })
    }

    @Test
    fun validUrlAbsoluteQuirksArePreservedVerbatim() {
        // Scheme/host case and signed query+fragment survive untouched;
        // only persistableThumbnail refuses signed values.
        assertEquals(
            "HTTPS://EXAMPLE.COM/A.JPG",
            VodThumbnailPolicy.validUrl("HTTPS://EXAMPLE.COM/A.JPG")
        )
        assertEquals(
            "https://example.com/a.jpg?sign=x#frag",
            VodThumbnailPolicy.validUrl("https://example.com/a.jpg?sign=x#frag")
        )
        assertEquals(
            "https://example.com:65535/a.jpg",
            VodThumbnailPolicy.validUrl("https://example.com:65535/a.jpg")
        )
        assertNull(VodThumbnailPolicy.validUrl("https://example.com:65536/a.jpg"))
        assertEquals(
            "http://127.0.0.1:8080/a.jpg",
            VodThumbnailPolicy.validUrl("http://127.0.0.1:8080/a.jpg")
        )
        assertEquals(
            "https://example.com/my%20photo.jpg",
            VodThumbnailPolicy.validUrl("https://example.com/my%20photo.jpg")
        )
        // A raw non-ASCII path passes through verbatim: it is neither
        // rejected nor percent-encoded on the caller's behalf.
        assertEquals(
            "https://example.com/صورة.jpg",
            VodThumbnailPolicy.validUrl("https://example.com/صورة.jpg")
        )
    }

    @Test
    fun validUrlRootRelativeJoinIsPlainConcatenation() {
        // The base path is kept and the raw path appended; this is not
        // RFC 3986 resolution (which would drop "/openlist").
        assertEquals(
            "https://example.com/openlist/thumb.jpg",
            VodThumbnailPolicy.validUrl("/thumb.jpg", "https://example.com/openlist")
        )
        assertEquals(
            "https://example.com/thumb.jpg",
            VodThumbnailPolicy.validUrl("/thumb.jpg", "https://example.com///")
        )
        // A query on the root-relative value itself is allowed through.
        assertEquals(
            "https://example.com/thumb.jpg?sign=x",
            VodThumbnailPolicy.validUrl("/thumb.jpg?sign=x", "https://example.com")
        )
        // Dot segments are passed through verbatim, not normalized away.
        assertEquals(
            "https://example.com/../secret.jpg",
            VodThumbnailPolicy.validUrl("/../secret.jpg", "https://example.com")
        )
        assertNull(
            VodThumbnailPolicy.validUrl("/thumb.jpg", "https://example.com#frag")
        )
        assertNull(
            VodThumbnailPolicy.validUrl("//evil.example.com/a.jpg", "https://example.com")
        )
        assertNull(
            VodThumbnailPolicy.validUrl("/thumb\\a.jpg", "https://example.com")
        )
        assertNull(
            VodThumbnailPolicy.validUrl("/thumb a.jpg", "https://example.com")
        )
        assertNull(VodThumbnailPolicy.validUrl("/thumb.jpg", "   "))
    }

    @Test
    fun persistableThumbnailLengthCapAndRelativeRules() {
        val prefix = "https://example.com/"
        val atCap = prefix + "a".repeat(2048 - prefix.length)
        assertEquals(2048, atCap.length)
        assertEquals(atCap, VodThumbnailPolicy.persistableThumbnail(atCap))
        assertNull(VodThumbnailPolicy.persistableThumbnail(atCap + "a"))
        // Padding is trimmed before the value is stored.
        assertEquals(
            "https://example.com/a.jpg",
            VodThumbnailPolicy.persistableThumbnail("  https://example.com/a.jpg  ")
        )
        assertNull(VodThumbnailPolicy.persistableThumbnail("//example.com/a.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("thumb/a.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("/a\\b.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("/a b.jpg"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("/a.jpg#frag"))
        assertNull(VodThumbnailPolicy.persistableThumbnail("   "))
    }

    @Test
    fun initialsEdgeCases() {
        assertEquals("A", VodThumbnailPolicy.initials("A"))
        assertEquals("AB", VodThumbnailPolicy.initials("ab"))
        assertEquals("AB", VodThumbnailPolicy.initials("a b c"))
        assertEquals("1A", VodThumbnailPolicy.initials("123 abc"))
        assertEquals("20", VodThumbnailPolicy.initials("2024"))
        assertEquals("SM", VodThumbnailPolicy.initials("Spider-Man"))
        assertEquals("نو", VodThumbnailPolicy.initials("نور"))
        // A leading emoji is not a word; the real title word supplies
        // both initials.
        assertEquals("FI", VodThumbnailPolicy.initials("🎬 Film"))
        assertEquals("?", VodThumbnailPolicy.initials("🎬🎬"))
    }

    @Test
    fun forFilePassesKindThroughAndBlankThumbnailIsMissing() {
        assertEquals(
            VodThumbnailDecision.Remote(
                "https://cdn.example.com/v.jpg", VodThumbnailKind.VIDEO
            ),
            VodThumbnailPolicy.forFile(
                file("Clip.mkv", "/Clip.mkv", thumbnail = " https://cdn.example.com/v.jpg "),
                kind = VodThumbnailKind.VIDEO
            )
        )
        val blank = VodThumbnailPolicy.forFile(
            file("My Film.mkv", "/My Film.mkv", thumbnail = "   "),
            kind = VodThumbnailKind.EPISODE
        ) as VodThumbnailDecision.Placeholder
        assertEquals(VodThumbnailKind.EPISODE, blank.kind)
        assertEquals(VodThumbnailPlaceholderReason.MISSING, blank.reason)
        assertEquals("MF", blank.initials)

        val directory = VodThumbnailPolicy.forFile(
            file("Movies", "/Movies", isDirectory = true),
            kind = VodThumbnailKind.SERIES
        ) as VodThumbnailDecision.Placeholder
        assertEquals(VodThumbnailKind.SERIES, directory.kind)
        assertEquals(VodThumbnailPlaceholderReason.DIRECTORY, directory.reason)
        // Directory initials come from the raw name, not the cleaned title.
        assertEquals("MO", directory.initials)
    }

    @Test
    fun forSeriesDistinguishesInvalidFromMissingAndUsesBaseUrl() {
        val invalidVideos = listOf(
            file(
                "Show S01E01.mkv", "/Show/Show S01E01.mkv",
                thumbnail = "file:///tmp/x.jpg"
            ),
            file("Show S01E02.mkv", "/Show/Show S01E02.mkv", thumbnail = null)
        )
        val invalidCard = VodLibraryPresentation.series(
            VodScanner.analyze(invalidVideos).series, invalidVideos, "",
            VodLibrarySort.NAME
        ).single()
        val invalid = VodThumbnailPolicy.forSeries(invalidCard)
            as VodThumbnailDecision.Placeholder
        assertEquals(VodThumbnailPlaceholderReason.INVALID_URL, invalid.reason)

        val relativeVideos = listOf(
            file(
                "Show S01E01.mkv", "/Show/Show S01E01.mkv",
                thumbnail = "/thumbs/e1.jpg"
            )
        )
        val relativeCard = VodLibraryPresentation.series(
            VodScanner.analyze(relativeVideos).series, relativeVideos, "",
            VodLibrarySort.NAME
        ).single()
        assertEquals(
            VodThumbnailDecision.Remote(
                "https://openlist.example.com/thumbs/e1.jpg",
                VodThumbnailKind.SERIES
            ),
            VodThumbnailPolicy.forSeries(
                relativeCard, baseUrl = "https://openlist.example.com"
            )
        )
        // Without a base the same non-blank value counts as invalid,
        // not missing.
        val noBase = VodThumbnailPolicy.forSeries(relativeCard)
            as VodThumbnailDecision.Placeholder
        assertEquals(VodThumbnailPlaceholderReason.INVALID_URL, noBase.reason)
    }
}
