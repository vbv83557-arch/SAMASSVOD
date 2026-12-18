package com.samavod.vod

import java.util.Locale

/**
 * Prompt 14 favorites sorting outside MainActivity.
 *
 * The favorites screen cycled three inline modes (name A-Z, name Z-A,
 * type) and could not use the added_at stamp recorded for every favorite:
 * "recently added" — the order users expect after starring something —
 * was unreachable. This keeps the three existing orders byte-for-byte in
 * spirit (same primary keys) and adds [Mode.RECENTLY_ADDED] as the fourth
 * stop in the cycle.
 *
 * Favorites restored from before added_at existed carry 0 = unknown.
 * They sort after every stamped favorite instead of pretending to be the
 * oldest additions, and ties (same stamp, or two unknowns) fall back to
 * the name order so the list never shuffles between renders.
 */
internal object FavoriteSort {

    enum class Mode(val storedValue: String) {
        NAME_ASC("name_asc"),
        NAME_DESC("name_desc"),
        TYPE("type"),
        RECENTLY_ADDED("recently_added");

        companion object {
            /**
             * Stable stored names for whoever persists the choice. Absent,
             * blank or unrecognised values fall back to [NAME_ASC], the
             * favorites screen's current default, instead of failing.
             */
            fun parse(value: String?): Mode =
                values().firstOrNull { it.storedValue == value?.trim()?.lowercase(Locale.ROOT) }
                    ?: NAME_ASC
        }
    }

    /** Next mode in the button cycle; wraps after [Mode.RECENTLY_ADDED]. */
    fun next(mode: Mode): Mode = Mode.values()[(mode.ordinal + 1) % Mode.values().size]

    fun sorted(entries: List<FavoriteEntry>, mode: Mode): List<FavoriteEntry> =
        sorted(entries, mode, Long.MAX_VALUE)

    /**
     * As [sorted], with [nowMillis] bounding [Mode.RECENTLY_ADDED]: a
     * future stamp (clock skew, restored backup) is clipped to now, the
     * same sane-stamp rule the inventory uses, so it cannot pin itself
     * above every genuinely new favorite forever; clipped ties fall back
     * to the name order. A non-positive [nowMillis] means "no bound".
     * Unknown stamps (<= 0) still sort after every stamped favorite.
     */
    fun sorted(entries: List<FavoriteEntry>, mode: Mode, nowMillis: Long): List<FavoriteEntry> =
        when (mode) {
            Mode.NAME_ASC -> entries.sortedWith(nameOrder)
            Mode.NAME_DESC -> entries.sortedWith(nameOrder.reversed())
            Mode.TYPE -> entries.sortedWith(
                compareBy<FavoriteEntry> { it.kind.trim().lowercase(Locale.ROOT) }.then(nameOrder)
            )
            Mode.RECENTLY_ADDED -> entries.sortedWith(
                compareByDescending<FavoriteEntry> { recentKey(it.addedAt, nowMillis) }
                    .then(nameOrder)
            )
        }

    private fun recentKey(addedAt: Long, nowMillis: Long): Long = when {
        addedAt <= 0L -> Long.MIN_VALUE
        nowMillis > 0L -> minOf(addedAt, nowMillis)
        else -> addedAt
    }

    /** Sort-button label in the app's two languages. */
    fun label(mode: Mode, arabic: Boolean): String = when (mode) {
        Mode.NAME_ASC -> if (arabic) "الترتيب: الاسم أ-ي" else "Sort: name A-Z"
        Mode.NAME_DESC -> if (arabic) "الترتيب: الاسم ي-أ" else "Sort: name Z-A"
        Mode.TYPE -> if (arabic) "الترتيب: النوع" else "Sort: type"
        Mode.RECENTLY_ADDED -> if (arabic) "الترتيب: الأحدث إضافة" else "Sort: recently added"
    }

    // Label first (case-insensitive, as before), then path and account so
    // equal labels still order deterministically across accounts.
    private val nameOrder: Comparator<FavoriteEntry> =
        compareBy<FavoriteEntry> { it.label.lowercase(Locale.ROOT) }
            .thenBy { it.path }
            .thenBy { it.account }
}
