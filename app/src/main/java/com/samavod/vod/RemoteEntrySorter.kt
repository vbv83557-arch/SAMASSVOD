package com.samavod.vod

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Locale

/** Stable, testable sorting for the remote file listing. Folders are grouped first by default. */
internal object RemoteEntrySorter {
    fun sort(entries: List<RemoteEntry>, sortBy: String, descending: Boolean, foldersFirst: Boolean = true): List<RemoteEntry> {
        val comparator = when (sortBy) {
            "date" -> compareBy<RemoteEntry> { modifiedMillis(it.modified) ?: Long.MIN_VALUE }
            "size" -> compareBy { it.size }
            "type" -> compareBy { it.name.substringAfterLast('.', "").lowercase(Locale.ROOT) }
            else -> compareBy { it.name.lowercase(Locale.ROOT) }
        }.let { if (descending) it.reversed() else it }

        if (!foldersFirst) return entries.sortedWith(comparator)
        return entries.filter { it.isDir }.sortedWith(comparator) +
            entries.filterNot { it.isDir }.sortedWith(comparator)
    }

    internal fun modifiedMillis(value: String): Long? {
        value.toLongOrNull()?.let { return it }
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(value.take(10)).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            }.getOrNull()
    }
}
