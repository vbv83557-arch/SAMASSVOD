package com.samavod.vod

import java.util.Locale

enum class VodLibrarySort {
    NAME,
    LAST_MODIFIED,
    SIZE
}

data class VodSeriesCard(
    val report: SeriesReport,
    val episodes: List<FileItem>,
    val seasonCount: Int,
    val episodeCount: Int,
    val totalBytes: Long,
    val latestModifiedMillis: Long?
)

/**
 * Presentation helpers for the VOD library. All values are derived from indexed
 * OpenList/local file records; no synthetic movie metadata or posters are created.
 */
object VodLibraryPresentation {
    private val yearPattern = Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
    private val qualityPattern = Regex("(?i)(2160p|1080p|720p|576p|480p|4k|8k)")

    fun movies(items: List<FileItem>, query: String, sort: VodLibrarySort): List<FileItem> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        val filtered = items.filter { item ->
            !item.isDirectory && (
                normalized.isBlank() ||
                    item.name.lowercase(Locale.ROOT).contains(normalized) ||
                    item.path.lowercase(Locale.ROOT).contains(normalized)
                )
        }
        return when (sort) {
            VodLibrarySort.NAME -> filtered.sortedWith(compareBy<FileItem> { title(it.name).lowercase(Locale.ROOT) }.thenBy { it.path })
            VodLibrarySort.LAST_MODIFIED -> filtered.sortedWith(
                compareByDescending<FileItem> { modifiedMillis(it.modified) ?: Long.MIN_VALUE }
                    .thenBy { title(it.name).lowercase(Locale.ROOT) }
            )
            VodLibrarySort.SIZE -> filtered.sortedWith(
                compareByDescending<FileItem> { it.size.coerceAtLeast(0L) }
                    .thenBy { title(it.name).lowercase(Locale.ROOT) }
            )
        }
    }

    fun series(
        reports: List<SeriesReport>,
        videos: List<FileItem>,
        query: String,
        sort: VodLibrarySort
    ): List<VodSeriesCard> {
        val byPath = videos.filterNot { it.isDirectory }.associateBy { it.path }
        val normalized = query.trim().lowercase(Locale.ROOT)
        val cards = reports.map { report ->
            val refs = (report.seasons.values.flatten() + report.unseasoned).distinctBy { it.path }
            val episodeFiles = refs.mapNotNull { byPath[it.path] }
            VodSeriesCard(
                report = report,
                episodes = episodeFiles,
                seasonCount = report.seasons.size,
                episodeCount = refs.size,
                totalBytes = episodeFiles.sumOf { it.size.coerceAtLeast(0L) },
                latestModifiedMillis = episodeFiles.mapNotNull { modifiedMillis(it.modified) }.maxOrNull()
            )
        }.filter { card ->
            normalized.isBlank() ||
                card.report.title.lowercase(Locale.ROOT).contains(normalized) ||
                card.episodes.any { it.name.lowercase(Locale.ROOT).contains(normalized) || it.path.lowercase(Locale.ROOT).contains(normalized) }
        }
        return when (sort) {
            VodLibrarySort.NAME -> cards.sortedBy { it.report.title.lowercase(Locale.ROOT) }
            VodLibrarySort.LAST_MODIFIED -> cards.sortedWith(
                compareByDescending<VodSeriesCard> { it.latestModifiedMillis ?: Long.MIN_VALUE }
                    .thenBy { it.report.title.lowercase(Locale.ROOT) }
            )
            VodLibrarySort.SIZE -> cards.sortedWith(
                compareByDescending<VodSeriesCard> { it.totalBytes }
                    .thenBy { it.report.title.lowercase(Locale.ROOT) }
            )
        }
    }

    fun title(fileName: String): String =
        fileName.substringBeforeLast('.', fileName)
            .replace(yearPattern, " ")
            .replace(qualityPattern, " ")
            .replace(Regex("[._]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun year(fileName: String): Int? =
        yearPattern.find(fileName)?.value?.toIntOrNull()?.takeIf { it in 1888..2100 }

    fun quality(fileName: String): String? = qualityPattern.find(fileName)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)

    fun format(fileName: String): String =
        fileName.substringAfterLast('.', "").uppercase(Locale.ROOT).ifBlank { "—" }

    fun modifiedMillis(raw: String?): Long? = AnalyticsDashboardBuilder.parseModified(raw)
}
