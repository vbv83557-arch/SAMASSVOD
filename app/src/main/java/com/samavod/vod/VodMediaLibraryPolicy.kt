package com.samavod.vod

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/**
 * Pure, UI-independent policies completing the Prompt 9 media-library layer.
 *
 * Scope and honesty rules:
 * - Episode search/sort inside one series operates only on the already
 *   indexed [SeriesReport]/[FileItem] records. It performs no network or
 *   database access and invents no metadata.
 * - There is no `addedAt` value in [FileItem], [RemoteEntry], or the saved
 *   inventory. Time ordering therefore uses the server/file `modified`
 *   value only; see [VodTimeSortBasis]. Nothing here fabricates an
 *   added date from scan time, file order, or any other proxy.
 * - Thumbnails are only *selected/validated* here. Actually loading and
 *   rendering an image (and any placeholder artwork) is UI work that lives
 *   in MainActivity and is intentionally not touched by this slice.
 */

/** The only truthful time basis available for library ordering today. */
enum class VodTimeSortBasis {
    /** Sort by last-modified; an added-at date is not exposed by the data. */
    LAST_MODIFIED_ONLY
}

enum class VodEpisodeSort {
    /** Season ascending, then episode ascending; unseasoned episodes last. */
    SEASON_EPISODE,

    /** Season descending, then episode descending; unseasoned episodes last. */
    SEASON_EPISODE_DESC,

    /** Newest `modified` first; missing/unparseable dates last. */
    LAST_MODIFIED,

    /** Largest file first; rows without an indexed file last. */
    SIZE,

    /** File/episode name, case-insensitive. */
    NAME
}

/**
 * One episode row inside a series detail view. [file] is null when the
 * scanner recorded the episode reference but no matching indexed file is
 * present in the supplied episode list (the UI must show it as unavailable
 * rather than offering playback).
 */
data class VodEpisodeRow(
    val ref: EpisodeRef,
    val file: FileItem?
) {
    val season: Int? get() = ref.season
    val episode: Int get() = ref.episode
    val isPlayableCandidate: Boolean get() = file != null && !file.isDirectory
}

/** Episodes of one season (null season = detected episode, unknown season). */
data class VodEpisodeSeasonGroup(
    val season: Int?,
    val rows: List<VodEpisodeRow>
)

object VodEpisodeBrowser {

    /**
     * Builds episode rows for [card], de-duplicated by path. Seasoned
     * episodes come from the report's season map; unseasoned ones keep a
     * null season instead of being assigned an invented season number.
     */
    fun rows(card: VodSeriesCard): List<VodEpisodeRow> =
        rows(card.report, card.episodes)

    fun rows(report: SeriesReport, episodes: List<FileItem>): List<VodEpisodeRow> {
        // Same canonical-path identity as the series card: twin-spelled
        // references collapse and still find their indexed file instead of
        // showing as unavailable.
        val byPath = episodes.filterNot { it.isDirectory }
            .associateBy { RemoteInventoryPolicy.canonicalPath(it.path) }
        val refs = (report.seasons.values.flatten() + report.unseasoned)
            .distinctBy { RemoteInventoryPolicy.canonicalPath(it.path) }
        return refs.map { ref ->
            VodEpisodeRow(ref, byPath[RemoteInventoryPolicy.canonicalPath(ref.path)])
        }
    }

