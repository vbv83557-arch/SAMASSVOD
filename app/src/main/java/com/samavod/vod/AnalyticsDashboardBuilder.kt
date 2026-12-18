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

    // Largest-files ranking, identical to the old full sort: raw size
    // descending, then account/path lowercase, then original position
    // (the old sortedWith was stable, so equal keys kept input order).
    private class Ranked(
        val record: AnalyticsFileRecord,
        val index: Int,
        val accountLower: String,
        val pathLower: String
    )

    private val rankComparator = compareByDescending<Ranked> { it.record.size }
        .thenBy { it.accountLower }
        .thenBy { it.pathLower }
        .thenBy { it.index }

    private val sizeBuckets = listOf(
        "under_10_mb" to (0L until 10L * 1024 * 1024),
        "10_to_100_mb" to (10L * 1024 * 1024 until 100L * 1024 * 1024),
        "100_mb_to_1_gb" to (100L * 1024 * 1024 until 1024L * 1024 * 1024),
        "1_gb_plus" to (1024L * 1024 * 1024..Long.MAX_VALUE)
    )

    fun filter(records: List<AnalyticsFileRecord>, filter: AnalyticsFilter): List<AnalyticsFileRecord> {
        // Filter fields are hoisted once, and the checks run cheapest
        // first with short-circuiting: the old version evaluated all
        // four predicates for every record, so path/name lowercase
        // copies and fileType classification were paid even for
        // records already rejected by account or date. The predicates
        // themselves are unchanged, so the result is identical.
        val query = filter.pathQuery.trim().lowercase()
        val account = filter.account?.takeUnless { it.isBlank() }
        // Type spellings are normalised (trimmed, lowercased) before
        // matching, so "VIDEO" and " video " match what "video"
        // matches; a type blank after trimming stays ignored.
        val type = filter.type?.trim()?.lowercase()?.takeUnless { it.isBlank() }
        val modifiedAfter = filter.modifiedAfterMillis
        return records.filter { record ->
            (account == null || accountKey(record.account) == accountKey(account)) &&
                (modifiedAfter == null ||
                    (record.modifiedAtMillis != null && record.modifiedAtMillis >= modifiedAfter)) &&
                (type == null ||
                    if (type == "folder") record.isDirectory
                    else !record.isDirectory && fileType(record.mime, record.name) == type) &&
                (query.isBlank() || record.path.lowercase().contains(query) ||
                    record.name.lowercase().contains(query))
        }
    }

    fun summarize(records: List<AnalyticsFileRecord>, largestLimit: Int = 10): AnalyticsFilteredSummary {
        // Single pass over the records: the old version filtered the whole
        // list once per type (6) and once per size bucket (4), classified
        // every file 6 times, and fully sorted it to keep largestLimit
        // rows. Output values and orderings are unchanged.
        val limit = largestLimit.coerceAtLeast(0)
        var files = 0
        var folders = 0
        var totalBytes = 0L
        val typeCounts = IntArray(typeOrder.size)
        val typeBytes = LongArray(typeOrder.size)
        val bucketCounts = IntArray(sizeBuckets.size)
        val bucketBytes = LongArray(sizeBuckets.size)
        val accountCounts = LinkedHashMap<String, Int>()
        val accountNames = HashMap<String, String>()
        // Bounded worst-first heap of the current largest files.
        val largest = java.util.PriorityQueue<Ranked>(
            maxOf(1, limit), rankComparator.reversed()
        )
        records.forEachIndexed { index, record ->
            if (record.isDirectory) {
                folders++
                return@forEachIndexed
            }
            files++
            val bytes = record.size.coerceAtLeast(0)
            totalBytes = saturatingAdd(totalBytes, bytes)
            val typeIndex = typeOrder.indexOf(fileType(record.mime, record.name))
            typeCounts[typeIndex]++
            typeBytes[typeIndex] = saturatingAdd(typeBytes[typeIndex], bytes)
            val bucketIndex = when {
                bytes < 10L * 1024 * 1024 -> 0
                bytes < 100L * 1024 * 1024 -> 1
                bytes < 1024L * 1024 * 1024 -> 2
                else -> 3
            }
            bucketCounts[bucketIndex]++
            bucketBytes[bucketIndex] = saturatingAdd(bucketBytes[bucketIndex], bytes)
            val accountKey = accountKey(record.account)
            accountCounts[accountKey] = (accountCounts[accountKey] ?: 0) + 1
            accountNames.putIfAbsent(accountKey, record.account.trim())
            if (limit > 0) {
                val worst = largest.peek()
                // Size is the primary rank key: a strictly smaller file
                // can never enter a full heap, skip its lowercase keys.
                if (largest.size < limit || worst == null || record.size >= worst.record.size) {
                    val candidate = Ranked(
                        record, index, record.account.lowercase(), record.path.lowercase()
                    )
                    if (largest.size < limit) {
                        largest.offer(candidate)
                    } else if (worst != null && rankComparator.compare(candidate, worst) < 0) {
                        largest.poll()
                        largest.offer(candidate)
                    }
                }
            }
        }
        return AnalyticsFilteredSummary(
            files = files,
            folders = folders,
            totalBytes = totalBytes,
            byType = typeOrder.mapIndexed { i, type ->
                AnalyticsBreakdown(type, typeCounts[i], typeBytes[i])
            },
            bySize = sizeBuckets.mapIndexed { i, (key, _) ->
                AnalyticsBreakdown(key, bucketCounts[i], bucketBytes[i])
            },
            largestFiles = largest.sortedWith(rankComparator).map { it.record },
            accountCounts = accountCounts.entries
                .map { (accountNames[it.key] ?: it.key) to it.value }
                .sortedBy { it.first.lowercase() }
        )
    }

    // Byte totals saturate at Long.MAX_VALUE instead of wrapping
    // negative on overflow; both operands are non-negative here
    // (sizes are floored at 0 before summing).
    private fun saturatingAdd(total: Long, bytes: Long): Long =
        if (total > Long.MAX_VALUE - bytes) Long.MAX_VALUE else total + bytes

    private fun accountKey(account: String): String = account.trim().lowercase()

    fun fileType(mime: String, name: String): String {
        val normalized = AnalyticsSnapshotBuilder.mimeSpelling(mime)
        if (normalized.startsWith("video/")) return "video"
        if (normalized.startsWith("audio/")) return "audio"
        if (normalized.startsWith("image/")) return "image"
        if (normalized.startsWith("text/") || normalized == "application/pdf") return "document"
        return when (name.trim().substringAfterLast('.', "").trim().lowercase()) {
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz" -> "archive"
            else -> "other"
        }
    }

    fun parseModified(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        raw.toLongOrNull()?.let { value ->
            return if (value in 1L..99_999_999_999L) value * 1000 else value
        }
        // Common OpenList shape parsed arithmetically; anything it does not
        // prove valid falls through to the original parse attempts below.
        StrictIsoModified.parseMillisOrNull(raw)?.let { return it }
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
        // One pass with day-start boundaries instead of three passes
        // building an Instant/ZonedDateTime/LocalDate per task: a task
        // belongs to day i exactly when its timestamp lies in
        // [startOf(firstDay+i), startOf(firstDay+i+1)), which also
        // holds across DST transitions because each boundary is the
        // real local start of that date. The EEE formatter stays
        // per-call so a runtime locale change is still honoured.
        val dayStarts = LongArray(days + 1) { offset ->
            firstDay.plusDays(offset.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val counts = IntArray(days)
        var counted = 0
        for (task in tasks) {
            val created = task.created
            if (created <= 0L || created < dayStarts[0] || created >= dayStarts[days]) continue
            var offset = days - 1
            while (created < dayStarts[offset]) offset--
            counts[offset]++
            counted++
        }
        if (counted == 0) return emptyList()
        val formatter = DateTimeFormatter.ofPattern("EEE")
        return (0 until days).map { offset ->
            val date = firstDay.plusDays(offset.toLong())
            AnalyticsActivityDay(date, date.format(formatter), counts[offset])
        }
    }
}
