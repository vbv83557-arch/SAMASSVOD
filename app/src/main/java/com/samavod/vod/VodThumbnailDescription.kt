package com.samavod.vod

/**
 * Accessible description for VOD library artwork, in Arabic and English.
 *
 * The description is derived only from the real title and the
 * [VodThumbnailDecision] the policy already made; it never invents poster
 * content. A remote thumbnail is announced as the poster of its title, a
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
        val cleanTitle = title.trim()
        return when (decision) {
            is VodThumbnailDecision.Remote ->
                posterText(decision.kind, cleanTitle, arabic, available = true)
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
                title.isBlank() -> "لا يوجد ملصق"
                available -> "ملصق $noun «$title»"
                else -> "لا يوجد ملصق لـ$noun «$title»"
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
