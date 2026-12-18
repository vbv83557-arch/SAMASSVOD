package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 37: deep edges of [VodLibraryPresentation] beyond the
 * common shapes in VodLibraryPresentationTest — the exact year and
 * quality pattern boundaries, title/format corners, movie sort
 * tie-breakers, and series aggregation over canonical-path twins,
 * missing episodes and duplicate index rows. The totalBytes sum
 * saturates at Long.MAX_VALUE instead of wrapping on overflow.
 */
class VodLibraryPresentationDeepTest {
    private fun file(name: String, path: String, size: Long, modified: String) =
        FileItem(name, path, false, size, modified)

    private fun report(
        title: String,
        seasons: Map<Int, List<EpisodeRef>> = emptyMap(),
        unseasoned: List<EpisodeRef> = emptyList()
    ) = SeriesReport(title, seasons, unseasoned, emptyMap(), emptyMap(), emptyMap())

    private fun ref(path: String) = EpisodeRef(null, 1, path.substringAfterLast('/'), path)

    @Test fun yearPatternBoundariesAreExact() {
        // Only 19xx/20xx four-digit runs count; the 1888..2100 range
        // check can never widen that, so both range ends stay null.
        assertEquals(1900, VodLibraryPresentation.year("Film.1900.mkv"))
        assertEquals(2099, VodLibraryPresentation.year("Film.2099.mkv"))
        assertNull(VodLibraryPresentation.year("Film.1888.mkv"))
        assertNull(VodLibraryPresentation.year("Film.2100.mkv"))
        // A digit on either side defeats the match entirely.
        assertNull(VodLibraryPresentation.year("Film.12024.mkv"))
        assertNull(VodLibraryPresentation.year("Film.20245.mkv"))
        // First match wins when several years appear.
        assertEquals(1999, VodLibraryPresentation.year("Film.1999.2024.mkv"))
        assertEquals("Film", VodLibraryPresentation.title("Film.1999.2024.mkv"))
        // An unmatched year-like number stays in the title.
        assertEquals("Film 1888", VodLibraryPresentation.title("Film.1888.mkv"))
        assertEquals("Film 20245", VodLibraryPresentation.title("Film.20245.mkv"))
    }

    @Test fun qualityPatternHasNoWordBoundaries() {
        assertEquals("4K", VodLibraryPresentation.quality("Film.4K.mkv"))
        assertEquals("2160P", VodLibraryPresentation.quality("Film.2160P.mkv"))
        assertEquals("8K", VodLibraryPresentation.quality("Film.8k.mkv"))
        // First match wins, and a bare number without the p is nothing.
        assertEquals("720P", VodLibraryPresentation.quality("Film.720p.1080p.mkv"))
        assertNull(VodLibraryPresentation.quality("Film.1080.mkv"))
        assertNull(VodLibraryPresentation.quality("Film.1440p.mkv"))
        // No boundaries: 4k inside a longer token still matches and is
        // cut out of the title.
        assertEquals("4K", VodLibraryPresentation.quality("Film.84k.mkv"))
        assertEquals("Film Name", VodLibraryPresentation.title("Film4kName.mkv"))
    }

    @Test fun titleAndFormatCorners() {
        assertEquals("", VodLibraryPresentation.title(".mkv"))
        assertEquals("noext", VodLibraryPresentation.title("noext"))
        assertEquals("Film", VodLibraryPresentation.title("Film."))
        assertEquals("Film", VodLibraryPresentation.title("Film..2024..mkv"))
        assertEquals("Film Name", VodLibraryPresentation.title("Film__Name__2024.mkv"))
        assertEquals("MKV", VodLibraryPresentation.format("Film.MKV"))
        assertEquals("MKV", VodLibraryPresentation.format(".mkv"))
        assertEquals("GZ", VodLibraryPresentation.format("archive.tar.gz"))
        assertEquals("—", VodLibraryPresentation.format("Film"))
        assertEquals("—", VodLibraryPresentation.format("Film."))
        assertEquals("M K V", VodLibraryPresentation.format("Film.m k v"))
    }

    @Test fun movieFilteringAndSortTieBreakers() {
        val dir = FileItem("Film Dir", "/Movies/Film Dir", true, 999, "2026-12-05T00:00:00Z")
        val a = file("Film.2024.mkv", "/b/Film.2024.mkv", 100, "2026-12-01T00:00:00Z")
        val b = file("Film.2023.mkv", "/a/Film.2023.mkv", 100, "2026-12-01T00:00:00Z")
        val neg = file("Alpha.mkv", "/Movies/Alpha.mkv", -50, "garbage")
        val zero = file("Beta.mkv", "/Movies/Beta.mkv", 0, "")
        val items = listOf(dir, a, b, neg, zero)

        // Directories never appear, even when the query matches them;
        // a whitespace-only query matches everything.
        assertEquals(4, VodLibraryPresentation.movies(items, "   ", VodLibrarySort.NAME).size)
        assertTrue(
            VodLibraryPresentation.movies(items, "film dir", VodLibrarySort.NAME).isEmpty()
        )
        // Query is trimmed and case-insensitive, and may match only
        // the path, not the name.
        assertEquals(
            listOf("/a/Film.2023.mkv"),
            VodLibraryPresentation.movies(items, "  /A/ ", VodLibrarySort.NAME).map { it.path }
        )
        // NAME: identical titles (year stripped) fall back to path.
        assertEquals(
            listOf("Alpha.mkv", "Beta.mkv", "Film.2023.mkv", "Film.2024.mkv"),
            VodLibraryPresentation.movies(items, "", VodLibrarySort.NAME).map { it.name }
        )
        // SIZE: negative size floors to 0 and ties with a real 0,
        // broken by title; equal size and title keep input order.
        assertEquals(
            listOf("Film.2024.mkv", "Film.2023.mkv", "Alpha.mkv", "Beta.mkv"),
            VodLibraryPresentation.movies(items, "", VodLibrarySort.SIZE).map { it.name }
        )
        // LAST_MODIFIED: unparseable stamps sink last (title order
        // between them), equal stamps fall back to title then stable
        // input order.
        assertEquals(
            listOf("Film.2024.mkv", "Film.2023.mkv", "Alpha.mkv", "Beta.mkv"),
            VodLibraryPresentation.movies(items, "", VodLibrarySort.LAST_MODIFIED).map { it.name }
        )
    }

