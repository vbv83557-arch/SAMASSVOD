package com.samavod.vod

internal enum class RemoteRenameError {
    EMPTY,
    INVALID_SEGMENT,
    INVALID_SEPARATOR,
    INVALID_CONTROL_CHARACTER,
    UNCHANGED
}

internal data class RemoteRenameValidation(
    val name: String? = null,
    val error: RemoteRenameError? = null
)

/** Applies client-safe filename checks while leaving server-specific rules to OpenList. */
internal object RemoteRenamePolicy {
    fun validate(currentName: String, rawName: String, isDirectory: Boolean): RemoteRenameValidation {
        val input = rawName.trim()
        if (input.isBlank()) return RemoteRenameValidation(error = RemoteRenameError.EMPTY)
        if (isDotsOnly(input) || input.endsWith('.')) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEGMENT)
        }
        // Single scan for the separator and the char-level control checks
        // (ported from the deferred p0 patch, generalized to the current
        // definitions): both flags are collected before deciding, so the
        // error precedence is unchanged -- a separator (or a
        // percent-encoded one) anywhere still beats a control character
        // anywhere, which still beats an unsafe segment character below.
        // The remaining control predicates are contextual or code-point
        // scans (orphan variation selectors, unpaired surrogates, blank
        // fillers, invisible formats, Unicode spaces, supplementary
        // format controls); they stay as the exact hasControlCharacter
        // decomposition below rather than being duplicated into this loop.
        var hasSeparator = false
        var hasPrimaryControl = false
        for (char in input) {
            if (isSeparator(char)) hasSeparator = true
            else if (isControlCharacter(char) || char.isInvisibleNameControl() || isNoncharacter(char)) {
                hasPrimaryControl = true
            }
        }
        if (hasSeparator || hasPercentEncodedSeparator(input)) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEPARATOR)
        }
        if (hasPrimaryControl ||
            hasBlankFillerCharacter(input) ||
            hasInvisibleFormatCharacter(input) ||
            hasInvisibleOperatorOrDeprecatedFormat(input) ||
            hasOrphanVariationSelector(input) ||
            hasSupplementaryFormatControl(input) ||
            hasUnicodeSpace(input) ||
            hasUnpairedSurrogate(input)
        ) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_CONTROL_CHARACTER)
        }
        if (hasUnsafeSegmentCharacter(input)) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEGMENT)
        }

        val extension = extensionOf(currentName, isDirectory)
        val normalized = if (extension != null && !input.endsWith(".$extension", ignoreCase = true)) {
            "$input.$extension"
        } else {
            input
        }
        if (isReservedDeviceName(normalized) || utf8ByteLength(normalized) > MAX_SEGMENT_UTF8_BYTES) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEGMENT)
        }
        // Canonical name identity (P12): a current name listed padded
        // (" old.txt ") renamed to its trimmed twin is unchanged, not a
        // rename. Case-only renames stay allowed, as before.
        if (normalized == currentName.trim()) return RemoteRenameValidation(error = RemoteRenameError.UNCHANGED)
        return RemoteRenameValidation(name = normalized)
    }

    fun isSafeSegment(name: String): Boolean =
        name.isNotBlank() &&
            name == name.trim() &&
            !name.endsWith('.') &&
            !isDotsOnly(name) &&
            name.none { isSeparator(it) } &&
            !hasPercentEncodedSeparator(name) &&
            !hasControlCharacter(name) &&
            !hasUnsafeSegmentCharacter(name) &&
            !isReservedDeviceName(name) &&
            utf8ByteLength(name) <= MAX_SEGMENT_UTF8_BYTES

    private fun hasControlCharacter(name: String): Boolean =
        name.any { isControlCharacter(it) || it.isInvisibleNameControl() || isNoncharacter(it) } ||
            hasBlankFillerCharacter(name) ||
            hasInvisibleFormatCharacter(name) ||
            hasInvisibleOperatorOrDeprecatedFormat(name) ||
            hasOrphanVariationSelector(name) ||
            hasSupplementaryFormatControl(name) ||
            hasUnicodeSpace(name) ||
            hasUnpairedSurrogate(name)

    private fun hasUnsafeSegmentCharacter(name: String): Boolean =
        hasArabicPresentationForm(name) ||
            hasCjkCompatibilityIdeograph(name) ||
            hasCjkCompatibilityIdeographSupplement(name) ||
            hasEnclosedCjkOrSquareAbbreviation(name) ||
            hasFullwidthAscii(name) ||
            hasHalfwidthOrFullwidthForm(name) ||
            startsWithCombiningMark(name) ||
            hasAlphabeticPresentationForm(name) ||
            hasNfkcFoldedAlphanumeric(name) ||
            hasNumberFormOrSuperSubscript(name) ||
            hasPrivateUseCharacter(name) ||
            hasReplacementCharacter(name) ||
            hasSmallFormVariant(name) ||
            hasVerticalOrCjkCompatibilityForm(name) ||
            hasWindowsForbiddenCharacter(name)

