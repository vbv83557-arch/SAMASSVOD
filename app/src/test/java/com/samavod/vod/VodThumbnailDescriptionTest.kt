package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VodThumbnailDescriptionTest {

    private fun remote(kind: VodThumbnailKind) =
        VodThumbnailDecision.Remote("https://example.com/poster.jpg", kind)

    private fun placeholder(
        kind: VodThumbnailKind,
        reason: VodThumbnailPlaceholderReason
    ) = VodThumbnailDecision.Placeholder(kind, reason, "AB")

    @Test
    fun remotePosterIsAnnouncedWithItsRealTitleInBothLanguages() {
        assertEquals(
            "ملصق فيلم «النور»",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.MOVIE), "النور", arabic = true)
        )
        assertEquals(
            "Poster for the movie “Al Noor”",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.MOVIE), "Al Noor", arabic = false)
        )
        assertEquals(
            "ملصق مسلسل «النور»",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.SERIES), "النور", arabic = true)
        )
        assertEquals(
            "Poster for the episode “Pilot”",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.EPISODE), "Pilot", arabic = false)
        )
    }

    @Test
    fun placeholderSaysNoPosterWithoutExposingTheReason() {
        for (reason in listOf(
            VodThumbnailPlaceholderReason.MISSING,
            VodThumbnailPlaceholderReason.INVALID_URL
        )) {
            assertEquals(
                "لا يوجد ملصق لفيلم «النور»",
                VodThumbnailDescription.describe(
                    placeholder(VodThumbnailKind.MOVIE, reason), "النور", arabic = true
                )
            )
            assertEquals(
                "No poster for the series “Al Noor”",
                VodThumbnailDescription.describe(
                    placeholder(VodThumbnailKind.SERIES, reason), "Al Noor", arabic = false
                )
            )
        }
    }

    @Test
    fun directoryIsAnnouncedAsFolderNotArtwork() {
        val decision = placeholder(
            VodThumbnailKind.VIDEO, VodThumbnailPlaceholderReason.DIRECTORY
        )
        assertEquals(
            "مجلد «أفلام»",
            VodThumbnailDescription.describe(decision, "أفلام", arabic = true)
        )
        assertEquals(
            "Folder “Movies”",
            VodThumbnailDescription.describe(decision, "Movies", arabic = false)
        )
    }

    @Test
    fun blankTitleFallsBackToGenericTextWithoutEmptyQuotes() {
        assertEquals(
            "ملصق فيديو",
            VodThumbnailDescription.describe(remote(VodThumbnailKind.VIDEO), "  ", arabic = true)
        )
        assertEquals(
            "لا يوجد ملصق لفيلم",
            VodThumbnailDescription.describe(
                placeholder(VodThumbnailKind.MOVIE, VodThumbnailPlaceholderReason.MISSING),
                "",
                arabic = true
            )
        )
        assertEquals(
            "No poster for this video",
            VodThumbnailDescription.describe(
                placeholder(VodThumbnailKind.VIDEO, VodThumbnailPlaceholderReason.INVALID_URL),
                "",
                arabic = false
            )
        )
        assertFalse(
            VodThumbnailDescription.describe(remote(VodThumbnailKind.MOVIE), "", arabic = false)
                .contains("“”")
        )
    }

    @Test
    fun titleIsTrimmedBeforeQuoting() {
        assertEquals(
            "Poster for the movie “Al Noor”",
            VodThumbnailDescription.describe(
                remote(VodThumbnailKind.MOVIE), "  Al Noor  ", arabic = false
            )
        )
    }
}
