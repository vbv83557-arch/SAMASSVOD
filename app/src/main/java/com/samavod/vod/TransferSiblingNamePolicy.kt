package com.samavod.vod

import java.util.Locale

/**
 * Tracks sibling names inside one copied directory. A case-sensitive source
 * may hold both `Movie.mkv` and `movie.mkv`; copying both into one target
 * folder would make the second look like a conflict against the first copy,
 * so a confirmed bulk REPLACE could silently overwrite the first sibling and
 * a move would then delete both originals. Distinct names that differ only
 * by case are therefore reported as a collision before the later sibling is
 * copied. An exact duplicate is not a case collision: it stays with the
 * existing duplicate-listing/conflict handling.
 */
internal class TransferSiblingNamePolicy {
    private val firstByLowercase = mutableMapOf<String, String>()

    /** Returns the earlier sibling [name] collides with, or null if safe. */
    fun register(name: String): String? {
        val key = name.lowercase(Locale.ROOT)
        val first = firstByLowercase[key]
        if (first == null) {
            firstByLowercase[key] = name
            return null
        }
        return if (first != name && first.equals(name, ignoreCase = true)) first else null
    }
}
