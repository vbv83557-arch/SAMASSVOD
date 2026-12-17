package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteRenamePolicyTest {
    @Test
    fun preservesFileExtensionWithoutDuplicatingIt() {
        assertEquals("New name.mkv", RemoteRenamePolicy.validate("Old name.mkv", "New name", false).name)
        assertEquals("New name.MKV", RemoteRenamePolicy.validate("Old name.mkv", "New name.MKV", false).name)
    }

    @Test
    fun doesNotTreatFolderSuffixOrHiddenFileAsAnExtension() {
        assertEquals("Season 2", RemoteRenamePolicy.validate("Season.1", "Season 2", true).name)
        assertEquals(".config.local", RemoteRenamePolicy.validate(".config", ".config.local", false).name)
    }

    @Test
    fun rejectsEmptySegmentsSeparatorsAndControlCharacters() {
        assertEquals(RemoteRenameError.EMPTY, RemoteRenamePolicy.validate("old.txt", "  ", false).error)
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("old.txt", "..", false).error)
        assertEquals(RemoteRenameError.INVALID_SEPARATOR, RemoteRenamePolicy.validate("old.txt", "a/b", false).error)
        assertEquals(RemoteRenameError.INVALID_SEPARATOR, RemoteRenamePolicy.validate("old.txt", "a\\b", false).error)
        assertEquals(RemoteRenameError.INVALID_CONTROL_CHARACTER, RemoteRenamePolicy.validate("old.txt", "a\nname", false).error)
    }

    @Test
    fun acceptsOnlyPlainSourceNameSegments() {
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment(""))
        assertFalse(RemoteRenamePolicy.isSafeSegment("."))
        assertFalse(RemoteRenamePolicy.isSafeSegment(".."))
        assertFalse(RemoteRenamePolicy.isSafeSegment("../secret.txt"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("folder\\secret.txt"))
    }

    @Test
    fun paddedCurrentAndExistingSpellingsShareOneIdentity() {
        assertEquals(RemoteRenameError.UNCHANGED, RemoteRenamePolicy.validate(" old.txt ", "old", false).error)
        assertEquals("New name.txt", RemoteRenamePolicy.validate("old.txt ", "New name", false).name)
        // Case-only rename of a padded current name stays allowed.
        assertEquals("OLD.txt", RemoteRenamePolicy.validate(" old.txt ", "OLD", false).name)
        assertTrue(RemoteRenamePolicy.isDuplicate("new.txt", "old.txt", setOf(" new.txt ", "other.txt")))
        assertFalse(RemoteRenamePolicy.isDuplicate("old.txt", " old.txt ", setOf("old.txt")))
    }

    @Test
    fun rejectsUnchangedNamesAndDetectsCaseInsensitiveDuplicates() {
        assertEquals(RemoteRenameError.UNCHANGED, RemoteRenamePolicy.validate("old.txt", "old", false).error)
        assertTrue(RemoteRenamePolicy.isDuplicate("NEW.TXT", "old.txt", setOf("new.txt", "other.txt")))
        assertFalse(RemoteRenamePolicy.isDuplicate("old.txt", "old.txt", setOf("old.txt")))
    }

