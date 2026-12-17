package com.samavod.vod

internal enum class FileManagerLayout { LIST, GRID }

/**
 * Pure consumer of the persisted `file_grid_view` setting outside
 * MainActivity. Mirrors the existing screen exactly: grid is two columns,
 * list is one, and the toggle/settings labels keep their current wording.
 */
internal object FileManagerLayoutPolicy {
    const val GRID_COLUMNS = 2

    fun layout(gridView: Boolean): FileManagerLayout =
        if (gridView) FileManagerLayout.GRID else FileManagerLayout.LIST

    fun columns(gridView: Boolean): Int = if (gridView) GRID_COLUMNS else 1

    /** Rows in display order; a trailing odd grid entry keeps its own row. */
    fun <T> rows(entries: List<T>, gridView: Boolean): List<List<T>> =
        entries.chunked(columns(gridView))

    /** Icon of the layout the toggle switches to, as on the current screen. */
    fun toggleLabel(gridView: Boolean): String = if (gridView) "☷" else "▦"

    /** Settings button naming the current default layout. */
    fun defaultLayoutLabel(gridView: Boolean, arabic: Boolean): String = when {
        gridView && arabic -> "▦  شبكة افتراضية"
        gridView -> "▦  Default grid"
        arabic -> "☷  قائمة افتراضية"
        else -> "☷  Default list"
    }
}
