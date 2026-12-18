package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 54: deep edges of [VodEpisodeTexts] beyond the basic
 * wording cases — spinner values/labels at the boundaries, Arabic
 * counted-noun forms at every band edge, inconsistent counts rendered
 * literally, and empty-state inputs that contradict each other.
 * The gap 53-54 fix is pinned here: the [VodEpisodeBrowser.UNSEASONED]
 * sentinel never repeats in filter values, negative Arabic counts are
 * treated as 0, and a non-positive total wins over a contradictory
 * positive visible count.
 */
class VodEpisodeTextsDeepTest {
    private fun row(season: Int?, episode: Int = 1) =
        VodEpisodeRow(EpisodeRef(season, episode, "E$episode.mkv", "/Show/E$episode.mkv"), null)

    @Test fun sortLabelsExactAndDistinctInBothLanguages() {
        assertEquals(
            listOf(
                "Season & episode (ascending)",
                "Season & episode (descending)",
                "Last modified",
                "Size (largest first)",
                "Name",
            ),
            VodEpisodeTexts.sortLabels(false)
        )
        assertEquals(
            listOf(
                "الموسم والحلقة (تصاعدي)",
                "الموسم والحلقة (تنازلي)",
                "آخر تعديل",
                "الحجم (الأكبر أولًا)",
                "الاسم",
            ),
            VodEpisodeTexts.sortLabels(true)
        )
        assertEquals(5, VodEpisodeTexts.sortLabels(true).distinct().size)
        assertEquals(5, VodEpisodeTexts.sortLabels(false).distinct().size)
    }

    @Test fun seasonFilterValuesForEmptyAndUnseasonedOnlyRows() {
        assertEquals(listOf<Int?>(null), VodEpisodeTexts.seasonFilterValues(emptyList()))
        assertEquals(
            listOf("All seasons"),
            VodEpisodeTexts.seasonFilterLabels(false, emptyList())
        )
        assertEquals(
            listOf(null, VodEpisodeBrowser.UNSEASONED),
            VodEpisodeTexts.seasonFilterValues(listOf(row(null), row(null, 2)))
        )
    }

    @Test fun seasonFilterValuesDedupeSortAndKeepZeroAndNegatives() {
        val rows = listOf(row(3), row(0), row(3, 2), row(-5), row(1))
        assertEquals(
            listOf(null, -5, 0, 1, 3),
            VodEpisodeTexts.seasonFilterValues(rows)
        )
        assertEquals(
            listOf("All seasons", "Season -5", "Season 0", "Season 1", "Season 3"),
            VodEpisodeTexts.seasonFilterLabels(false, rows)
        )
    }

    @Test fun realSeasonMinusOneCollidesWithUnseasonedSentinel() {
        // UNSEASONED is -1, so a row whose detected season is literally
        // -1 is labelled "No detected season" even with no unseasoned row.
        assertEquals(-1, VodEpisodeBrowser.UNSEASONED)
        assertEquals(
            listOf(null, -1),
            VodEpisodeTexts.seasonFilterValues(listOf(row(-1)))
        )
        assertEquals(
            listOf("All seasons", "No detected season"),
            VodEpisodeTexts.seasonFilterLabels(false, listOf(row(-1)))
        )
        // With a genuinely unseasoned row too, the sentinel still
        // appears only once: the -1 row shares the unseasoned entry.
        assertEquals(
            listOf(null, -1),
            VodEpisodeTexts.seasonFilterValues(listOf(row(-1), row(null)))
        )
        assertEquals(
            listOf("All seasons", "No detected season"),
            VodEpisodeTexts.seasonFilterLabels(false, listOf(row(-1), row(null)))
        )
        assertEquals(
            "دون موسم محدد",
            VodEpisodeTexts.seasonFilterLabel(true, VodEpisodeBrowser.UNSEASONED)
        )
    }

    @Test fun seasonFilterLabelForZeroNegativeAndLargeSeasons() {
        assertEquals("Season 0", VodEpisodeTexts.seasonFilterLabel(false, 0))
        assertEquals("الموسم 0", VodEpisodeTexts.seasonFilterLabel(true, 0))
        assertEquals("Season -2", VodEpisodeTexts.seasonFilterLabel(false, -2))
        assertEquals(
            "Season ${Int.MAX_VALUE}",
            VodEpisodeTexts.seasonFilterLabel(false, Int.MAX_VALUE)
        )
    }

