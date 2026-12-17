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
    fun sort(entries: List<RemoteEntry>, sortBy: String, descending: Boolean, foldersFirst: Boolean = true): List<RemoteEntry> =
        when (sortBy) {
            // Each key is computed once per entry, not once per comparison:
            // date keys parse a timestamp and name/type keys lowercase.
            // Padded name spellings sort by their trimmed identity.
            "date" -> sortByKey(entries, descending, foldersFirst) {
                modifiedMillis(it.modified) ?: Long.MIN_VALUE
            }
            "size" -> sortByKey(entries, descending, foldersFirst) { it.size }
            "type" -> sortByKey(entries, descending, foldersFirst) {
                it.name.trim().substringAfterLast('.', "").lowercase(Locale.ROOT)
            }
            else -> sortByKey(entries, descending, foldersFirst) {
                it.name.trim().lowercase(Locale.ROOT)
            }
        }

    /**
     * Decorate-sort-undecorate with the exact ordering of the previous
     * comparator form: descending reverses the comparator (equal keys keep
     * their input order, the sort is stable), and foldersFirst partitions
     * in one pass preserving input order inside each group before sorting.
     */
    private fun <K : Comparable<K>> sortByKey(
        entries: List<RemoteEntry>,
        descending: Boolean,
        foldersFirst: Boolean,
        key: (RemoteEntry) -> K
    ): List<RemoteEntry> {
        val comparator = compareBy<Pair<RemoteEntry, K>> { it.second }
            .let { if (descending) it.reversed() else it }
        val decorated = entries.map { it to key(it) }
        if (!foldersFirst) return decorated.sortedWith(comparator).map { it.first }
        val folders = ArrayList<Pair<RemoteEntry, K>>()
        val files = ArrayList<Pair<RemoteEntry, K>>()
        for (item in decorated) {
            if (item.first.isDir) folders += item else files += item
        }
        return folders.sortedWith(comparator).map { it.first } +
            files.sortedWith(comparator).map { it.first }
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