    @Test fun seriesAggregationCanonicalTwinsMissingAndDuplicates() {
        val videos = listOf(
            file("S01E01.mkv", "/Show/S01E01.mkv", 100, "2026-12-01T00:00:00Z"),
            // Same canonical path recorded twice in the index: the
            // last row wins for size and modified.
            file("S01E02.mkv", "//Show//S01E02.mkv", 200, "2026-12-02T00:00:00Z"),
            file("S01E02.mkv", "/Show/S01E02.mkv", 250, "2026-12-03T00:00:00Z"),
            // A directory row never satisfies an episode reference.
            FileItem("S01E03.mkv", "/Show/S01E03.mkv", true, 400, "2026-12-04T00:00:00Z"),
            file("Extra.mkv", "/Show/Extra.mkv", -10, "garbage")
        )
        val show = report(
            "Show",
            seasons = mapOf(
                1 to listOf(
                    ref("/Show/S01E01.mkv"),
                    // Canonical twin of the same episode: counted once.
                    ref("//Show//S01E01.mkv"),
                    ref("/Show/S01E02.mkv"),
                    ref("/Show/S01E03.mkv"),
                    // Referenced but not indexed: counts as an
                    // episode, contributes no file, bytes or date.
                    ref("/Show/S01E04.mkv")
                ),
                // An empty season still counts toward seasonCount.
                2 to emptyList()
            ),
            unseasoned = listOf(ref("/Show/Extra.mkv"))
        )
        val card = VodLibraryPresentation.series(
            listOf(show), videos, "", VodLibrarySort.NAME
        ).single()

        assertEquals(2, card.seasonCount)
        assertEquals(5, card.episodeCount)
        assertEquals(3, card.episodes.size)
        // 100 + 250 (last duplicate) + 0 (negative floored).
        assertEquals(350L, card.totalBytes)
        assertEquals(
            VodLibraryPresentation.modifiedMillis("2026-12-03T00:00:00Z"),
            card.latestModifiedMillis
        )
    }

    @Test fun seriesQuerySortAndEmptyCards() {
        val videos = listOf(
            file("Pilot.mkv", "/Zeta/Pilot.mkv", 10, "garbage"),
            file("Finale.mkv", "/Alpha/Finale.mkv", 10, "also garbage")
        )
        val zeta = report("Zeta", unseasoned = listOf(ref("/Zeta/Pilot.mkv")))
        val alpha = report("Alpha", unseasoned = listOf(ref("/Alpha/Finale.mkv")))
        val empty = report("Empty Show")
        val reports = listOf(zeta, alpha, empty)

        // A report with no references is still a zero card under a
        // blank query, and disappears under a non-matching query.
        val all = VodLibraryPresentation.series(reports, videos, "", VodLibrarySort.NAME)
        assertEquals(listOf("Alpha", "Empty Show", "Zeta"), all.map { it.report.title })
        val emptyCard = all[1]
        assertEquals(0, emptyCard.episodeCount)
        assertEquals(0L, emptyCard.totalBytes)
        assertNull(emptyCard.latestModifiedMillis)
        // Query may match only an episode name, trimmed and folded.
        assertEquals(
            listOf("Zeta"),
            VodLibraryPresentation.series(reports, videos, " pilot ", VodLibrarySort.NAME)
                .map { it.report.title }
        )
        // SIZE and LAST_MODIFIED ties (equal bytes, both dates null)
        // fall back to title; the empty card sinks last by size.
        assertEquals(
            listOf("Alpha", "Zeta", "Empty Show"),
            VodLibraryPresentation.series(reports, videos, "", VodLibrarySort.SIZE)
                .map { it.report.title }
        )
        assertEquals(
            listOf("Alpha", "Empty Show", "Zeta"),
            VodLibraryPresentation.series(reports, videos, "", VodLibrarySort.LAST_MODIFIED)
                .map { it.report.title }
        )
        assertTrue(
            VodLibraryPresentation.series(emptyList(), videos, "", VodLibrarySort.NAME).isEmpty()
        )
    }

    @Test fun seriesTotalBytesSaturatesOnOverflow() {
        // Like the analytics totals, the series byte sum saturates
        // at Long.MAX_VALUE instead of wrapping negative.
        val videos = listOf(
            file("E1.mkv", "/Show/E1.mkv", Long.MAX_VALUE, "2026-12-01T00:00:00Z"),
            file("E2.mkv", "/Show/E2.mkv", Long.MAX_VALUE, "2026-12-01T00:00:00Z")
        )
        val show = report(
            "Show",
            unseasoned = listOf(ref("/Show/E1.mkv"), ref("/Show/E2.mkv"))
        )
        val card = VodLibraryPresentation.series(
            listOf(show), videos, "", VodLibrarySort.NAME
        ).single()
        assertEquals(Long.MAX_VALUE, card.totalBytes)
    }
}
