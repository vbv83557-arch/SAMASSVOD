package com.samavod.vod

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/**
 * Accessible description for VOD library artwork, in Arabic and English.
 *
 * The description is derived only from the real title and the
 * [VodThumbnailDecision] the policy already made; it never invents poster
 * content. A remote thumbnail whose URL is not a valid http/https URL with
 * a host is announced as no poster rather than trusted blindly. A remote
 * thumbnail is announced as the poster of its title, a
 * placeholder says plainly that no poster is available (without exposing
 * whether the stored URL was missing or invalid), and a directory is
 * announced as a folder, not as artwork.
 *
 * Wiring note for the card renderer: when the card itself already
 * announces the title as one focusable element, mark the artwork
 * decorative (`contentDescription = null`) instead of repeating this
 * text; use [describe] when the artwork is focusable or announced on
 * its own.
 */
object VodThumbnailDescription {

    fun describe(decision: VodThumbnailDecision, title: String, arabic: Boolean): String {
        val cleanTitle = sanitizeTitle(title)
        return when (decision) {
            is VodThumbnailDecision.Remote ->
                posterText(
                    decision.kind, cleanTitle, arabic,
                    available = isValidHttpUrl(decision.url)
                )
            is VodThumbnailDecision.Placeholder -> when (decision.reason) {
                VodThumbnailPlaceholderReason.DIRECTORY -> folderText(cleanTitle, arabic)
                VodThumbnailPlaceholderReason.MISSING,
                VodThumbnailPlaceholderReason.INVALID_URL ->
                    posterText(decision.kind, cleanTitle, arabic, available = false)
            }
        }
    }

    private fun posterText(
        kind: VodThumbnailKind,
        title: String,
        arabic: Boolean,
        available: Boolean
    ): String {
        val noun = kindNoun(kind, arabic)
        return if (arabic) {
            when {
                title.isBlank() && available -> "ملصق $noun"
                title.isBlank() -> "لا يوجد ملصق ل$noun"
                available -> "ملصق $noun «$title»"
                else -> "لا يوجد ملصق ل$noun «$title»"
            }
        } else {
            when {
                title.isBlank() && available -> "Poster for this $noun"
                title.isBlank() -> "No poster for this $noun"
                available -> "Poster for the $noun “$title”"
                else -> "No poster for the $noun “$title”"
            }
        }
    }

    /**
     * Title safe to embed inside the description's own quotes: quote marks
     * («» and “”), bidi controls and line breaks cannot break out of the
     * quoting; line breaks fold to a single space.
     */
    private fun sanitizeTitle(title: String): String =
        title.filterNot { it in "«»“”" || it in BIDI_CONTROLS }
            .replace(Regex("[ \\t]*\\r?\\n[ \\t\\r\\n]*"), " ")
            .trim()

    /** Same acceptance as the thumbnail policy: absolute http/https with a host. */
    private fun isValidHttpUrl(rawUrl: String): Boolean {
        val value = rawUrl.trim()
        if (value.isEmpty() || '\\' in value ||
            value.any { it.isWhitespace() || it.isISOControl() }
        ) {
            return false
        }
        val uri = try {
            URI(value)
        } catch (e: URISyntaxException) {
            return false
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return false
        if (uri.rawAuthority.isNullOrEmpty() || uri.rawUserInfo != null) return false
        if (uri.host.isNullOrBlank()) return false
        return uri.port == -1 || uri.port in 1..65535
    }

    private val BIDI_CONTROLS: Set<Char> = buildSet {
        add('\u061C')
        add('\u200E')
        add('\u200F')
        addAll('\u202A'..'\u202E')
        addAll('\u2066'..'\u2069')
    }

    private fun folderText(title: String, arabic: Boolean): String =
        if (arabic) {
            if (title.isBlank()) "مجلد" else "مجلد «$title»"
        } else {
            if (title.isBlank()) "Folder" else "Folder “$title”"
        }

    private fun kindNoun(kind: VodThumbnailKind, arabic: Boolean): String =
        if (arabic) {
            when (kind) {
                VodThumbnailKind.MOVIE -> "فيلم"
                VodThumbnailKind.SERIES -> "مسلسل"
                VodThumbnailKind.EPISODE -> "حلقة"
                VodThumbnailKind.VIDEO -> "فيديو"
            }
        } else {
            when (kind) {
                VodThumbnailKind.MOVIE -> "movie"
                VodThumbnailKind.SERIES -> "series"
                VodThumbnailKind.EPISODE -> "episode"
                VodThumbnailKind.VIDEO -> "video"
            }
        }
}