/**
     * Arabic Presentation Forms-A/B (U+FB50..U+FDFF, U+FE70..U+FEFF) are
     * isolated/initial/medial/final glyph variants left over from legacy
     * Arabic encodings. They render as the ordinary Arabic letters and
     * fold to them under NFKC (U+FEB3 -> U+0633, U+FE8D -> U+0627,
     * the Allah ligature U+FDF2 -> U+0627 U+0644 U+0644 U+0647), which
     * some backends and clients apply. A name using one can therefore
     * look like, or collapse onto, an existing plain-Arabic sibling the
     * literal conflict check never saw, and a move would then delete the
     * source against an unconfirmed destination. Both blocks fail
     * closed whole (their unassigned points have no stable rendering
     * either) until the item is renamed explicitly; ordinary Arabic
     * letters (U+0600 block) and ASCII stay allowed. This extends the
     * Alphabetic Presentation Forms slice (U+FB00..U+FB4F) to the two
     * Arabic blocks that follow it.
     */
    fun hasArabicPresentationForm(name: String): Boolean =
        name.any { it.code in 0xFB50..0xFDFF || it.code in 0xFE70..0xFEFF }


    /**
     * Invisible characters that make a name display as a different name:
     * bidi embeddings/overrides (U+202A..U+202E, the classic extension
     * spoof), bidi isolates (U+2066..U+2069), zero-width space (U+200B,
     * visually identical twin of an existing sibling), word joiner
     * (U+2060) and BOM (U+FEFF). Legitimate script marks stay allowed:
     * ZWNJ/ZWJ (U+200C/U+200D, needed in Persian/Arabic-script names)
     * and LRM/RLM (U+200E/U+200F).
     */
    private fun Char.isInvisibleNameControl(): Boolean =
        code == 0x200B || code == 0x2060 || code == 0xFEFF ||
            code in 0x202A..0x202E || code in 0x2066..0x2069


    /**
     * Glyphs that render as blank space but are not whitespace, so a name made
     * only of them looks empty yet passes [String.isNotBlank], and twins that
     * differ only by one collapse visually at the destination: Hangul fillers
     * (U+115F, U+1160, U+3164, U+FFA0), the Mongolian vowel separator
     * (U+180E, now a format character) and the Braille blank (U+2800).
     */
    internal fun hasBlankFillerCharacter(name: String): Boolean =
        name.any { it.code in BLANK_FILLER_CODES }


    private val BLANK_FILLER_CODES = setOf(0x115F, 0x1160, 0x180E, 0x2800, 0x3164, 0xFFA0)


    /**
     * C0 controls, DEL, and the C1 range U+0080..U+009F. C1 was previously
     * accepted: NEL (U+0085) is a line break to some backends/log viewers and
     * CSI (U+009B) starts a terminal escape sequence, so a transferred or
     * renamed item could forge log lines or hide its real name even though
     * the equivalent C0 characters were already rejected.
     */
    internal fun isControlCharacter(char: Char): Boolean =
        char.code < 32 || char.code == 127 || char.code in 0x80..0x9F


    /**
     * CJK Compatibility Ideographs (U+F900..U+FAFF) are duplicate
     * encodings of ordinary unified ideographs: 460 of the 512
     * points fold under NFKC (and canonically) onto a plain twin
     * (U+F900 -> U+8C48, U+F901 -> U+66F4, U+F902 -> U+8ECA),
     * which some backends and clients apply. A name using one can
     * collapse onto an existing plain sibling that the literal
     * conflict check never saw, and a move would then delete the
     * source against an unconfirmed destination. The range fails
     * closed (its unassigned points have no stable rendering
     * either) until the item is renamed explicitly; ordinary
     * kanji/hanzi, katakana, Arabic and ASCII stay allowed.
     * (Enclosed CJK U+3200..U+33FF is a sibling slice; this
     * block was still open.)
     */
    fun hasCjkCompatibilityIdeograph(name: String): Boolean =
        name.any { it.code in 0xF900..0xFAFF }


    /**
     * CJK Compatibility Ideographs Supplement (U+2F800..U+2FA1F) are
     * duplicate encodings of ordinary unified ideographs: 542 of the
     * 544 points fold under NFKC (and canonically) onto a plain twin
     * (U+2F800 -> U+4E3D, U+2F801 -> U+4E38, U+2F804 -> U+4F60),
     * which some backends and clients apply. A name using one can
     * collapse onto an existing plain sibling that the literal
     * conflict check never saw, and a move would then delete the
     * source against an unconfirmed destination. The range fails
     * closed (its unassigned points have no stable rendering
     * either) until the item is renamed explicitly; ordinary
     * kanji/hanzi, katakana, Arabic and ASCII stay allowed.
     * (BMP compatibility ideographs U+F900..U+FAFF are a sibling
     * slice; this supplementary block was still open.) Checked by
     * code point, since these are surrogate pairs in UTF-16.
     */
    fun hasCjkCompatibilityIdeographSupplement(name: String): Boolean {
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            if (codePoint in 0x2F800..0x2FA1F) return true
            index += Character.charCount(codePoint)
        }
        return false
    }


    fun isDotsOnly(name: String): Boolean = name.isNotEmpty() && name.all { it == '.' }


    /**
     * Enclosed CJK Letters and Months plus CJK Compatibility
     * (U+3200..U+33FF) fold under NFKC, which some backends and
     * clients apply: parenthesized ideographs (U+3231 -> "(株)"),
     * square abbreviations (U+338F -> "kg", U+33A1 -> "m2",
     * U+3300 -> "アパート") and era names (U+32FF -> "令和").
     * A name using one can collapse onto an existing plain sibling
     * that the literal conflict check never saw, and a move would
     * then delete the source against an unconfirmed destination.
     * The range fails closed (its unassigned points have no stable
     * rendering either) until the item is renamed explicitly;
     * ordinary kanji, katakana, Arabic and ASCII stay allowed.
     * (Enclosed alphanumerics U+2460..U+24FF and U+1F100..U+1F1E5
     * are sibling slices; this block was still open.)
     */
    fun hasEnclosedCjkOrSquareAbbreviation(name: String): Boolean =
        name.any { it.code in 0x3200..0x33FF }


    /**
     * Fullwidth ASCII (U+FF01..U+FF5E) renders as a wide twin of the plain
     * ASCII character and folds to it under NFKC, which some backends and
     * clients apply. A name using it (e.g. a fullwidth "movie.mkv") can
     * therefore look like, or collapse onto, an existing ASCII sibling the
     * literal conflict check never saw, and a move would then delete the
     * source against an unconfirmed destination. Fail closed until the
     * item is renamed explicitly. (The fullwidth separators U+FF0F/U+FF3C
     * inside this range were already covered as separator lookalikes.)
     */
    fun hasFullwidthAscii(name: String): Boolean =
        name.any { it.code in 0xFF01..0xFF5E }


    /**
     * The tail of the Halfwidth and Fullwidth Forms block
     * (U+FF5F..U+FFEF) folds under NFKC, which some backends and
     * clients apply: halfwidth katakana (U+FF76 -> U+30AB), halfwidth
     * hangul jamo compose into syllables, U+FF61 -> U+3002, and the
     * fullwidth signs U+FFE5 -> U+00A5. A name using one can collapse
     * onto an existing plain sibling that the literal conflict check
     * never saw, and a move would then delete the source against an
     * unconfirmed destination. The range fails closed (its unassigned
     * points have no stable rendering either) until the item is
     * renamed explicitly; ordinary katakana, hangul, Arabic and ASCII
     * stay allowed. (U+FF01..U+FF5E fullwidth ASCII is a sibling
     * slice; together they close the block.)
     */
    fun hasHalfwidthOrFullwidthForm(name: String): Boolean =
        name.any { it.code in 0xFF5F..0xFFEF }


    /**
     * Invisible format characters with no legitimate filename use: soft hyphen,
     * combining grapheme joiner, interlinear annotation anchors, object
     * replacement, and the deprecated tag characters. Backends may strip or
     * fold them, collapsing visually identical names onto one destination the
     * conflict check never saw. Variation selectors stay allowed (emoji
     * presentation), as do ZWNJ/ZWJ and LRM/RLM.
     */
    internal fun hasInvisibleFormatCharacter(name: String): Boolean {
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            if (codePoint == 0x00AD || codePoint == 0x034F ||
                codePoint in 0xFFF9..0xFFFC ||
                codePoint == 0xE0001 || codePoint in 0xE0020..0xE007F
            ) {
                return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }


    /**
     * Invisible mathematical operators (U+2061..U+2064) and the deprecated
     * format controls (U+206A..U+206F) render as nothing and have no
     * legitimate use in a filename. A name carrying one is a visual twin of
     * the same name without it, so a destination conflict check comparing
     * exact strings never sees the sibling it may collapse onto when a
     * backend or another client strips or folds these code points; on a
     * move the source would then be deleted against an unconfirmed target.
     * Legitimate joiners and marks (ZWNJ/ZWJ, LRM/RLM) are not in these
     * ranges and stay allowed.
     */
    fun hasInvisibleOperatorOrDeprecatedFormat(name: String): Boolean =
        name.any { it.code in 0x2061..0x2064 || it.code in 0x206A..0x206F }


    /**
     * A name opening with a combining mark (e.g. U+0301, Arabic tanwin U+064B)
     * has no base character: it renders attached to whatever precedes it in a
     * listing, so two distinct destination names can look identical and a
     * backend that strips or reorders the orphan mark collapses them onto one
     * file the conflict check never saw. Marks after a real letter stay legal.
     */
    fun startsWithCombiningMark(name: String): Boolean {
        if (name.isEmpty()) return false
        return when (Character.getType(name.codePointAt(0)).toByte()) {
            Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.COMBINING_SPACING_MARK -> true
            else -> false
        }
    }


    /**
     * Alphabetic Presentation Forms (U+FB00..U+FB4F) are ligatures and
     * presentation variants — Latin ﬀ/ﬁ/ﬂ/ﬃ/ﬄ/ﬅ/ﬆ, Armenian ligatures,
     * Hebrew presentation forms — that render as, and fold under NFKC to,
     * the plain letter sequence ("ﬁlm.mkv" folds to "film.mkv"). Some
     * backends and clients apply that folding, so a name using one can
     * look like, or collapse onto, an existing plain sibling the literal
     * conflict check never saw, and a move would then delete the source
     * against an unconfirmed destination. The whole block fails closed
     * (its unassigned points have no stable rendering either) until the
     * item is renamed explicitly; ordinary Latin, Armenian, Hebrew, and
     * Arabic letters outside the block stay allowed.
     */
    fun hasAlphabeticPresentationForm(name: String): Boolean =
        name.any { it.code in 0xFB00..0xFB4F }


    // ext4/NTFS/APFS cap one path component at 255 UTF-8 bytes; a longer
    // name is rejected or silently truncated by the destination backend,
    // which can collapse two distinct siblings onto one target that the
    // conflict check never saw (and a move then deletes the source).
    const val MAX_SEGMENT_UTF8_BYTES = 255


    fun utf8ByteLength(name: String): Int = name.toByteArray(Charsets.UTF_8).size


    /**
     * Mathematical alphanumeric symbols (U+1D400..U+1D7FF) and enclosed
     * alphanumerics (U+2460..U+24FF, U+1F100..U+1F1E5) render as styled
     * twins of plain letters/digits and fold to them under NFKC, which
     * some backends and clients apply. A name using one (e.g. a bold-math
     * or circled "movie1.mkv") can therefore look like, or collapse onto,
     * an existing plain sibling the literal conflict check never saw, and
     * a move would then delete the source against an unconfirmed
     * destination. Fail closed until the item is renamed explicitly.
     * Regional indicators (U+1F1E6..U+1F1FF, flags) and ordinary emoji
     * just outside these ranges stay allowed.
     */
    fun hasNfkcFoldedAlphanumeric(name: String): Boolean {
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            if (codePoint in 0x2460..0x24FF ||
                codePoint in 0x1D400..0x1D7FF ||
                codePoint in 0x1F100..0x1F1E5
            ) {
                return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }


    /**
     * Unicode noncharacters (U+FDD0..U+FDEF and any code point ending in
     * FFFE/FFFF, whose low surrogate is U+DFFE/U+DFFF) are permanently
     * unassigned: some backends strip or reject them, so two distinct
     * names could collapse onto one destination the conflict check never
     * saw. They have no legitimate use in a file name.
     */
    private fun isNoncharacter(char: Char): Boolean =
        char.code in 0xFDD0..0xFDEF || char.code == 0xFFFE || char.code == 0xFFFF ||
            char.code == 0xDFFE || char.code == 0xDFFF


    /**
     * Number Forms (U+2150..U+218F: vulgar fractions and Roman
     * numerals) and Superscripts/Subscripts (U+2070..U+209C) are
     * presentation duplicates of plain digits and letters: 49 of
     * 64 and 42 of 45 points fold under NFKC, which some backends
     * and clients apply (U+2153 -> '1/3' with fraction slash,
     * U+216B -> 'XII', U+2074 -> '4', U+2081 -> '1', U+2099 -> 'n').
     * A name using one can look like, or collapse onto, a plain
     * sibling the literal conflict check never saw, and a move
     * would then delete the source against an unconfirmed
     * destination. Both blocks fail closed until the item is
     * renamed explicitly; ordinary digits, fractions written with
     * '/', Roman numerals in ASCII, Arabic and ASCII stay allowed.
     */
    fun hasNumberFormOrSuperSubscript(name: String): Boolean =
        name.any { it.code in 0x2070..0x209C || it.code in 0x2150..0x218F }


    /**
     * A variation selector (U+FE00..U+FE0F, U+E0100..U+E01EF) only changes the
     * glyph of the character before it; Mongolian free variation selectors
     * (U+180B..U+180D, U+180F) do the same after a Mongolian letter. With no
     * such base -- at the start, after ASCII/whitespace, or after another
     * selector -- it renders as nothing, so the name is a visual twin of the
     * name without it and a backend that strips it collapses both onto one
     * destination the conflict check never saw. Legitimate sequences stay:
     * emoji presentation (heart + U+FE0F), keycaps (digit, hash or star + U+FE0F +
     * U+20E3), ideographic variation after a CJK character, and Mongolian
     * free variation after a Mongolian letter.
     */
    private fun hasOrphanVariationSelector(name: String): Boolean {
        var previous = -1
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            val nextIndex = index + Character.charCount(codePoint)
            val next = if (nextIndex < name.length) Character.codePointAt(name, nextIndex) else -1
            val orphan = when {
                codePoint in 0xFE00..0xFE0F || codePoint in 0xE0100..0xE01EF ->
                    previous == -1 || previous in 0xFE00..0xFE0F ||
                        previous in 0xE0100..0xE01EF || Character.isWhitespace(previous) ||
                        (previous < 128 &&
                            !(codePoint == 0xFE0F && next == 0x20E3 &&
                                (previous in '0'.code..'9'.code || previous == '#'.code || previous == '*'.code)))
                codePoint in 0x180B..0x180D || codePoint == 0x180F ->
                    previous !in 0x1800..0x18AA
                else -> false
            }
            if (orphan) return true
            previous = codePoint
            index = nextIndex
        }
        return false
    }


    // A percent-encoded separator ("%2F", "%5C", "%00") or dot segment
    // ("%2e%2e") is not a literal '/' or "..", so it used to pass; a backend
    // that URL-decodes the path segment turns it into a separator/traversal
    // the conflict check never saw, and the source is still deleted on move.
    // Ordinary percent signs ("%20", "100%.mkv") stay accepted.
    fun hasPercentEncodedSeparator(name: String): Boolean {
        if ('%' !in name) return false
        val decoded = StringBuilder(name.length)
        var i = 0
        while (i < name.length) {
            val hex = if (name[i] == '%' && i + 2 < name.length) name.substring(i + 1, i + 3) else null
            val code = hex?.takeIf { h -> h.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } }?.toIntOrNull(16)
            if (code == null) {
                decoded.append(name[i]); i++
            } else {
                if (code == '/'.code || code == '\\'.code || code == 0) return true
                decoded.append(code.toChar()); i += 3
            }
        }
        val value = decoded.toString()
        return value == "." || value == ".."
    }


    /**
     * Private Use code points (U+E000..U+F8FF, U+F0000..U+FFFFD and
     * U+100000..U+10FFFD) have no standard glyph: they render as tofu or
     * blank depending on the font, and some backends strip or fold them.
     * Two names differing only by one can therefore look identical in the
     * UI or collapse onto one destination the literal conflict check never
     * saw, and a move would then delete the source against an unconfirmed
     * destination. Fail closed until the item is renamed explicitly.
     */
    fun hasPrivateUseCharacter(name: String): Boolean {
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            if (codePoint in 0xE000..0xF8FF ||
                codePoint in 0xF0000..0xFFFFD ||
                codePoint in 0x100000..0x10FFFD
            ) {
                return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }


    /**
     * U+FFFD is not a name character anyone chose: it is the marker a decoder
     * substitutes for bytes it could not decode. A name already carrying it has
     * lost information — distinct original names collapse onto the same
     * replacement-character name — so transferring or renaming it can land on
     * a sibling the literal conflict check never saw, and a move would then
     * delete the source against an unconfirmed destination. Fail closed until
     * the item is renamed explicitly to a decodable name.
     */
    fun hasReplacementCharacter(name: String): Boolean = name.any { it == '\uFFFD' }


    /**
     * Windows-backed destinations (SMB/local/OneDrive-style drivers behind
     * OpenList) reserve device stems regardless of extension: creating
     * `CON.mkv` there fails or aliases the console device instead of making
     * a file, so a transfer could report success, verify nothing real, and
     * delete the source on move. Fail closed before touching either side.
     */
    fun isReservedDeviceName(name: String): Boolean {
        val stem = name.substringBefore('.').trimEnd(' ', '.').uppercase()
        return stem in RESERVED_DEVICE_STEMS
    }


    private val RESERVED_DEVICE_STEMS: Set<String> = buildSet {
        addAll(listOf("CON", "PRN", "AUX", "NUL", "CONIN$", "CONOUT$"))
        for (n in 1..9) {
            add("COM$n")
            add("LPT$n")
        }
        // Windows also treats superscript digits as the same devices.
        addAll(listOf("COM\u00B9", "COM\u00B2", "COM\u00B3", "LPT\u00B9", "LPT\u00B2", "LPT\u00B3"))
    }


    // Fullwidth solidus/reverse solidus fold to '/' and '\' under NFKC
    // normalization some backends apply, and the math slash variants are
    // folded by other clients; any of them inside one segment can turn a
    // single name into a nested path that escapes the destination folder
    // or lands on a sibling the conflict check never saw.
    internal fun isSeparator(char: Char): Boolean =
        char == '/' || char == '\\' ||
            char == '\uFF0F' || char == '\uFF3C' ||
            char == '\u2044' || char == '\u2215' ||
            char == '\u29F5' || char == '\u29F8'


    /**
     * Small Form Variants (U+FE50..U+FE6F) are miniature punctuation
     * left over from legacy CJK encodings. They render as the ordinary
     * ASCII punctuation and fold to it under NFKC, which some backends
     * and clients apply: U+FE52 -> '.', U+FE63 -> '-', U+FE6B -> '@',
     * and crucially U+FE68 -> '\', a path separator. A name using one
     * can therefore look like, or collapse onto, an existing plain
     * sibling (or gain a separator) that the literal conflict check
     * never saw, and a move would then delete the source against an
     * unconfirmed destination. The whole block fails closed (its
     * unassigned points have no stable rendering either) until the
     * item is renamed explicitly; ordinary punctuation, Arabic and
     * ASCII stay allowed.
     */
    fun hasSmallFormVariant(name: String): Boolean =
        name.any { it.code in 0xFE50..0xFE6F }


    /**
     * Supplementary-plane format controls (category Cf, default-ignorable):
     * Egyptian hieroglyph joiners/enclosures (U+13430..U+1343F), shorthand
     * format controls (U+1BCA0..U+1BCA3), and musical begin/end beam, tie,
     * slur, and phrase marks (U+1D173..U+1D17A). They render as nothing on
     * their own and have no legitimate filename use, so a name carrying one
     * is a visual twin of the name without it; a backend or client that
     * strips or folds it collapses both onto one destination the conflict
     * check never saw. The visible symbols themselves (hieroglyphs, musical
     * notation) stay allowed.
     */
    internal fun hasSupplementaryFormatControl(name: String): Boolean {
        var index = 0
        while (index < name.length) {
            val codePoint = Character.codePointAt(name, index)
            if (codePoint in 0x13430..0x1343F ||
                codePoint in 0x1BCA0..0x1BCA3 ||
                codePoint in 0x1D173..0x1D17A
            ) {
                return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }


    /**
     * Non-ASCII space separators (NBSP, ogham/en/em spaces, narrow NBSP,
     * medium mathematical space, ideographic space) and line/paragraph
     * separators render like an ordinary space or break, so a name made only
     * of them looks blank and twins differing only by one collapse visually
     * onto one destination the conflict check cannot see. Some backends also
     * fold them to a plain space, landing on an existing sibling. The plain
     * ASCII space stays legal.
     */
    internal fun hasUnicodeSpace(name: String): Boolean = name.any { ch ->
        ch.code == 0x00A0 || ch.code == 0x1680 || ch.code in 0x2000..0x200A ||
            ch.code == 0x2028 || ch.code == 0x2029 || ch.code == 0x202F ||
            ch.code == 0x205F || ch.code == 0x3000
    }


    /**
     * A lone surrogate (from a malformed JSON listing, e.g. "\ud800") has no
     * UTF-8 encoding: encoders substitute '?' or U+FFFD, so two distinct
     * source names can collapse onto one destination name the conflict check
     * never saw, and a move would then delete the source. Valid surrogate
     * pairs (emoji, supplementary-plane letters) stay allowed.
     */
    internal fun hasUnpairedSurrogate(value: String): Boolean {
        var index = 0
        while (index < value.length) {
            val char = value[index]
            when {
                char.isHighSurrogate() -> {
                    if (index + 1 >= value.length || !value[index + 1].isLowSurrogate()) return true
                    index += 2
                }
                char.isLowSurrogate() -> return true
                else -> index++
            }
        }
        return false
    }


    /**
     * Vertical Forms (U+FE10..U+FE1F) and CJK Compatibility Forms
     * (U+FE30..U+FE4F) are presentation duplicates of ordinary
     * punctuation: 40 of their 48 points fold under NFKC, which
     * some backends and clients apply (U+FE10 -> ',', U+FE13 -> ':',
     * U+FE19 -> '...', U+FE30 -> '..', U+FE33/U+FE34 -> '_',
     * U+FE35 -> '('). A name using one can look like, or collapse
     * onto, a plain sibling the literal conflict check never saw,
     * and a move would then delete the source against an
     * unconfirmed destination. Both blocks fail closed (their
     * unassigned points have no stable rendering either) until the
     * item is renamed explicitly; ordinary punctuation, CJK text,
     * Arabic and ASCII stay allowed. (Small Form Variants
     * U+FE50..U+FE6F are a sibling slice; these two blocks were
     * still open.)
     */
    fun hasVerticalOrCjkCompatibilityForm(name: String): Boolean =
        name.any { it.code in 0xFE10..0xFE1F || it.code in 0xFE30..0xFE4F }


    // Characters Windows/SMB/NTFS forbid in a name segment. A colon is the
    // dangerous one: on NTFS/SMB "movie.mkv:hidden" addresses an alternate
    // data stream of movie.mkv instead of a file of its own, so a transfer
    // can report success while creating nothing verifiable and the source
    // is then deleted on move. < > " | ? * likewise fail late or act as
    // wildcards/redirection on those backends while passing a Linux source.
    private val WINDOWS_FORBIDDEN = setOf('<', '>', ':', '"', '|', '?', '*')


    fun hasWindowsForbiddenCharacter(name: String): Boolean =
        name.any { it in WINDOWS_FORBIDDEN }


    fun isDuplicate(newName: String, currentName: String, existingNames: Set<String>): Boolean {
        val newTrimmed = newName.trim()
        val currentTrimmed = currentName.trim()
        // When the new name only differs from the current one by case or
        // padding, every existing name equal to it is also equal to the
        // current name, so the scan below could never return true.
        if (newTrimmed.equals(currentTrimmed, ignoreCase = true)) return false
        return existingNames.any { existing ->
            // A padded existing listing (" new.txt ") is the same name as
            // the trimmed target; a padded current listing is still self.
            val existingTrimmed = existing.trim()
            existingTrimmed.equals(newTrimmed, ignoreCase = true) &&
                !existingTrimmed.equals(currentTrimmed, ignoreCase = true)
        }
    }

    private fun extensionOf(rawName: String, isDirectory: Boolean): String? {
        if (isDirectory) return null
        // A padded current name ("old.txt ") has extension "txt", never
        // "txt " appended onto the new name.
        val name = rawName.trim()
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot == name.lastIndex) return null
        return name.substring(dot + 1)
    }
}
