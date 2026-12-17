package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the prepared-once episode query and key-once name/modified sorts:
 * results must match evaluating the raw query / comparator per row.
 */
class VodEpisodePreparedQueryTest {

    private fun row(
        season: Int?,
        episode: Int,
        name: String,
        path: String = "/Show/$name",
        modified: String = "2026-12-01T00:00:00Z",
        withFile: Boolean = true
    ) = VodEpisodeRow(
        EpisodeRef(season, episode, name, path),
        if (withFile) FileItem(name, path, false, 100, modified) else null
    )

    private val rows = listOf(
        row(1, 1, "Show S01E01 النُّور.mkv"),
        row(1, 2, "Show S01E02.mkv"),
        row(2, 1, "Show S02E01.mkv"),
        row(null, 5, "Show Episode 05.mkv")
    )

    @Test
    fun browseMatchesPerRowMatchesForEveryQueryKind() {
        val queries = listOf(
            "", "   ", "S01E02", "s1e2", "season 1 episode 2",
            "الموسم 1 الحلقة 2", "الموسم ١ الحلقة ٢", "حلقة 1", "episode 5",
            "show", "النور", "الحلقه", "show النور", "show missing", "S03E01"
        )
        for (query in queries) {
            val expected = rows.filter { VodEpisodeBrowser.matches(it, query) }
                .map { it.season to it.episode }
            val actual = VodEpisodeBrowser.browse(rows, query = query)
                .map { it.season to it.episode }
            assertEquals(query, expected, actual)
        }
    }

    @Test
    fun seasonFilterStillAppliesBeforePreparedQuery() {
        assertEquals(
            listOf(2 to 1),
            VodEpisodeBrowser.browse(rows, query = "حلقة 1", seasonFilter = 2)
                .map { it.season to it.episode }
        )
        assertEquals(
            listOf(null to 5),
            VodEpisodeBrowser.browse(
                rows, query = "show",
                seasonFilter = VodEpisodeBrowser.UNSEASONED
            ).map { it.season to it.episode }
        )
        assertTrue(VodEpisodeBrowser.browse(rows, query = "show", seasonFilter = 9).isEmpty())
    }

    @Test
    fun nameSortUsesNormalizedKeyThenPath() {
        val tied = listOf(
            row(1, 3, "b.mkv", "/Show/z/b.mkv"),
            row(1, 1, "A.mkv", "/Show/a/A.mkv"),
            row(1, 2, "a.mkv", "/Show/m/a.mkv"),
            row(1, 4, "الحلقة.mkv", "/Show/الحلقة.mkv", withFile = false)
        )
        val sorted = VodEpisodeBrowser.sort(tied, VodEpisodeSort.NAME)
        // "a mkv" ties break by path; Arabic name normalizes after Latin here.
        assertEquals(listOf(1, 2, 3, 4), sorted.map { it.episode })
    }

    @Test
    fun lastModifiedSortParsesOnceWithSameTieBreaks() {
        val tied = listOf(
            row(2, 1, "newer.mkv", modified = "2026-12-03T00:00:00Z"),
            row(1, 2, "same-b.mkv", modified = "2026-12-02T00:00:00Z"),
            row(1, 1, "same-a.mkv", modified = "2026-12-02T00:00:00Z"),
            row(null, 9, "no-file.mkv", withFile = false),
            row(1, 3, "bad-date.mkv", modified = "not-a-date")
        )
        val sorted = VodEpisodeBrowser.sort(tied, VodEpisodeSort.LAST_MODIFIED)
        assertEquals(listOf(1, 1, 2, 3, 9), sorted.map { it.episode })
        assertFalse(sorted.first().season == null)
    }

    @Test
    fun normalizeAndInitialsKeepTheirSemantics() {
        assertEquals("الحلقه 01 النور", VodEpisodeBrowser.normalize("  الحلقة_٠١\tالنُّور  "))
        assertEquals("SN", VodThumbnailPolicy.initials("Show Name"))
        assertEquals("SH", VodThumbnailPolicy.initials("Show"))
        assertEquals("?", VodThumbnailPolicy.initials("---"))
    }
}