    /**
     * Filters and sorts episode rows for a series detail screen.
     *
     * Search is Arabic/English tolerant:
     * - case-insensitive, Arabic diacritics/tatweel ignored, ة/ه, ي/ى and
     *   أ/إ/آ/ا folded, Arabic-Indic digits (٠١٢٣ and ۰۱۲۳) read as 0123;
     * - every whitespace-separated token must match (AND semantics);
     * - `S01E02`, `s1e2`, `season 1 episode 2`, `الموسم 1 الحلقة 2`, and
     *   `حلقة 2` / `episode 2` match by season/episode number;
     * - otherwise tokens match the episode name, file name, or path.
     *
     * [seasonFilter] null means all seasons; use [UNSEASONED] to show only
     * episodes without a detected season.
     */
    fun browse(
        rows: List<VodEpisodeRow>,
        query: String = "",
        sort: VodEpisodeSort = VodEpisodeSort.SEASON_EPISODE,
        seasonFilter: Int? = null
    ): List<VodEpisodeRow> {
        // Normalize/parse/tokenize the query once for the whole list instead
        // of once per row; the per-row haystack work is unchanged.
        val prepared = PreparedQuery(query)
        val filtered = rows.filter { row ->
            (seasonFilter == null ||
                (if (seasonFilter == UNSEASONED) row.season == null else row.season == seasonFilter)) &&
                matches(row, prepared)
        }
        return sort(filtered, sort)
    }

    /** Convenience overload starting from a series card. */
    fun browse(
        card: VodSeriesCard,
        query: String = "",
        sort: VodEpisodeSort = VodEpisodeSort.SEASON_EPISODE,
        seasonFilter: Int? = null
    ): List<VodEpisodeRow> = browse(rows(card), query, sort, seasonFilter)

    /**
     * Groups already-browsed rows by season for sectioned rendering.
     * Groups are ordered by season ascending with the unseasoned group
     * last; row order inside each group is preserved from the input, so a
     * caller-chosen sort (e.g. size) is not silently undone.
     */
    fun groupBySeason(rows: List<VodEpisodeRow>): List<VodEpisodeSeasonGroup> =
        rows.groupBy { it.season }
            .entries
            .sortedWith(compareBy<Map.Entry<Int?, List<VodEpisodeRow>>> { it.key == null }
                .thenBy { it.key ?: Int.MAX_VALUE })
            .map { (season, groupRows) -> VodEpisodeSeasonGroup(season, groupRows) }

    /** Distinct detected seasons, ascending; empty when none were detected. */
    fun seasons(rows: List<VodEpisodeRow>): List<Int> =
        rows.mapNotNull { it.season }.distinct().sorted()

    fun hasUnseasoned(rows: List<VodEpisodeRow>): Boolean = rows.any { it.season == null }

    fun sort(rows: List<VodEpisodeRow>, sort: VodEpisodeSort): List<VodEpisodeRow> =
        when (sort) {
            VodEpisodeSort.SEASON_EPISODE -> rows.sortedWith(
                compareBy<VodEpisodeRow> { it.season == null }
                    .thenBy { it.season ?: Int.MAX_VALUE }
                    .thenBy { it.episode }
                    .thenBy { it.ref.path }
            )
            VodEpisodeSort.SEASON_EPISODE_DESC -> rows.sortedWith(
                compareBy<VodEpisodeRow> { it.season == null }
                    .thenByDescending { it.season ?: Int.MIN_VALUE }
                    .thenByDescending { it.episode }
                    .thenBy { it.ref.path }
            )
            // Parse each modified timestamp once, not once per comparison.
            VodEpisodeSort.LAST_MODIFIED -> rows
                .map { row ->
                    row to (VodLibraryPresentation.modifiedMillis(row.file?.modified)
                        ?: Long.MIN_VALUE)
                }
                .sortedWith(
                    compareByDescending<Pair<VodEpisodeRow, Long>> { it.second }
                        .thenBy { it.first.season == null }
                        .thenBy { it.first.season ?: Int.MAX_VALUE }
                        .thenBy { it.first.episode }
                        .thenBy { it.first.ref.path }
                )
                .map { it.first }
            VodEpisodeSort.SIZE -> rows.sortedWith(
                compareByDescending<VodEpisodeRow> { it.file?.size?.coerceAtLeast(0L) ?: -1L }
                    .thenBy { it.season == null }
                    .thenBy { it.season ?: Int.MAX_VALUE }
                    .thenBy { it.episode }
                    .thenBy { it.ref.path }
            )
            // Normalize each name once, not once per comparison.
            VodEpisodeSort.NAME -> rows
                .map { row -> row to normalize(row.file?.name ?: row.ref.name) }
                .sortedWith(
                    compareBy<Pair<VodEpisodeRow, String>> { it.second }
                        .thenBy { it.first.ref.path }
                )
                .map { it.first }
        }

