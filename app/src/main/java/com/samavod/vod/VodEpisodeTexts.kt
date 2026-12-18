package com.samavod.vod

/**
 * Bilingual wording for the Prompt 9 series-details episode browser
 * (search / sort / season filter), following the [NotificationTexts]
 * pattern. The logic already lives in [VodEpisodeBrowser]; MainActivity
 * only wires views to it and to these strings. Nothing here invents an
 * added date: the time-honesty line matches the movies/series screens.
 */
internal object VodEpisodeTexts {

    fun searchHint(arabic: Boolean) =
        if (arabic) "ابحث برقم الحلقة أو الاسم أو المسار، مثل: حلقة ٢"
        else "Search by episode, name or path, e.g. S01E02"

    fun searchContentDescription(arabic: Boolean) =
        if (arabic) "بحث داخل حلقات هذا المسلسل" else "Search within this series' episodes"

    fun sortTitle(arabic: Boolean) = if (arabic) "ترتيب الحلقات" else "Episode order"

    /** Labels in [VodEpisodeSort] declaration order, for a spinner adapter. */
    fun sortLabels(arabic: Boolean): List<String> =
        VodEpisodeSort.values().map { sortLabel(arabic, it) }

    fun sortLabel(arabic: Boolean, sort: VodEpisodeSort): String = when (sort) {
        VodEpisodeSort.SEASON_EPISODE ->
            if (arabic) "الموسم والحلقة (تصاعدي)" else "Season & episode (ascending)"
        VodEpisodeSort.SEASON_EPISODE_DESC ->
            if (arabic) "الموسم والحلقة (تنازلي)" else "Season & episode (descending)"
        VodEpisodeSort.LAST_MODIFIED -> if (arabic) "آخر تعديل" else "Last modified"
        VodEpisodeSort.SIZE -> if (arabic) "الحجم (الأكبر أولًا)" else "Size (largest first)"
        VodEpisodeSort.NAME -> if (arabic) "الاسم" else "Name"
    }

    fun timeHonesty(arabic: Boolean) =
        if (arabic) "تاريخ الإضافة غير متاح من بيانات OpenList الحالية؛ الفرز الزمني يستخدم تاريخ آخر تعديل."
        else "OpenList does not expose an added date here; time sorting uses the server's last-modified value."

    fun seasonFilterTitle(arabic: Boolean) = if (arabic) "الموسم" else "Season"

    /**
     * Filter label for one spinner position: null = all seasons,
     * [VodEpisodeBrowser.UNSEASONED] = unseasoned only, otherwise a season.
     */
    fun seasonFilterLabel(arabic: Boolean, seasonFilter: Int?): String = when {
        seasonFilter == null -> if (arabic) "كل المواسم" else "All seasons"
        seasonFilter == VodEpisodeBrowser.UNSEASONED ->
            if (arabic) "دون موسم محدد" else "No detected season"
        else -> if (arabic) "الموسم $seasonFilter" else "Season $seasonFilter"
    }

    /**
     * Spinner values in display order, parallel to their labels. A row
     * whose detected season is literally [VodEpisodeBrowser.UNSEASONED]
     * (-1) already contributes that value via seasons(), so the
     * unseasoned entry is appended only when it is not already present:
     * the sentinel never appears twice, and such a row shares the
     * "No detected season" entry with genuinely unseasoned rows.
     */
    fun seasonFilterValues(rows: List<VodEpisodeRow>): List<Int?> {
        val seasons = VodEpisodeBrowser.seasons(rows)
        val unseasoned = if (VodEpisodeBrowser.hasUnseasoned(rows) &&
            VodEpisodeBrowser.UNSEASONED !in seasons
        ) listOf(VodEpisodeBrowser.UNSEASONED) else emptyList()
        return listOf<Int?>(null) + seasons + unseasoned
    }

    fun seasonFilterLabels(arabic: Boolean, rows: List<VodEpisodeRow>): List<String> =
        seasonFilterValues(rows).map { seasonFilterLabel(arabic, it) }

    /** Group heading; a null season is the unseasoned group, never invented. */
    fun seasonHeading(arabic: Boolean, season: Int?, episodeCount: Int, missing: List<Int>): String {
        val title = when {
            season == null ->
                if (arabic) "حلقات دون موسم محدد" else "Episodes without a detected season"
            arabic -> "الموسم $season"
            else -> "Season $season"
        }
        val count = if (arabic) episodesAr(episodeCount)
            else "$episodeCount ${if (episodeCount == 1) "episode" else "episodes"}"
        val missingText = if (missing.isEmpty()) ""
            else if (arabic) " • ناقص: ${missing.joinToString()}"
            else " • Missing: ${missing.joinToString()}"
        return "$title • $count$missingText"
    }

