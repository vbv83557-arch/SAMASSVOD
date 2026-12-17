package com.samavod.vod

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Locale

/**
 * Stable, testable sorting for the remote file listing. Folders are
 * grouped first by default.
 *
 * Sort keys trim before comparing, the same identity the rest of the
 * listing now uses: a server entry spelled " movie.mkv " sorted ahead
 * of every letter by its leading space, its type key was "mkv " (after
 * every clean "mkv"), and a padded modified value (" 2026-…Z " or a
 * padded epoch) failed every parse and sorted as the oldest entry
 * instead of by its real date. Trimming only the keys leaves the
 * entries themselves untouched.
 */
internal object RemoteEntrySorter {
    fun sort(entries: List<RemoteEntry>, sortBy: String, descending: Boolean, foldersFirst: Boolean = true): List<RemoteEntry> {
        // Each key is computed once per entry, not once per comparison.
        // Unknown dates stay last in both directions, and a deterministic
        // tie-break (trimmed name, then path) does not flip with direction.
        val direction = if (descending) -1 else 1
        fun compareKeys(first: RemoteEntry, second: RemoteEntry): Int {
            val primary = when (sortBy) {
                "date" -> {
                    val firstMillis = modifiedMillis(first.modified)
                    val secondMillis = modifiedMillis(second.modified)
                    when {
                        firstMillis == null && secondMillis == null -> 0
                        firstMillis == null -> 1
                        secondMillis == null -> -1
                        else -> direction * firstMillis.compareTo(secondMillis)
                    }
                }
                "size" -> direction * first.size.compareTo(second.size)
                "type" -> direction * first.name.trim().substringAfterLast('.', "").lowercase(Locale.ROOT)
                    .compareTo(second.name.trim().substringAfterLast('.', "").lowercase(Locale.ROOT))
                else -> direction * first.name.trim().lowercase(Locale.ROOT)
                    .compareTo(second.name.trim().lowercase(Locale.ROOT))
            }
            if (primary != 0) return primary
            val byName = first.name.trim().lowercase(Locale.ROOT)
                .compareTo(second.name.trim().lowercase(Locale.ROOT))
            if (byName != 0) return byName
            return first.path.trim().lowercase(Locale.ROOT)
                .compareTo(second.path.trim().lowercase(Locale.ROOT))
        }
        val comparator = Comparator<RemoteEntry> { first, second -> compareKeys(first, second) }
        if (!foldersFirst) return entries.sortedWith(comparator)
        val folders = ArrayList<RemoteEntry>()
        val files = ArrayList<RemoteEntry>()
        for (entry in entries) {
            if (entry.isDir) folders += entry else files += entry
        }
        return folders.sortedWith(comparator) + files.sortedWith(comparator)
    }


    internal fun modifiedMillis(value: String): Long? {
        val trimmed = value.trim()
        trimmed.toLongOrNull()?.let { return it }
        // Common OpenList shape parsed arithmetically per listed entry when
        // sorting by date; anything else falls through to the parsers below.
        StrictIsoModified.parseMillisOrNull(trimmed)?.let { return it }
        return runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(trimmed.take(10)).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            }.getOrNull()
    }
}