@Test
    fun rejectsArabicPresentationFormTwinsOfPlainArabicNames() {
        // Presentation forms fold to ordinary Arabic letters under NFKC:
        // U+FEB3 -> U+0633, U+FE8D -> U+0627, U+FDF2 -> the Allah word,
        // U+FB50 -> U+0671, U+FEF3 -> U+064A.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFEB3\u0644\u0627\u0645.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFE8D.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFDF2.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFB50.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFEF3.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "\uFEB3\u0644\u0627\u0645", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "\uFE8D\u0644\u062D\u0644\u0642\u0629", true).error
        )
        // Ordinary Arabic letters and ASCII outside the blocks survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("سلام.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsInvisibleBidiAndZeroWidthNameControls() {
        // RLO extension spoof: displays as a different extension than stored.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u202Egpj.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "movie\u202Egpj", false).error
        )
        // Zero-width twin of an existing sibling, isolate, word joiner, BOM.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u200B.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u2066.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u2060.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFEFFmovie.mkv"))
    }


    @Test
    fun keepsLegitimateArabicScriptMarks() {
        // ZWNJ (Persian/Arabic-script names) and RLM stay allowed.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u0645\u06CC\u200C\u062E\u0648\u0627\u0647\u0645.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie\u200F.mkv"))
        assertEquals(
            "movie\u200F.mkv",
            RemoteRenamePolicy.validate("old.mkv", "movie\u200F", false).name
        )
    }


    @Test
    fun rejectsBlankFillerGlyphsThatLookLikeEmptyNames() {
        // Hangul fillers, Mongolian vowel separator and Braille blank render
        // as nothing but are not whitespace, so isNotBlank alone accepts them.
        for (filler in listOf("\u115F", "\u1160", "\u180E", "\u2800", "\u3164", "\uFFA0")) {
            assertFalse(RemoteRenamePolicy.isSafeSegment(filler))
            assertFalse(RemoteRenamePolicy.isSafeSegment("episode$filler.mkv"))
            assertEquals(
                RemoteRenameError.INVALID_CONTROL_CHARACTER,
                RemoteRenamePolicy.validate("old.txt", "new${filler}name", false).error
            )
        }
        // Ordinary Arabic and Korean names stay valid.
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة الأولى.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("한국어.mkv"))
    }

    @Test
    fun rejectsC1ControlCharactersInNames() {
        // NEL (U+0085) breaks lines for some backends/log viewers and CSI
        // (U+009B) starts a terminal escape; the whole C1 range is rejected
        // like the C0 controls and DEL already were.
        for (code in 0x80..0x9F) {
            val name = "movie" + code.toChar() + ".mkv"
            assertFalse("U+%04X".format(code), RemoteRenamePolicy.isSafeSegment(name))
        }
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.txt", "new\u0085name", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("Season 1", "Season\u009B2", true).error
        )
        // Neighbours of the range stay legal: NBSP (U+00A0) inside a name and
        // ordinary Arabic/Latin titles are unaffected.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u00A0name.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("مسلسل الحلقة 1.mkv"))
    }


    @Test
    fun rejectsCjkCompatibilityIdeographTwinsOfPlainNames() {
        // Compatibility ideographs fold onto ordinary unified twins:
        // U+F900 -> U+8C48, U+F901 -> U+66F4, U+F902 -> U+8ECA.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uF900.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uF901.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("bird\uF902.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("end\uFAFF.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\uF900.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\uF902", true).error
        )
        // Ordinary kanji/hanzi (the plain twins), katakana, Arabic
        // and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u8C48\u66F4.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u6F22\u5B57.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u30AB\u30BF.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsCjkCompatibilitySupplementTwinsOfPlainNames() {
        // Supplementary compatibility ideographs (surrogate pairs)
        // fold onto ordinary unified twins:
        // U+2F800 -> U+4E3D, U+2F801 -> U+4E38, U+2F804 -> U+4F60.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uD87E\uDC00.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uD87E\uDC01.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("you\uD87E\uDC04.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("end\uD87E\uDE1F.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\uD87E\uDC00.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\uD87E\uDC04", true).error
        )
        // Ordinary kanji/hanzi (the plain twins), katakana, Arabic
        // and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u4E3D\u4F60.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u6F22\u5B57.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u30AB\u30BF.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsDotsOnlyNamesButKeepsDottedRealNames() {
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("old.txt", "...", false).error)
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("Season 1", "....", true).error)
        assertFalse(RemoteRenamePolicy.isSafeSegment("..."))
        assertFalse(RemoteRenamePolicy.isSafeSegment("....."))
        assertTrue(RemoteRenamePolicy.isSafeSegment("...mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("..config"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode...mkv"))
    }


    @Test
    fun rejectsEnclosedCjkAndSquareAbbreviationTwinsOfPlainNames() {
        // Enclosed CJK and square abbreviations fold under NFKC:
        // U+3231 -> "(株)", U+338F -> "kg", U+3300 -> "アパート".
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u3231.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("weight\u338F.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u3300.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("era\u32FF.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("area\u33A1.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\u3231.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\u3200", true).error
        )
        // Ordinary kanji, katakana, Arabic and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u6F22\u5B57.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u30AB\u30BF.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsFullwidthAsciiTwinsOfPlainNames() {
        // Fullwidth letters/digits/dot/hyphen fold to ASCII under NFKC.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFF4D\uFF4F\uFF56\uFF49\uFF45\uFF0E\uFF4D\uFF4B\uFF56"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFF11.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\uFF0D1.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "new\uFF11", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season \uFF11", true).error
        )
        // Neighbours outside the range survive: halfwidth katakana U+FF76,
        // Arabic, and the plain ASCII name itself.
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uFF76.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie1.mkv"))
    }

    @Test
    fun rejectsHalfwidthAndFullwidthFormTwinsOfPlainNames() {
        // Halfwidth katakana/hangul and fullwidth signs fold under NFKC:
        // U+FF76 -> U+30AB, U+FF61 -> U+3002, U+FFE5 -> U+00A5.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFF76.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\uFF611.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("price\uFFE5100.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("name\uFFA1.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("folder\uFF5F1.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\uFF76.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\uFF9D", true).error
        )
        // Ordinary katakana, hangul, Arabic and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u30AB\u30BF.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\uD55C.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsInvisibleFormatCharactersInTransferAndRenameNames() {
        // Soft hyphen, combining grapheme joiner, interlinear annotation,
        // object replacement, and a supplementary tag character.
        for (name in listOf(
            "movie\u00AD.mkv",
            "movie\u034F.mkv",
            "movie\uFFFA.mkv",
            "movie\uFFFC.mkv",
            "movie\uDB40\uDC41.mkv"
        )) {
            assertFalse(name, RemoteRenamePolicy.isSafeSegment(name))
        }
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.txt", "new\u00ADname", false).error
        )
        // Arabic names and emoji presentation (variation selector) stay valid.
        assertTrue(RemoteRenamePolicy.isSafeSegment("فيلم ❤️.mkv"))
    }


    @Test
    fun rejectsInvisibleOperatorsAndDeprecatedFormatControls() {
        // U+2061..U+2064 invisible operators, U+206A..U+206F deprecated formats.
        for (code in listOf(0x2061, 0x2062, 0x2063, 0x2064, 0x206A, 0x206B, 0x206F)) {
            val twin = "movie" + code.toChar() + ".mkv"
            assertFalse("U+%04X".format(code), RemoteRenamePolicy.isSafeSegment(twin))
        }
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "movie" + 0x2063.toChar(), false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("Season 1", "Season" + 0x206A.toChar() + " 2", true).error
        )
        // Legitimate joiners/marks and ordinary Arabic names stay allowed.
        assertTrue(RemoteRenamePolicy.isSafeSegment("می\u200Cخواهم.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("فيلم.mkv"))
    }


    @Test
    fun rejectsNamesOpeningWithAnOrphanCombiningMark() {
        // U+0301 combining acute and U+064B Arabic tanwin with no base letter.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u0301movie.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u064Bmovie.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "\u0301movie", false).error
        )
        // The same marks after a real letter are ordinary spelling.
        assertTrue(RemoteRenamePolicy.isSafeSegment("cafe\u0301.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsAlphabeticPresentationFormTwinsOfPlainNames() {
        // Latin ligatures fold to plain letter sequences under NFKC:
        // "ﬁlm" -> "film", "ﬀ" -> "ff", "ﬆ" -> "st".
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFB01lm.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("bu\uFB00er.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFB06ory.mkv"))
        // Armenian ligature and Hebrew presentation form fold the same way.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFB13.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFB21.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "\uFB01lm", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season \uFB01nal", true).error
        )
        // Ordinary letters outside the block survive: the plain ASCII twin,
        // Arabic, ordinary Hebrew alef, and ordinary Armenian.
        assertTrue(RemoteRenamePolicy.isSafeSegment("film.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u05D0.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u0574\u0576.mkv"))
    }

    @Test
    fun rejectsNamesOverTheUtf8ByteComponentCap() {
        // 255 bytes exactly is the ext4/NTFS/APFS component limit.
        assertTrue(RemoteRenamePolicy.isSafeSegment("a".repeat(255)))
        assertFalse(RemoteRenamePolicy.isSafeSegment("a".repeat(256)))
        // Arabic letters are 2 UTF-8 bytes each: char count alone misleads.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u0639".repeat(127)))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u0639".repeat(128)))
        // The preserved extension can push a rename over the cap.
        assertEquals(255, RemoteRenamePolicy.validate("old.mkv", "a".repeat(251), false).name?.length)
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "a".repeat(252), false).error
        )
    }

    @Test
    fun rejectsNfkcFoldedAlphanumericTwinsOfPlainNames() {
        // Bold-math "movie" and math digit one fold to ASCII under NFKC.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uD835\uDC26\uD835\uDC28\uD835\uDC2F\uD835\uDC22\uD835\uDC1E.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uD835\uDFCF.mkv"))
        // Circled digit/letter and squared letter fold the same way.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u2460.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u24B6.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uD83C\uDD30.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "new\u2460", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season \uD835\uDFCF", true).error
        )
        // Neighbours outside the ranges survive: emoji, a regional-indicator
        // flag, Arabic, and the plain ASCII name itself.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie\uD83D\uDE00.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie\uD83C\uDDEF\uD83C\uDDF4.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie1.mkv"))
    }

    @Test
    fun rejectsUnicodeNoncharactersInNames() {
        // U+FDD0, U+FFFE, U+FFFF, and supplementary-plane U+1FFFE / U+10FFFF
        // (low surrogates U+DFFE / U+DFFF) are permanently unassigned.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFDD0.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFFFE.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFFFF.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uD83F\uDFFE.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uDBFF\uDFFF.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.txt", "new\uFDEF", false).error
        )
        // Ordinary Arabic names and paired-surrogate emoji stay valid.
        assertTrue(RemoteRenamePolicy.isSafeSegment("فيلم \uD83D\uDE00.mkv"))
    }


    @Test
    fun rejectsNumberFormsAndSuperSubscriptsOfPlainDigits() {
        // Number Forms: fraction and Roman-numeral twins.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\u2153.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("part\u216B.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("edge\u218F.mkv"))
        // Superscripts/Subscripts: digit and letter twins.
        assertFalse(RemoteRenamePolicy.isSafeSegment("season\u2074.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("disc\u2081.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("x\u2099.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\u2153.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\u2074", true).error
        )
        // Plain digits, ASCII Roman numerals, Arabic and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie 1-3 part XII disc 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode_1.mkv"))
    }

    @Test
    fun rejectsOrphanVariationSelectorsButKeepsLegitimateSequences() {
        // Orphan: start, after ASCII letter/space/dot, doubled, supplementary
        // selector after ASCII, and Mongolian free selector without a base.
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFE0Fepisode.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\uFE0F.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode \uFE0E.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode.\uFE0Fmkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\u2764\uFE0F\uFE0F.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\uDB40\uDD00.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\u180B.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "new\uFE0F", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("Old folder", "New\u180C folder", true).error
        )
        // Legitimate: emoji presentation, keycap, ideographic variation after
        // CJK, Mongolian free variation after a Mongolian letter, Arabic name.
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u2764\uFE0F episode.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("1\uFE0F\u20E3 episode.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u845B\uDB40\uDD00.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u1820\u180B.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u0645\u0633\u0644\u0633\u0644.mkv"))
    }


    @Test
    fun rejectsPercentEncodedSeparatorsButKeepsOrdinaryPercentSigns() {
        assertEquals(RemoteRenameError.INVALID_SEPARATOR, RemoteRenamePolicy.validate("old.txt", "a%2Fb", false).error)
        assertEquals(RemoteRenameError.INVALID_SEPARATOR, RemoteRenamePolicy.validate("old.txt", "a%5cb", false).error)
        assertFalse(RemoteRenamePolicy.isSafeSegment("%2e%2e"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie%00.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("100%.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("my%20movie.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode%2G.mkv"))
    }


    @Test
    fun rejectsPrivateUseCharactersWithNoStandardGlyph() {
        // BMP and both supplementary Private Use planes.
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uE000.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uF8FF.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uDB80\uDC00.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uDBC0\uDC00.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "new-\uE001", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season \uF8FF", true).error
        )
        // Neighbours with real glyphs survive: U+F900 CJK compatibility
        // ideograph, Arabic, and an ordinary supplementary emoji.
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uF900.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode-\uD83D\uDE00.mkv"))
    }

    @Test
    fun rejectsReplacementCharacterFromLossyDecoding() {
        // U+FFFD marks bytes a decoder could not decode; distinct original
        // names collapse onto it, so it must never reach a transfer/rename.
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode-\uFFFD.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("\uFFFD"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("folder \uFFFD name"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "new-\uFFFD", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season \uFFFD", true).error
        )
        // Ordinary names, including Arabic and a literal question mark, survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("what?.mkv"))
        assertEquals("الحلقة 2.mkv", RemoteRenamePolicy.validate("old.mkv", "الحلقة 2", false).name)
    }

    @Test
    fun rejectsReservedWindowsDeviceNamesWithAnyExtension() {
        for (name in listOf("CON", "con.mkv", "PRN.txt", "aux", "NUL.mkv", "COM1.mkv", "lpt9", "CONIN$", "conout$.txt", "COM\u00B9.mkv")) {
            assertFalse(name, RemoteRenamePolicy.isSafeSegment(name))
        }
        // Renaming a file to CON appends the kept extension, still reserved.
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("old.mkv", "CON", false).error)
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("Season 1", "aux", true).error)
        // Lookalikes that merely start with a reserved stem stay allowed.
        for (name in listOf("CONSOLE.mkv", "contact.mkv", "COM10.mkv", "auxiliary", "null.mkv", "concert")) {
            assertTrue(name, RemoteRenamePolicy.isSafeSegment(name))
        }
        assertEquals("contact.mkv", RemoteRenamePolicy.validate("old.mkv", "contact", false).name)
    }

    @Test
    fun rejectsSeparatorLookalikesThatFoldToPathSeparators() {
        // Fullwidth solidus/reverse solidus (NFKC-fold to '/' and '\')
        // plus fraction/division/big slash variants.
        for (lookalike in listOf('\uFF0F', '\uFF3C', '\u2044', '\u2215', '\u29F5', '\u29F8')) {
            assertFalse(RemoteRenamePolicy.isSafeSegment("a${lookalike}b.mkv"))
            assertEquals(
                RemoteRenameError.INVALID_SEPARATOR,
                RemoteRenamePolicy.validate("old.mkv", "a${lookalike}b", false).error
            )
            assertEquals(
                RemoteRenameError.INVALID_SEPARATOR,
                RemoteRenamePolicy.validate("Season 1", "Season${lookalike}2", true).error
            )
        }
        // Ordinary punctuation and Arabic names stay accepted.
        assertTrue(RemoteRenamePolicy.isSafeSegment("Season 1 - الحلقة (2).mkv"))
        assertEquals("New name.mkv", RemoteRenamePolicy.validate("Old.mkv", "New name", false).name)
    }

    @Test
    fun rejectsSmallFormPunctuationTwinsOfPlainNames() {
        // Small Form Variants fold to ordinary punctuation under NFKC:
        // U+FE52 -> '.', U+FE63 -> '-', U+FE6B -> '@', U+FE68 -> '\\'.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE52mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("episode\uFE631.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("user\uFE6Bhost.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("folder\uFE68file.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE50mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\uFE52mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\uFE631", true).error
        )
        // Ordinary punctuation, Arabic and ASCII outside the block survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie-1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode.mkv"))
    }

    @Test
    fun rejectsSupplementaryFormatControlsInTransferAndRenameNames() {
        // Hieroglyph joiner/enclosure, shorthand format, and musical
        // begin/end marks: all supplementary-plane Cf code points.
        for (name in listOf(
            "movie\uD80D\uDC30.mkv",
            "movie\uD80D\uDC3F.mkv",
            "movie\uD82F\uDCA0.mkv",
            "movie\uD82F\uDCA3.mkv",
            "movie\uD834\uDD73.mkv",
            "movie\uD834\uDD7A.mkv"
        )) {
            assertFalse(name, RemoteRenamePolicy.isSafeSegment(name))
        }
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.txt", "new\uD834\uDD73name", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("Season 1", "Season\uD80D\uDC30 2", true).error
        )
        // The visible symbols themselves stay valid, as do Arabic names.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie \uD80C\uDC00.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie \uD834\uDD1E.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("فيلم.mkv"))
    }


    @Test
    fun rejectsTrailingDotOrWhitespaceNamesThatBackendsMayTrimIntoSiblings() {
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie.mkv "))
        assertFalse(RemoteRenamePolicy.isSafeSegment(" movie.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie.mkv."))
        assertFalse(RemoteRenamePolicy.isSafeSegment("Season 1."))
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("old.txt", "new.", false).error)
        assertEquals(RemoteRenameError.INVALID_SEGMENT, RemoteRenamePolicy.validate("Season 1", "Season 2.", true).error)
    }


    @Test
    fun stillAcceptsOrdinaryNamesWithInnerSpacesAndDots() {
        assertTrue(RemoteRenamePolicy.isSafeSegment("My Movie 2026.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment(".config"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("Season 1.5"))
        assertEquals("New name.mkv", RemoteRenamePolicy.validate("Old.mkv", "  New name  ", false).name)
    }


    @Test
    fun rejectsUnicodeSpacesThatLookLikePlainSpaces() {
        // NBSP, en space, line separator, narrow NBSP, ideographic space.
        for (space in listOf('\u00A0', '\u2002', '\u2028', '\u202F', '\u3000')) {
            assertFalse(RemoteRenamePolicy.isSafeSegment("$space"))
            assertFalse(RemoteRenamePolicy.isSafeSegment("movie${space}name.mkv"))
            assertEquals(
                RemoteRenameError.INVALID_CONTROL_CHARACTER,
                RemoteRenamePolicy.validate("old.mkv", "new${space}name", false).error
            )
        }
        // Ordinary ASCII spaces and Arabic names stay legal.
        assertTrue(RemoteRenamePolicy.isSafeSegment("my movie.mkv"))
        assertEquals("فيلم جديد.mkv", RemoteRenamePolicy.validate("old.mkv", "فيلم جديد", false).name)
    }


    @Test
    fun rejectsUnpairedSurrogatesButKeepsValidPairs() {
        // Lone high/low surrogates have no UTF-8 encoding and would be
        // substituted on the wire, collapsing distinct names together.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uD800.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uDC00.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uD800"))
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.txt", "new\uD83Dname", false).error
        )
        // A valid pair (emoji) and plain Arabic names stay allowed.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie \uD83C\uDFAC.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("مسلسل.mkv"))
        assertEquals("new \uD83C\uDFAC.txt", RemoteRenamePolicy.validate("old.txt", "new \uD83C\uDFAC", false).name)
    }


    @Test
    fun rejectsVerticalAndCjkCompatibilityFormsOfPlainPunctuation() {
        // Vertical Forms fold onto ordinary punctuation.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE10.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("part\uFE13.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("end\uFE19.mkv"))
        // CJK Compatibility Forms: '..', '_' and '(' twins.
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE30.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE33.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("movie\uFE35.mkv"))
        assertFalse(RemoteRenamePolicy.isSafeSegment("edge\uFE4F.mkv"))
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "movie\uFE33.mkv", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "season\uFE10", true).error
        )
        // Ordinary punctuation, CJK text, Arabic and ASCII survive.
        assertTrue(RemoteRenamePolicy.isSafeSegment("movie, part 1... (final).mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("\u6F22\u5B57.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("الحلقة 1.mkv"))
        assertTrue(RemoteRenamePolicy.isSafeSegment("episode_1.mkv"))
    }

    @Test
    fun rejectsWindowsForbiddenCharactersButKeepsOrdinaryPunctuation() {
        // Colon would address an NTFS alternate data stream, not a file.
        for (name in listOf(
            "movie.mkv:hidden", "Movie: Part 2.mkv", "what?.mkv", "a*b.mkv",
            "a|b.mkv", "a<b.mkv", "a>b.mkv", "a\"b.mkv"
        )) {
            assertFalse(name, RemoteRenamePolicy.isSafeSegment(name))
        }
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "Movie: Part 2", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("Season 1", "Season?", true).error
        )
        for (name in listOf("Movie - Part 2.mkv", "Movie (2026) [1080p].mkv", "a+b_c.mkv", ".config")) {
            assertTrue(name, RemoteRenamePolicy.isSafeSegment(name))
        }
    }
}
