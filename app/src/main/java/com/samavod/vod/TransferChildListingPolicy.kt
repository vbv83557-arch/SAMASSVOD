package com.samavod.vod

import java.util.Locale

/**
 * Duplicate-child guard for one source directory listing (Prompt 13, item 113).
 *
 * A shifting or buggy server listing can return the same child twice (within
 * one page or across pages) while omitting another child, yet still report a
 * total that matches the number of rows received. Copying the duplicate a
 * second time would hit a destination conflict (or, with a confirmed bulk
 * replace, overwrite the first copy), and the omitted child would then be
 * deleted with the source folder on move. A duplicate name therefore means
 * the listing cannot be trusted as a complete picture of the folder: the
 * caller must stop before copying that page and retain the source.
 *
 * Names are compared case-insensitively, matching the destination lookup in
 * CrossAccountTransfer, which already treats "Movie.mkv" and "movie.mkv" as
 * the same destination entry.
 */
internal class TransferChildListingTracker {
    private val seen = mutableSetOf<String>()

    /**
     * Records one page of child names. Returns the first duplicated name
     * (original casing) if the page repeats a name from an earlier page or
     * within itself; in that case nothing from the page is recorded, so a
     * corrected listing can be checked again from the same state. Returns
     * null when the whole page is new.
     */
    fun checkPage(names: List<String>): String? {
        val pageKeys = mutableSetOf<String>()
        for (name in names) {
            val key = name.lowercase(Locale.ROOT)
            if (key in seen || !pageKeys.add(key)) return name
        }
        seen += pageKeys
        return null
    }
}
