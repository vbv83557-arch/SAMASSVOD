package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Deep characterization of [VodThumbnailDescription] (item 15, gap 60).
 *
 * Pins current behaviour exactly, including quirks documented for the
 * follow-up fix task rather than fixed here:
 *  - the Arabic blank-title "no poster" text drops the kind noun
 *    ("لا يوجد ملصق") while every other blank-title variant keeps it;
 *  - titles are only edge-trimmed: embedded quotes, newlines and bidi
 *    controls are quoted verbatim, so a title containing « or “ nests
 *    inside the description's own quotes unescaped;
 *  - the decision is trusted blindly: a Remote decision with a blank
 *    URL is still announced as an available poster, and a directory
 *    placeholder ignores its kind entirely.
 */
class VodThumbnailDescriptionDeepTest {

    private fun remote(kind: VodThumbnailKind, url: String = "https://example.com/p.jpg") =
        VodThumbnailDecision.Remote(url, kind)

    private fun placeholder(
        kind: VodThumbnailKind,
        reason: VodThumbnailPlaceholderReason,
        initials: String = "AB"
    ) = VodThumbnailDecision.Placeholder(kind, reason, initials)

    @Test
    fun everyKindRemoteWithTitleInBothLanguages() {
        val expected = mapOf(
            VodThumbnailKind.MOVIE to ("ملصق فيلم «النور»" to "Poster for the movie “Al Noor”"),
            VodThumbnailKind.SERIES to ("ملصق مسلسل «النور»" to "Poster for the series “Al Noor”"),
            VodThumbnailKind.EPISODE to ("ملصق حلقة «النور»" to "Poster for the episode “Al Noor”"),
            VodThumbnailKind.VIDEO to ("ملصق فيديو «النور»" to "Poster for the video “Al Noor”")
        )
        for ((kind, texts) in expected) {
            assertEquals(texts.first, VodThumbnailDescription.describe(remote(kind), "النور", arabic = true))
            assertEquals(texts.second, VodThumbnailDescription.describe(remote(kind), "Al Noor", arabic = false))
        }
    }

    @Test
    fun everyKindMissingPosterWithTitleInBothLanguages() {
        val expected = mapOf(
            VodThumbnailKind.MOVIE to ("لا يوجد ملصق لفيلم «النور»" to "No poster for the movie “Al Noor”"),
            VodThumbnailKind.SERIES to ("لا يوجد ملصق لمسلسل «النور»" to "No poster for the series “Al Noor”"),
            VodThumbnailKind.EPISODE to ("لا يوجد ملصق لحلقة «النور»" to "No poster for the episode “Al Noor”"),
            VodThumbnailKind.VIDEO to ("لا يوجد ملصق لفيديو «النور»" to "No poster for the video “Al Noor”")
        )
        for ((kind, texts) in expected) {
            val decision = placeholder(kind, VodThumbnailPlaceholderReason.MISSING)
            assertEquals(texts.first, VodThumbnailDescription.describe(decision, "النور", arabic = true))
            assertEquals(texts.second, VodThumbnailDescription.describe(decision, "Al Noor", arabic = false))
        }
    }

    @Test
    fun blankTitleMatrixKeepsKindExceptArabicNoPoster() {
        val arabicRemote = mapOf(
            VodThumbnailKind.MOVIE to "ملصق فيلم",
            VodThumbnailKind.SERIES to "ملصق مسلسل",
            VodThumbnailKind.EPISODE to "ملصق حلقة",
            VodThumbnailKind.VIDEO to "ملصق فيديو"
        )
        val englishRemote = mapOf(
            VodThumbnailKind.MOVIE to "Poster for this movie",
            VodThumbnailKind.SERIES to "Poster for this series",
            VodThumbnailKind.EPISODE to "Poster for this episode",
            VodThumbnailKind.VIDEO to "Poster for this video"
        )
        val englishMissing = mapOf(
            VodThumbnailKind.MOVIE to "No poster for this movie",
            VodThumbnailKind.SERIES to "No poster for this series",
            VodThumbnailKind.EPISODE to "No poster for this episode",
            VodThumbnailKind.VIDEO to "No poster for this video"
        )
        for (kind in VodThumbnailKind.values()) {
            assertEquals(arabicRemote[kind],
                VodThumbnailDescription.describe(remote(kind), "  ", arabic = true))
            assertEquals(englishRemote[kind],
                VodThumbnailDescription.describe(remote(kind), "", arabic = false))
            assertEquals(englishMissing[kind],
                VodThumbnailDescription.describe(
                    placeholder(kind, VodThumbnailPlaceholderReason.INVALID_URL), "\t", arabic = false))
            // Quirk: Arabic blank-title no-poster drops the kind noun.
            assertEquals("لا يوجد ملصق",
                VodThumbnailDescription.describe(
                    placeholder(kind, VodThumbnailPlaceholderReason.MISSING), "", arabic = true))
        }
    }

