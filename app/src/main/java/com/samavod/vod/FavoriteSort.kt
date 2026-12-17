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

    enum class Mode { NAME_ASC, NAME_DESC, TYPE, RECENTLY_ADDED }

    /** Next mode in the button cycle; wraps after [Mode.RECENTLY_ADDED]. */
    fun next(mode: Mode): Mode = Mode.values()[(mode.ordinal + 1) % Mode.values().size]

    fun sorted(entries: List<FavoriteEntry>, mode: Mode): List<FavoriteEntry> = when (mode) {
        Mode.NAME_ASC -> entries.sortedWith(nameOrder)
        Mode.NAME_DESC -> entries.sortedWith(nameOrder.reversed())
        Mode.TYPE -> entries.sortedWith(compareBy<FavoriteEntry> { it.kind }.then(nameOrder))
        Mode.RECENTLY_ADDED -> entries.sortedWith(
            compareByDescending<FavoriteEntry> { if (it.addedAt > 0) it.addedAt else Long.MIN_VALUE }
                .then(nameOrder)
        )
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