    fun matches(row: VodEpisodeRow, query: String): Boolean =
        matches(row, PreparedQuery(query))

    /**
     * A search query normalized, structured-parsed, and tokenized exactly
     * once, so [browse] does not repeat that work for every row. Semantics
     * are identical to evaluating the raw query per row: a blank query
     * matches everything, a structured season/episode query matches
     * numerically, otherwise every token must appear in the haystack.
     */
    private class PreparedQuery(query: String) {
        val normalized: String = normalize(query)
        val structured: Pair<Int?, Int>? =
            if (normalized.isBlank()) null else seasonEpisodeQuery(normalized)
        val tokens: List<String> =
            if (normalized.isBlank() || structured != null) emptyList()
            else normalized.split(' ').filter { it.isNotBlank() }
    }

    private fun matches(row: VodEpisodeRow, prepared: PreparedQuery): Boolean {
        if (prepared.normalized.isBlank()) return true

        // Structured season/episode queries match numerically, so "S1E2"
        // does not accidentally match a path containing those characters
        // for a different episode.
        prepared.structured?.let { (season, episode) ->
            return (season == null || row.season == season) && row.episode == episode
        }

        val haystack = normalize(
            listOfNotNull(row.ref.name, row.file?.name, row.file?.path, row.ref.path)
                .joinToString(" ")
        )
        return prepared.tokens.all { token -> haystack.contains(token) }
    }

    /**
     * Normalizes text for search comparison only; never mutate or display
     * the normalized form as if it were the real title.
     */
    fun normalize(raw: String): String {
        // Whitespace runs are folded inline (P0-04): the previous form built
        // the string, then ran replace(whitespaceRun, " ") over it a second
        // time. matches() normalizes one haystack per episode row, so that
        // second full-string pass was a per-row cost. The folded set is
        // exactly Java's \\s class ([ \t\n\u000B\f\r]) plus the
        // '_' / '.' / '-' separators mapped to a space; a pending space is
        // emitted only before a real character and never at the start,
        // which is replace(Regex("\\s+"), " ") exactly. The final trim()
        // is kept from the previous form: it also strips edge characters
        // Kotlin counts as whitespace but \\s does not (e.g. U+00A0,
        // U+2003, U+2028), which the fold alone would preserve at the
        // edges; interior such characters stay untouched, as before.
        val builder = StringBuilder(raw.length)
        var pendingSpace = false
        fun emit(ch: Char) {
            if (pendingSpace && builder.isNotEmpty()) builder.append(' ')
            pendingSpace = false
            builder.append(ch)
        }
        for (ch in raw.lowercase(Locale.ROOT)) {
            when {
                ch in '٠'..'٩' -> emit('0' + (ch - '٠'))
                ch in '۰'..'۹' -> emit('0' + (ch - '۰'))
                ch == 'ـ' -> Unit // tatweel
                ch in 'ً'..'ٟ' || ch == 'ٰ' -> Unit // Arabic diacritics
                ch == 'أ' || ch == 'إ' || ch == 'آ' -> emit('ا')
                ch == 'ة' -> emit('ه')
                ch == 'ى' -> emit('ي')
                ch == 'ؤ' -> emit('و')
                ch == 'ئ' -> emit('ي')
                ch == '_' || ch == '.' || ch == '-' ||
                    ch == ' ' || ch == '\t' || ch == '\n' ||
                    ch == '\u000B' || ch == '\u000C' || ch == '\r' ->
                    pendingSpace = true
                else -> emit(ch)
            }
        }
        return builder.toString().trim()
    }
    private val compactSeasonEpisode = Regex("""^s(\d{1,2}) ?e(\d{1,3})$""")
    private val wordSeasonEpisode = Regex(
        """^(?:season|الموسم|موسم) ?(\d{1,2}) (?:episode|ep|الحلقه|حلقه) ?(\d{1,3})$"""
    )
    private val episodeOnly = Regex("""^(?:episode|ep|الحلقه|حلقه) ?(\d{1,3})$""")