    /** Dialog summary with correct Arabic counted-noun forms. */
    fun summary(arabic: Boolean, seasonCount: Int, episodeCount: Int, readableSize: String): String =
        if (arabic) "${seasonsAr(seasonCount)} • ${episodesAr(episodeCount)} • $readableSize"
        else "$seasonCount ${if (seasonCount == 1) "season" else "seasons"} • " +
            "$episodeCount ${if (episodeCount == 1) "episode" else "episodes"} • $readableSize"

    fun resultCounter(arabic: Boolean, visible: Int, total: Int): String =
        if (arabic) "الحلقات: $visible من $total" else "Showing $visible of $total episodes"

    fun empty(arabic: Boolean) =
        if (arabic) "لا توجد حلقات مطابقة. غيّر البحث أو الفلتر."
        else "No matching episodes. Change the search or filter."

    /**
     * Which empty state the results area is in. A series with no indexed
     * episodes at all must not be told to "change the search or filter" —
     * there is nothing to clear and nothing a filter can reveal; the fix
     * is scanning the library or checking the series folder. Only
     * [VodEpisodeEmptyState.NO_MATCH] offers the clear button.
     */
    fun emptyState(totalCount: Int, visibleCount: Int): VodEpisodeEmptyState = when {
        // A non-positive total wins over a contradictory positive
        // visible count: nothing is indexed, so NONE would be a lie.
        totalCount <= 0 -> VodEpisodeEmptyState.NO_EPISODES
        visibleCount > 0 -> VodEpisodeEmptyState.NONE
        else -> VodEpisodeEmptyState.NO_MATCH
    }

    /** Empty-state wording, or null when episodes are visible. */
    fun emptyText(arabic: Boolean, state: VodEpisodeEmptyState): String? = when (state) {
        VodEpisodeEmptyState.NONE -> null
        VodEpisodeEmptyState.NO_MATCH -> empty(arabic)
        VodEpisodeEmptyState.NO_EPISODES ->
            if (arabic) "لا حلقات مسجلة لهذا المسلسل في الفهرس بعد. افحص المكتبة أو تحقق من مجلد المسلسل."
            else "No episodes for this series are in the index yet. Scan the library or check the series folder."
    }

    fun emptyShowsClear(state: VodEpisodeEmptyState): Boolean =
        state == VodEpisodeEmptyState.NO_MATCH

    /**
     * Index-honesty line under the summary, wording identical to the one
     * showSeriesDetails hardcodes today, so wiring it changes no text.
     */
    fun indexNotice(arabic: Boolean, connected: Boolean): String = when {
        connected && arabic -> "بيانات الفهرس محفوظة؛ لم يتم فحص وجود كل حلقة مباشرة."
        connected -> "Saved index records; individual episode existence has not been live-checked."
        arabic -> "غير متصل؛ يعرض التطبيق آخر فهرس محفوظ."
        else -> "Offline; showing the last saved index."
    }

    fun clearSearchAndFilter(arabic: Boolean) =
        if (arabic) "مسح البحث والفلتر" else "Clear search & filter"

    fun notInIndex(arabic: Boolean) =
        if (arabic) "غير متاحة في الفهرس" else "Not in the index"

    /**
     * Arabic counted-noun forms: singular, dual, 3–10 plural, 11+
     * accusative. A negative count is treated as 0, never as the 11+
     * form.
     */
    private fun seasonsAr(rawCount: Int): String {
        val count = rawCount.coerceAtLeast(0)
        return when {
            count == 0 -> "0 موسم"
            count == 1 -> "موسم واحد"
            count == 2 -> "موسمان"
            count in 3..10 -> "$count مواسم"
            else -> "$count موسمًا"
        }
    }

    private fun episodesAr(rawCount: Int): String {
        val count = rawCount.coerceAtLeast(0)
        return when {
            count == 0 -> "0 حلقة"
            count == 1 -> "حلقة واحدة"
            count == 2 -> "حلقتان"
            count in 3..10 -> "$count حلقات"
            else -> "$count حلقة"
        }
    }
}

/** Empty state of the series-details results area; see [VodEpisodeTexts.emptyState]. */
internal enum class VodEpisodeEmptyState { NONE, NO_EPISODES, NO_MATCH }