    @Test fun seasonHeadingZeroNegativeAndMissingListVerbatim() {
        assertEquals(
            "Season 0 • 0 episodes",
            VodEpisodeTexts.seasonHeading(false, 0, 0, emptyList())
        )
        assertEquals(
            "الموسم -3 • 0 حلقة",
            VodEpisodeTexts.seasonHeading(true, -3, 0, emptyList())
        )
        // The missing list is joined as given: unsorted, duplicated and
        // negative entries are neither cleaned nor reordered.
        assertEquals(
            "Season 1 • 2 episodes • Missing: 9, 4, 4, -1",
            VodEpisodeTexts.seasonHeading(false, 1, 2, listOf(9, 4, 4, -1))
        )
        assertEquals(
            "حلقات دون موسم محدد • حلقتان • ناقص: 7",
            VodEpisodeTexts.seasonHeading(true, null, 2, listOf(7))
        )
    }

    @Test fun seasonHeadingNegativeEpisodeCountTreatedAsZeroInArabic() {
        assertEquals(
            "Season 1 • -1 episodes",
            VodEpisodeTexts.seasonHeading(false, 1, -1, emptyList())
        )
        // Arabic form selection treats a negative count as 0.
        assertEquals(
            "الموسم 1 • 0 حلقة",
            VodEpisodeTexts.seasonHeading(true, 1, -1, emptyList())
        )
    }

    @Test fun summaryArabicCountedFormsAtEveryBandEdge() {
        assertEquals("0 موسم • 0 حلقة • x", VodEpisodeTexts.summary(true, 0, 0, "x"))
        assertEquals("3 مواسم • 3 حلقات • x", VodEpisodeTexts.summary(true, 3, 3, "x"))
        assertEquals("10 مواسم • 10 حلقات • x", VodEpisodeTexts.summary(true, 10, 10, "x"))
        assertEquals("11 موسمًا • 11 حلقة • x", VodEpisodeTexts.summary(true, 11, 11, "x"))
        assertEquals("100 موسمًا • 100 حلقة • x", VodEpisodeTexts.summary(true, 100, 100, "x"))
        // Negative counts are treated as 0, never the 11+ form.
        assertEquals("0 موسم • 0 حلقة • x", VodEpisodeTexts.summary(true, -1, -1, "x"))
        assertEquals("0 موسم • 0 حلقة • x", VodEpisodeTexts.summary(true, -100, -3, "x"))
    }

    @Test fun summaryEnglishPluralsAndReadableSizeVerbatim() {
        assertEquals("0 seasons • 0 episodes • ", VodEpisodeTexts.summary(false, 0, 0, ""))
        assertEquals(
            "2 seasons • 1 episode •  1 GB ",
            VodEpisodeTexts.summary(false, 2, 1, " 1 GB ")
        )
        assertEquals(
            "-1 seasons • -2 episodes • ?",
            VodEpisodeTexts.summary(false, -1, -2, "?")
        )
    }

    @Test fun resultCounterRendersInconsistentCountsVerbatim() {
        assertEquals("Showing 0 of 0 episodes", VodEpisodeTexts.resultCounter(false, 0, 0))
        assertEquals("Showing 9 of 2 episodes", VodEpisodeTexts.resultCounter(false, 9, 2))
        assertEquals("الحلقات: -1 من -5", VodEpisodeTexts.resultCounter(true, -1, -5))
    }