    /** Returns (season?, episode) for structured queries, else null. */
    private fun seasonEpisodeQuery(normalizedQuery: String): Pair<Int?, Int>? {
        compactSeasonEpisode.matchEntire(normalizedQuery)?.let {
            return it.groupValues[1].toInt() to it.groupValues[2].toInt()
        }
        wordSeasonEpisode.matchEntire(normalizedQuery)?.let {
            return it.groupValues[1].toInt() to it.groupValues[2].toInt()
        }
        episodeOnly.matchEntire(normalizedQuery)?.let {
            return null to it.groupValues[1].toInt()
        }
        return null
    }

    /** Pass as seasonFilter to show only episodes with no detected season. */
    const val UNSEASONED: Int = -1
}

enum class VodThumbnailKind { MOVIE, SERIES, EPISODE, VIDEO }

enum class VodThumbnailPlaceholderReason {
    /** No thumbnail value exists in the indexed record. */
    MISSING,

    /** A value exists but is not a safe loadable http(s) URL. */
    INVALID_URL,

    /** The item is a directory; library artwork does not apply. */
    DIRECTORY
}

/**
 * Decision the UI renders: either load [Remote.url], or draw a placeholder.
 * [Placeholder.initials] is derived from the real title (never invented
 * artwork/metadata) so the placeholder stays identifiable offline.
 */
sealed interface VodThumbnailDecision {
    data class Remote(val url: String, val kind: VodThumbnailKind) : VodThumbnailDecision
    data class Placeholder(
        val kind: VodThumbnailKind,
        val reason: VodThumbnailPlaceholderReason,
        val initials: String
    ) : VodThumbnailDecision
}

object VodThumbnailPolicy {

    private val nonWordRun = Regex("[^\\p{L}\\p{N}]+")

    /**
     * Validates a raw OpenList `thumb` value. Only absolute http/https URLs
     * are loadable as-is. A root-relative value ("/...") is joined onto
     * [baseUrl] when a valid http/https base is supplied; without one it is
     * rejected rather than guessed. Other schemes (file:, data:,
     * javascript:, content:) and values containing whitespace/control
     * characters are rejected.
     */
    fun validUrl(rawThumbnail: String?, baseUrl: String? = null): String? {
        val raw = rawThumbnail?.trim().orEmpty()
        if (raw.isEmpty()) return null
        if (parseHttpUrl(raw) != null) return raw
        if (raw.startsWith("/") && !raw.startsWith("//") && '\\' !in raw &&
            raw.none { it.isWhitespace() || it.isISOControl() }
        ) {
            val base = baseUrl?.trim()?.trimEnd('/').orEmpty()
            val parsedBase = parseHttpUrl(base) ?: return null
            // A base carrying a query/fragment cannot be joined safely.
            if (parsedBase.rawQuery != null || parsedBase.rawFragment != null) return null
            val joined = base + raw
            return joined.takeIf { parseHttpUrl(it) != null }
        }
        return null
    }

