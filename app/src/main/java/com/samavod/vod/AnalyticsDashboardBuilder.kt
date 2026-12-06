package com.samavod.vod

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AnalyticsFileRecord(
    val account: String,
    val name: String,
    val path: String,
    val size: Long,
    val mime: String,
    val modifiedAtMillis: Long?,
    val isDirectory: Boolean = false
)

data class AnalyticsFilter(
    val account: String? = null,
    val type: String? = null,
    val pathQuery: String = "",
    val modifiedAfterMillis: Long? = null
)

data class AnalyticsBreakdown(
    val key: String,
    val count: Int,
    val bytes: Long
)

data class AnalyticsActivityDay(
    val date: LocalDate,
    val label: String,
    val count: Int
)

data class AnalyticsFilteredSummary(
    val files: Int,
    val folders: Int,
    val totalBytes: Long,
    val byType: List<AnalyticsBreakdown>,
    val bySize: List<AnalyticsBreakdown>,
    val largestFiles: List<AnalyticsFileRecord>,
    val accountCounts: List<Pair<String, Int>>
)

/** Pure filtering and aggregation over already indexed records; it performs no I/O. */
object AnalyticsDashboardBuilder {
    private val typeOrder = listOf("video", "audio", "image", "document", "archive", "other")
    private val sizeBuckets = listOf(
        "under_10_mb" to (0L until 10L * 1024 * 1024),
        "10_to_100_mb" to (10L * 1024 * 1024 until 100L * 1024 * 1024),
        "100_mb_to_1_gb" to (100L * 1024 * 1024 until 1024L * 1024 * 1024),
        "1_gb_plus" to (1024L * 1024 * 1024..Long.MAX_VALUE)
    )

    fun filter(records: List<AnalyticsFileRecord>, filter: AnalyticsFilter): List<AnalyticsFileRecord> {
        val query = filter.pathQuery.trim().lowercase()
        return records.filter { record ->
            val accountMatches = filter.account.isNullOrBlank() || record.account.equals(filter.account, ignoreCase = true)
            val pathMatches = query.isBlank() || record.path.lowercase().contains(query) || record.name.lowercase().contains(query)
            val dateMatches = filter.modifiedAfterMillis == null ||
                (record.modifiedAtMillis != null && record.modifiedAtMillis >= filter.modifiedAfterMillis)
            val typeMatches = filter.type.isNullOrBlank() ||
                if (filter.type == "folder") record.isDirectory
                else !record.isDirectory && fileType(record.mime, record.name) == filter.type
            accountMatches && pathMatches && dateMatches && typeMatches
        }
    }

    fun summarize(records: List<AnalyticsFileRecord>, largestLimit: Int = 10): AnalyticsFilteredSummary {
        val files = records.filterNot { it.isDirectory }
        val typeBreakdown = typeOrder.map { type ->
            val matching = files.filter { fileType(it.mime, it.name) == type }
            AnalyticsBreakdown(type, matching.size, matching.sumOf { it.size.coerceAtLeast(0) })
        }
        val sizeBreakdown = sizeBuckets.map { (key, range) ->
            val matching = files.filter { it.size.coerceAtLeast(0) in range }
            AnalyticsBreakdown(key, matching.size, matching.sumOf { it.size.coerceAtLeast(0) })
        }
        val accounts = files.groupBy { it.account }.map { (account, rows) ->
            account to rows.size
        }.sortedBy { it.first.lowercase() }
        return AnalyticsFilteredSummary(
            files = files.size,
            folders = records.count { it.isDirectory },
            totalBytes = files.sumOf { it.size.coerceAtLeast(0) },
            byType = typeBreakdown,
            bySize = sizeBreakdown,
            largestFiles = files.sortedWith(
                compareByDescending<AnalyticsFileRecord> { it.size }
                    .thenBy { it.account.lowercase() }
                    .thenBy { it.path.lowercase() }
            ).take(largestLimit.coerceAtLeast(0)),
            accountCounts = accounts
        )
    }

    fun fileType(mime: String, name: String): String {
        val normalized = mime.lowercase()
        if (normalized.startsWith("video/")) return "video"
        if (normalized.startsWith("audio/")) return "audio"
        if (normalized.startsWith("image/")) return "image"
        if (normalized.startsWith("text/") || normalized == "application/pdf") return "document"
        return when (name.substringAfterLast('.', "").lowercase()) {
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz" -> "archive"
            else -> "other"
        }
    }

    fun parseModified(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        raw.toLongOrNull()?.let { value ->
            return if (value in 1L..99_999_999_999L) value * 1000 else value
        }
        return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(raw.take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }.getOrNull()
    }

    /** Returns no chart data when there is no recent persisted operation history. */
    fun recentOperationActivity(
        tasks: List<FileOperation>,
        nowMillis: Long = System.currentTimeMillis(),
        days: Int = 7
    ): List<AnalyticsActivityDay> {
        if (tasks.isEmpty() || days <= 0) return emptyList()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val firstDay = today.minusDays((days - 1).toLong())
        val counts = tasks.filter { it.created > 0L }
            .map { Instant.ofEpochMilli(it.created).atZone(zone).toLocalDate() }
            .filter { !it.isBefore(firstDay) && !it.isAfter(today) }
            .groupingBy { it }.eachCount()
        if (counts.isEmpty()) return emptyList()
        val formatter = DateTimeFormatter.ofPattern("EEE")
        return (0 until days).map { offset ->
            val date = firstDay.plusDays(offset.toLong())
            AnalyticsActivityDay(date, date.format(formatter), counts[date] ?: 0)
        }
    }
}
