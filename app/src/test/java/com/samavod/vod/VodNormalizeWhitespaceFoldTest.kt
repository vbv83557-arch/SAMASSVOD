package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guards the inline whitespace fold in [VodEpisodeBrowser.normalize]
 * (P0-04): it must equal the previous build-then-replace(Regex("\\s+"))
 * form, including '_' / '.' / '-' separators, every Java \s character,
 * dropped tatweel/diacritics between spaces, and Arabic folding.
 * The port keeps the previous form's final trim(), so edge characters
 * Kotlin counts as whitespace but Java \s does not (U+00A0, U+2003,
 * U+2028) are still stripped at the edges and kept in the interior.
 */
class VodNormalizeWhitespaceFoldTest {

    @Test
    fun foldsEveryWhitespaceRunAndSeparator() {
        assertEquals("show s01 e02", VodEpisodeBrowser.normalize("  Show__S01--E02  "))
        assertEquals("a b c", VodEpisodeBrowser.normalize("a\t\n b\u000B\u000C\rc"))
        assertEquals("a b", VodEpisodeBrowser.normalize("a . - _ b"))
        assertEquals("", VodEpisodeBrowser.normalize("  _.- \t "))
        assertEquals("", VodEpisodeBrowser.normalize(""))
    }

    @Test
    fun droppedMarksDoNotBreakOrCreateSpaces() {
        // Tatweel and a diacritic between spaces still fold to one space,
        // and leading marks never produce a leading space.
        assertEquals("اب cd", VodEpisodeBrowser.normalize("  اـب ً cd "))
        assertEquals("الحلقه 2", VodEpisodeBrowser.normalize("الحلقة_٢"))
        assertEquals("الموسم 1 الحلقه 2", VodEpisodeBrowser.normalize("الموسم  ١   الحلقة ۲"))
    }

    @Test
    fun unicodeEdgeWhitespaceStillTrimmedInteriorKept() {
        assertEquals("a", VodEpisodeBrowser.normalize("\u00A0a\u00A0"))
        assertEquals("a", VodEpisodeBrowser.normalize("\u2003 a \u2028"))
        assertEquals("a\u00A0b", VodEpisodeBrowser.normalize("a\u00A0b"))
        assertEquals("", VodEpisodeBrowser.normalize("\u00A0\u2003"))
    }

    @Test
    fun initialsUnchangedWithSharedPattern() {
        assertEquals("?", VodThumbnailPolicy.initials("  --  "))
        assertEquals("SH", VodThumbnailPolicy.initials("Show"))
        assertEquals("SS", VodThumbnailPolicy.initials("Show S01E02"))
        assertEquals("حج", VodThumbnailPolicy.initials("حلقة جديدة"))
    }
}