    /**
     * Parses [value] as an absolute http/https URL with a well-formed
     * authority. Returns null for other schemes, missing/malformed hosts
     * (e.g. "https://", "https://:8080/a", underscore hosts), and ports
     * outside 1..65535. [URI.getHost] is null for registry-based
     * authorities it cannot parse as a server host, which is exactly the
     * malformed-authority case rejected here.
     */
    private fun parseHttpUrl(value: String): URI? {
        if (value.isEmpty() || '\\' in value ||
            value.any { it.isWhitespace() || it.isISOControl() }
        ) {
            return null
        }
        val uri = try {
            URI(value)
        } catch (e: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return null
        if (uri.rawAuthority.isNullOrEmpty()) return null
        // Embedded credentials (user-info, even empty "https://@host") are
        // never legitimate in a thumbnail or base URL and can mask the
        // real host; reject them outright.
        if (uri.rawUserInfo != null) return null
        if (uri.host.isNullOrBlank()) return null
        if (uri.port != -1 && uri.port !in 1..65535) return null
        return uri
    }

    /**
     * The thumbnail value safe to persist in the saved index, or null.
     *
     * Indexed library cards are built from the saved inventory, which
     * dropped `thumb` entirely, so they could only ever show a
     * placeholder. Persisting the raw value would store signed URLs
     * (`?sign=...`) at rest, which the app deliberately never does for
     * `raw_url`. So only an unsigned value survives: an absolute
     * http(s) URL or a root-relative path with no query, fragment or
     * user-info, length-capped. A signed thumbnail is dropped and the
     * card keeps its placeholder until a fresh listing supplies one
     * in memory.
     */
    fun persistableThumbnail(rawThumbnail: String?): String? {
        val raw = rawThumbnail?.trim().orEmpty()
        if (raw.isEmpty() || raw.length > 2048) return null
        if ('?' in raw || '#' in raw) return null
        if (parseHttpUrl(raw) != null) return raw
        val rootRelative = raw.startsWith("/") && !raw.startsWith("//") &&
            '\\' !in raw && raw.none { it.isWhitespace() || it.isISOControl() }
        return raw.takeIf { rootRelative }
    }

    /** Thumbnail decision for a single movie/video file. */
    fun forFile(
        item: FileItem,
        kind: VodThumbnailKind = VodThumbnailKind.MOVIE,
        baseUrl: String? = null
    ): VodThumbnailDecision {
        if (item.isDirectory) {
            return VodThumbnailDecision.Placeholder(
                kind, VodThumbnailPlaceholderReason.DIRECTORY, initials(item.name)
            )
        }
        val url = validUrl(item.thumbnail, baseUrl)
        return if (url != null) {
            VodThumbnailDecision.Remote(url, kind)
        } else {
            VodThumbnailDecision.Placeholder(
                kind,
                if (item.thumbnail.isNullOrBlank()) {
                    VodThumbnailPlaceholderReason.MISSING
                } else {
                    VodThumbnailPlaceholderReason.INVALID_URL
                },
                initials(VodLibraryPresentation.title(item.name).ifBlank { item.name })
            )
        }
    }

    /**
     * Thumbnail decision for a series card: the first episode (season,
     * then episode order; unseasoned last) carrying a valid thumbnail wins,
     * so the choice is deterministic across refreshes. When no episode has
     * a usable thumbnail the card gets a placeholder from the series title.
     */
    fun forSeries(card: VodSeriesCard, baseUrl: String? = null): VodThumbnailDecision {
        val ordered = VodEpisodeBrowser.browse(card, sort = VodEpisodeSort.SEASON_EPISODE)
        var sawInvalid = false
        for (row in ordered) {
            val file = row.file ?: continue
            val url = validUrl(file.thumbnail, baseUrl)
            if (url != null) return VodThumbnailDecision.Remote(url, VodThumbnailKind.SERIES)
            if (!file.thumbnail.isNullOrBlank()) sawInvalid = true
        }
        return VodThumbnailDecision.Placeholder(
            VodThumbnailKind.SERIES,
            if (sawInvalid) {
                VodThumbnailPlaceholderReason.INVALID_URL
            } else {
                VodThumbnailPlaceholderReason.MISSING
            },
            initials(card.report.title)
        )
    }

    /**
     * Up to two initials from the real title: first letters of the first
     * two words, or the first two letters of a single word. Falls back to
     * "?" for titles without letters/digits.
     */
    fun initials(title: String): String {
        val words = title.split(nonWordRun).filter { it.isNotBlank() }
        if (words.isEmpty()) return "?"
        return if (words.size == 1) {
            words[0].take(2).uppercase(Locale.ROOT)
        } else {
            (words[0].take(1) + words[1].take(1)).uppercase(Locale.ROOT)
        }
    }
}
