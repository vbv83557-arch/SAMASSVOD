package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VodEpisodeTextsTest {
    private fun row(season: Int?, episode: Int) =
        VodEpisodeRow(EpisodeRef(season, episode, "E$episode.mkv", "/Show/E$episode.mkv"), null)

    @Test fun sortLabelsMatchEnumOrderInBothLanguages() {
        assertEquals(VodEpisodeSort.values().size, VodEpisodeTexts.sortLabels(true).size)
        assertEquals("الموسم والحلقة (تصاعدي)", VodEpisodeTexts.sortLabels(true).first())
        assertEquals("Name", VodEpisodeTexts.sortLabels(false).last())
        assertEquals("آخر تعديل", VodEpisodeTexts.sortLabel(true, VodEpisodeSort.LAST_MODIFIED))
    }

    @Test fun seasonFilterValuesAndLabelsStayParallel() {
        val rows = listOf(row(2, 1), row(1, 1), row(null, 3))
        assertEquals(
            listOf(null, 1, 2, VodEpisodeBrowser.UNSEASONED),
            VodEpisodeTexts.seasonFilterValues(rows)
        )
        assertEquals(
            listOf("كل المواسم", "الموسم 1", "الموسم 2", "دون موسم محدد"),
            VodEpisodeTexts.seasonFilterLabels(true, rows)
        )
        // No unseasoned rows: no unseasoned entry is invented.
        assertEquals(listOf(null, 1), VodEpisodeTexts.seasonFilterValues(listOf(row(1, 1))))
        assertEquals("All seasons", VodEpisodeTexts.seasonFilterLabel(false, null))
    }

    @Test fun summaryAndHeadingsUseArabicCountedForms() {
        assertEquals("موسم واحد • حلقة واحدة • 1 GB", VodEpisodeTexts.summary(true, 1, 1, "1 GB"))
        assertEquals("موسمان • حلقتان • 2 GB", VodEpisodeTexts.summary(true, 2, 2, "2 GB"))
        assertEquals("5 مواسم • 12 حلقة • 3 GB", VodEpisodeTexts.summary(true, 5, 12, "3 GB"))
        assertEquals("1 season • 1 episode • 1 GB", VodEpisodeTexts.summary(false, 1, 1, "1 GB"))
        assertEquals(
            "الموسم 2 • 3 حلقات • ناقص: 4, 5",
            VodEpisodeTexts.seasonHeading(true, 2, 3, listOf(4, 5))
        )
        assertEquals(
            "Episodes without a detected season • 1 episode",
            VodEpisodeTexts.seasonHeading(false, null, 1, emptyList())
        )
    }

    @Test fun counterEmptyAndUnavailableWording() {
        assertEquals("الحلقات: 2 من 9", VodEpisodeTexts.resultCounter(true, 2, 9))
        assertEquals("Showing 2 of 9 episodes", VodEpisodeTexts.resultCounter(false, 2, 9))
        assertEquals("غير متاحة في الفهرس", VodEpisodeTexts.notInIndex(true))
        assertEquals("Clear search & filter", VodEpisodeTexts.clearSearchAndFilter(false))
    }

    @Test fun emptyStateSeparatesNoEpisodesFromNoMatch() {
        assertEquals(VodEpisodeEmptyState.NONE, VodEpisodeTexts.emptyState(9, 2))
        assertEquals(VodEpisodeEmptyState.NO_MATCH, VodEpisodeTexts.emptyState(9, 0))
        assertEquals(VodEpisodeEmptyState.NO_EPISODES, VodEpisodeTexts.emptyState(0, 0))
        assertNull(VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NONE))
        assertEquals(
            VodEpisodeTexts.empty(true),
            VodEpisodeTexts.emptyText(true, VodEpisodeEmptyState.NO_MATCH)
        )
        assertTrue(
            VodEpisodeTexts.emptyText(false, VodEpisodeEmptyState.NO_EPISODES)
                .orEmpty().contains("Scan the library")
        )
        // Only a filtered-out list can be fixed by clearing search/filter.
        assertTrue(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NO_MATCH))
        assertFalse(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NO_EPISODES))
        assertFalse(VodEpisodeTexts.emptyShowsClear(VodEpisodeEmptyState.NONE))
    }

    @Test fun indexNoticeMatchesCurrentWordingInBothStates() {
        assertEquals(
            "بيانات الفهرس محفوظة؛ لم يتم فحص وجود كل حلقة مباشرة.",
            VodEpisodeTexts.indexNotice(true, connected = true)
        )
        assertEquals(
            "Offline; showing the last saved index.",
            VodEpisodeTexts.indexNotice(false, connected = false)
        )
    }
}
