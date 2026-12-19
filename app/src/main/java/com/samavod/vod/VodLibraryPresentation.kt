package com.samavod.vod

import java.util.Locale

enum class VodLibrarySort {
    NAME,
    LAST_MODIFIED,
    SIZE,
    RECENTLY_ADDED
}

data class VodSeriesCard(
    val report: SeriesReport,
    val episodes: List<FileItem>,
    val seasonCount: Int,
    val episodeCount: Int,
    val totalBytes: Long,
    val latestModifiedMillis: Long?,
    val latestAddedAtMillis: Long? = null
)

/**
 * Presentation helpers for the VOD library. All values are derived from indexed
 * OpenList/local file records; no synthetic movie metadata or posters are created.
 */
object VodLibraryPresentation {
    private val yearPattern = Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
    private val qualityPattern = Regex("(?i)(2160p|1080p|720p|576p|480p|4k|8k)")
    private val separatorPattern = Regex("[._]+")
    private val whitespacePattern = Regex("\\s+")

    /** Sort keys are computed once per row, never inside a comparator. */
    private class MovieRow(
        val item: FileItem,
        val titleLower: String,
        val modifiedMillis: Long,
        val size: Long,
        val addedAtMillis: Long
    )

    private class SeriesRow(
        val card: VodSeriesCard,
        val titleLower: String
    )