    @Test fun emptyStateWithContradictoryCounts() {
        // A zero/negative total wins over a contradictory positive
        // visible count; visible above a positive total is still NONE.
        assertEquals(VodEpisodeEmptyState.NO_EPISODES, VodEpisodeTexts.emptyState(0, 1))
        assertEquals(VodEpisodeEmptyState.NO_EPISODES, VodEpisodeTexts.emptyState(-3, 5))
        assertEquals(VodEpisodeEmptyState.NONE, VodEpisodeTexts.emptyState(2, 9))
        // A negative visible count is "nothing visible".
        assertEquals(VodEpisodeEmptyState.NO_MATCH, VodEpisodeTexts.emptyState(9, -1))
        assertEquals(VodEpisodeEmptyState.NO_EPISODES, VodEpisodeTexts.emptyState(-1, -1))
        assertEquals(VodEpisodeEmptyState.NO_EPISODES, VodEpisodeTexts.emptyState(0, -2))
    }

    @Test fun emptyTextExactForEveryStateAndLanguage() {
        assertNull(VodEpisodeTexts.emptyText(false, VodEpisodeEmptyState.NONE))
        assertNull(VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NONE))
        assertEquals(
            "No matching episodes. Change the search or filter.",
            VodEpisodeTexts.emptyText(false, VodEpisodeEmptyState.NO_MATCH)
        )
        assertEquals(
            "لا توجد حلقات مطابقة. غيّر البحث أو الفلتر.",
            VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NO_MATCH)
        )
        assertEquals(
            "No episodes for this series are in the index yet. " +
                "Scan the library or check the series folder.",
            VodEpisodeTexts.emptyText(false, VodEpisodeEmptyState.NO_EPISODES)
        )
        assertEquals(
            "لا حلقات مسجلة لهذا المسلسل في الفهرس بعد. افحص المكتبة أو تحقق من مجلد المسلسل.",
            VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NO_EPISODES)
        )
        assertTrue(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NO_MATCH))
        assertFalse(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NO_EPISODES))
        assertFalse(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NONE))
    }

    @Test fun indexNoticeAllFourCombinationsExact() {
        assertEquals(
            "بيانات الفهرس محفوظة؛ لم يتم فحص وجود كل حلقة مباشرة.",
            VodEpisodeTexts.indexNotice(arabic = true, connected = true)
        )
        assertEquals(
            "Saved index records; individual episode existence has not been live-checked.",
            VodEpisodeTexts.indexNotice(arabic = false, connected = true)
        )
        assertEquals(
            "غير متصل؛ يعرض التطبيق آخر فهرس محفوظ.",
            VodEpisodeTexts.indexNotice(arabic = true, connected = false)
        )
        assertEquals(
            "Offline; showing the last saved index.",
            VodEpisodeTexts.indexNotice(arabic = false, connected = false)
        )
    }

    @Test fun remainingWordingExactInBothLanguages() {
        assertEquals(
            "ابحث برقم الحلقة أو الاسم أو المسار، مثل: حلقة ٢",
            VodEpisodeTexts.searchHint(true)
        )
        assertEquals(
            "Search by episode, name or path, e.g. S01E02",
            VodEpisodeTexts.searchHint(false)
        )
        assertEquals("بحث داخل حلقات هذا المسلسل", VodEpisodeTexts.searchContentDescription(true))
        assertEquals(
            "Search within this series' episodes",
            VodEpisodeTexts.searchContentDescription(false)
        )
        assertEquals("ترتيب الحلقات", VodEpisodeTexts.sortTitle(true))
        assertEquals("Episode order", VodEpisodeTexts.sortTitle(false))
        assertEquals("الموسم", VodEpisodeTexts.seasonFilterTitle(true))
        assertEquals("Season", VodEpisodeTexts.seasonFilterTitle(false))
        assertEquals(
            "تاريخ الإضافة غير متاح من بيانات OpenList الحالية؛ الفرز الزمني يستخدم تاريخ آخر تعديل.",
            VodEpisodeTexts.timeHonesty(true)
        )
        assertEquals(
            "OpenList does not expose an added date here; time sorting uses the " +
                "server's last-modified value.",
            VodEpisodeTexts.timeHonesty(false)
        )
        assertEquals("مسح البحث والفلتر", VodEpisodeTexts.clearSearchAndFilter(true))
        assertEquals("غير متاحة في الفهرس", VodEpisodeTexts.notInIndex(true))
        assertEquals("Not in the index", VodEpisodeTexts.notInIndex(false))
        assertEquals(VodEpisodeTexts.empty(true), VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NO_MATCH))
    }
}