    @Test
    fun missingAndInvalidUrlAreIndistinguishableForEveryKindAndLanguage() {
        for (kind in VodThumbnailKind.values()) {
            for (arabic in listOf(true, false)) {
                for (title in listOf("النور", "")) {
                    assertEquals(
                        VodThumbnailDescription.describe(
                            placeholder(kind, VodThumbnailPlaceholderReason.MISSING), title, arabic),
                        VodThumbnailDescription.describe(
                            placeholder(kind, VodThumbnailPlaceholderReason.INVALID_URL), title, arabic)
                    )
                }
            }
        }
    }

    @Test
    fun directoryIgnoresKindEntirely() {
        for (kind in VodThumbnailKind.values()) {
            val decision = placeholder(kind, VodThumbnailPlaceholderReason.DIRECTORY)
            assertEquals("مجلد «أفلام»",
                VodThumbnailDescription.describe(decision, "أفلام", arabic = true))
            assertEquals("Folder “Movies”",
                VodThumbnailDescription.describe(decision, "Movies", arabic = false))
            assertEquals("مجلد",
                VodThumbnailDescription.describe(decision, " ", arabic = true))
            assertEquals("Folder",
                VodThumbnailDescription.describe(decision, "", arabic = false))
        }
    }

    @Test
    fun remoteUrlAndPlaceholderInitialsNeverReachTheText() {
        assertEquals(
            "Poster for the movie “Al Noor”",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.MOVIE, url = ""), "Al Noor", arabic = false)
        )
        assertEquals(
            "Poster for the movie “Al Noor”",
            VodThumbnailDescription.describe(
                remote(VodThumbnailKind.MOVIE, url = "javascript:alert(1)"), "Al Noor", arabic = false)
        )
        val text = VodThumbnailDescription.describe(
            placeholder(VodThumbnailKind.MOVIE, VodThumbnailPlaceholderReason.MISSING, initials = "ZZ"),
            "Al Noor", arabic = false
        )
        assertEquals("No poster for the movie “Al Noor”", text)
        assertFalse(text.contains("ZZ"))
    }

    @Test
    fun titleEdgesAreTrimmedIncludingTabsNewlinesAndNbsp() {
        assertEquals(
            "Folder “Movies”",
            VodThumbnailDescription.describe(
                placeholder(VodThumbnailKind.VIDEO, VodThumbnailPlaceholderReason.DIRECTORY),
                "\t\n Movies \r\n", arabic = false)
        )
        assertEquals(
            "Poster for the movie “Al Noor”",
            VodThumbnailDescription.describe(
                remote(VodThumbnailKind.MOVIE), " Al Noor ", arabic = false)
        )
        assertEquals(
            "Folder",
            VodThumbnailDescription.describe(
                placeholder(VodThumbnailKind.VIDEO, VodThumbnailPlaceholderReason.DIRECTORY),
                " ", arabic = false)
        )
    }

    @Test
    fun titleInteriorIsQuotedVerbatimQuotesNewlinesAndControls() {
        assertEquals(
            "Poster for the movie “He said “hi”\nbye”",
            VodThumbnailDescription.describe(
                remote(VodThumbnailKind.MOVIE), "He said “hi”\nbye", arabic = false)
        )
        assertEquals(
            "ملصق فيلم «قال «مرحبا»»",
            VodThumbnailDescription.describe(
                remote(VodThumbnailKind.MOVIE), "قال «مرحبا»", arabic = true)
        )
        val bidi = "Al\u202ENoor"
        assertEquals(
            "Poster for the movie “$bidi”",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.MOVIE), bidi, arabic = false)
        )
    }

    @Test
    fun punctuationOnlyAndNumericTitlesAreRealTitles() {
        assertEquals(
            "Poster for the video “!!!”",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.VIDEO), "!!!", arabic = false)
        )
        assertEquals(
            "ملصق حلقة «٣»",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.EPISODE), "٣", arabic = true)
        )
        assertEquals(
            "Folder “2026”",
            VodThumbnailDescription.describe(
                placeholder(VodThumbnailKind.SERIES, VodThumbnailPlaceholderReason.DIRECTORY),
                "2026", arabic = false)
        )
    }

    @Test
    fun veryLongTitleIsNotTruncated() {
        val title = "ط".repeat(500)
        assertEquals(
            "ملصق مسلسل «$title»",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.SERIES), title, arabic = true)
        )
    }
}