    fun movies(
        items: List<FileItem>,
        query: String,
        sort: VodLibrarySort,
        addedAtByPath: Map<String, Long> = emptyMap()
    ): List<FileItem> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        // The previous comparator recomputed title(name) — four regex replacements —
        // and its lowercase form for every comparison, so sorting a large library
        // repeated that work O(n log n) times. Each surviving row now carries its
        // keys, computed exactly once; tie-breakers and stable order are unchanged.
        val rows = ArrayList<MovieRow>(items.size)
        for (item in items) {
            if (item.isDirectory) continue
            if (normalized.isNotBlank() &&
                !item.name.lowercase(Locale.ROOT).contains(normalized) &&
                !item.path.lowercase(Locale.ROOT).contains(normalized)
            ) continue
            rows += MovieRow(
                item = item,
                titleLower = title(item.name).lowercase(Locale.ROOT),
                modifiedMillis = if (sort == VodLibrarySort.LAST_MODIFIED) {
                    modifiedMillis(item.modified) ?: Long.MIN_VALUE
                } else Long.MIN_VALUE,
                size = item.size.coerceAtLeast(0L),
                addedAtMillis = addedAtByPath[RemoteInventoryPolicy.canonicalPath(item.path)]
                    ?.takeIf { it > 0L } ?: Long.MIN_VALUE
            )
        }
        val sorted = when (sort) {
            VodLibrarySort.NAME -> rows.sortedWith(
                compareBy<MovieRow> { it.titleLower }.thenBy { it.item.path }
            )
            VodLibrarySort.LAST_MODIFIED -> rows.sortedWith(
                compareByDescending<MovieRow> { it.modifiedMillis }.thenBy { it.titleLower }
            )
            VodLibrarySort.SIZE -> rows.sortedWith(
                compareByDescending<MovieRow> { it.size }.thenBy { it.titleLower }
            )
            // Item 79: first-seen stamp from the saved remote inventory;
            // unknown (0/absent) sorts after every stamped movie.
            VodLibrarySort.RECENTLY_ADDED -> rows.sortedWith(
                compareByDescending<MovieRow> { it.addedAtMillis }.thenBy { it.titleLower }
            )
        }
        return sorted.map { it.item }
    }

    fun series(
        reports: List<SeriesReport>,
        videos: List<FileItem>,
        query: String,
        sort: VodLibrarySort,
        addedAtByPath: Map<String, Long> = emptyMap()
    ): List<VodSeriesCard> {
        // Episode identity is the canonical path: a reference recorded as
        // "//Show//Season 1//x.mkv" still matches the indexed file spelled
        // "/Show/Season 1/x.mkv", and twin references count once.
        // Last record wins for a repeated canonical path, as associateBy did.
        val byPath = HashMap<String, FileItem>(videos.size)
        for (video in videos) {
            if (!video.isDirectory) {
                byPath[RemoteInventoryPolicy.canonicalPath(video.path)] = video
            }
        }
        val normalized = query.trim().lowercase(Locale.ROOT)
        val rows = ArrayList<SeriesRow>(reports.size)
        for (report in reports) {
            // One walk over the season references: distinct paths in first-seen
            // order, episode lookup, byte total and latest modified together,
            // instead of flatten/distinct/map/sum/max passes with intermediate lists.
            val seenPaths = HashSet<String>()
            val episodeFiles = mutableListOf<FileItem>()
            var episodeCount = 0
            var totalBytes = 0L
            var latestModifiedMillis: Long? = null
            var latestAddedAtMillis: Long? = null
            fun visit(ref: EpisodeRef) {
                if (!seenPaths.add(RemoteInventoryPolicy.canonicalPath(ref.path))) return
                episodeCount++
                val file = byPath[RemoteInventoryPolicy.canonicalPath(ref.path)] ?: return
                episodeFiles += file
                totalBytes = saturatingAdd(totalBytes, file.size.coerceAtLeast(0L))
                val modified = modifiedMillis(file.modified)
                if (modified != null && (latestModifiedMillis == null || modified > latestModifiedMillis!!)) {
                    latestModifiedMillis = modified
                }
                val addedAt = addedAtByPath[RemoteInventoryPolicy.canonicalPath(file.path)]
                    ?.takeIf { it > 0L }
                if (addedAt != null && (latestAddedAtMillis == null || addedAt > latestAddedAtMillis!!)) {
                    latestAddedAtMillis = addedAt
                }
            }
            for (seasonRefs in report.seasons.values) {
                for (ref in seasonRefs) visit(ref)
            }
            for (ref in report.unseasoned) visit(ref)
            val titleLower = report.title.lowercase(Locale.ROOT)
            val matches = normalized.isBlank() ||
                titleLower.contains(normalized) ||
                episodeFiles.any {
                    it.name.lowercase(Locale.ROOT).contains(normalized) ||
                        it.path.lowercase(Locale.ROOT).contains(normalized)
                }
            if (!matches) continue
            rows += SeriesRow(
                card = VodSeriesCard(
                    report = report,
                    episodes = episodeFiles,
                    seasonCount = report.seasons.size,
                    episodeCount = episodeCount,
                    totalBytes = totalBytes,
                    latestModifiedMillis = latestModifiedMillis,
                    latestAddedAtMillis = latestAddedAtMillis
                ),
                titleLower = titleLower
            )
        }
        val sorted = when (sort) {
            VodLibrarySort.NAME -> rows.sortedBy { it.titleLower }
            VodLibrarySort.LAST_MODIFIED -> rows.sortedWith(
                compareByDescending<SeriesRow> { it.card.latestModifiedMillis ?: Long.MIN_VALUE }
                    .thenBy { it.titleLower }
            )
            VodLibrarySort.SIZE -> rows.sortedWith(
                compareByDescending<SeriesRow> { it.card.totalBytes }.thenBy { it.titleLower }
            )
            VodLibrarySort.RECENTLY_ADDED -> rows.sortedWith(
                compareByDescending<SeriesRow> {
                    it.card.latestAddedAtMillis ?: Long.MIN_VALUE
                }.thenBy { it.titleLower }
            )
        }
        return sorted.map { it.card }
    }

    fun title(fileName: String): String =
        fileName.substringBeforeLast('.', fileName)
            .replace(yearPattern, " ")
            .replace(qualityPattern, " ")
            .replace(separatorPattern, " ")
            .replace(whitespacePattern, " ")
            .trim()

    fun year(fileName: String): Int? =
        yearPattern.find(fileName)?.value?.toIntOrNull()?.takeIf { it in 1888..2100 }

    fun quality(fileName: String): String? = qualityPattern.find(fileName)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)

    fun format(fileName: String): String =
        fileName.substringAfterLast('.', "").uppercase(Locale.ROOT).ifBlank { "—" }

    fun modifiedMillis(raw: String?): Long? = AnalyticsDashboardBuilder.parseModified(raw)

    // Byte totals saturate at Long.MAX_VALUE instead of wrapping
    // negative on overflow, like the analytics totals; both operands
    // are non-negative here (sizes are floored at 0 before summing).
    private fun saturatingAdd(total: Long, bytes: Long): Long =
        if (total > Long.MAX_VALUE - bytes) Long.MAX_VALUE else total + bytes
}
