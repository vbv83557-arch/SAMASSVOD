package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Guards the single-scan validate() and the isDuplicate early exit in
 * RemoteRenamePolicy (P0-04, ported onto the current semantics): error
 * precedence (dots/trailing dot, then separator, then control character,
 * then unsafe segment character) and duplicate answers must match the
 * multi-scan reference on generated names.
 */
class RemoteRenameSingleScanTest {
    // Reference for the generated alphabet below, in the current order:
    // blank, dots-only/trailing dot, separator, control. The alphabet
    // contains no percent sign, reserved stem, or unsafe character, so
    // those later stages cannot fire on generated names.
    private fun referenceError(input: String): RemoteRenameError? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return RemoteRenameError.EMPTY
        if (trimmed.all { it == '.' } || trimmed.endsWith('.')) {
            return RemoteRenameError.INVALID_SEGMENT
        }
        if (trimmed.any { it == '/' || it == '\\' }) return RemoteRenameError.INVALID_SEPARATOR
        if (trimmed.any { it.code < 32 || it.code == 127 }) {
            return RemoteRenameError.INVALID_CONTROL_CHARACTER
        }
        return null
    }

    private fun referenceDuplicate(
        newName: String,
        currentName: String,
        existingNames: Set<String>
    ): Boolean = existingNames.any { existing ->
        existing.trim().equals(newName.trim(), ignoreCase = true) &&
            !existing.trim().equals(currentName.trim(), ignoreCase = true)
    }

    @Test
    fun validateErrorsMatchTwoScanReference() {
        val random = Random(63)
        val alphabet = listOf('a', 'B', '/', '\\', '\n', '\u0001', '\u007F', '.', ' ', 'ح', '1')
        repeat(2_000) {
            val name = (0 until random.nextInt(0, 10))
                .map { alphabet.random(random) }.joinToString("")
            assertEquals(
                "name=${name.toList()}",
                referenceError(name),
                RemoteRenamePolicy.validate("old.mkv", name, false).error
                    ?.takeIf { it != RemoteRenameError.UNCHANGED }
            )
        }
        // Separator after a control character still wins, as before.
        assertEquals(
            RemoteRenameError.INVALID_SEPARATOR,
            RemoteRenamePolicy.validate("old.mkv", "a\nb/c", false).error
        )
        // A percent-encoded separator also beats a control character.
        assertEquals(
            RemoteRenameError.INVALID_SEPARATOR,
            RemoteRenamePolicy.validate("old.mkv", "a\u0001%2Fb", false).error
        )
        // A separator lookalike is a separator, not merely unsafe.
        assertEquals(
            RemoteRenameError.INVALID_SEPARATOR,
            RemoteRenamePolicy.validate("old.mkv", "a\uFF0Fb", false).error
        )
        // Dots/trailing dot is decided before the separator scan.
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "/.", false).error
        )
        // Control (incl. the current C1 and invisible definitions) beats
        // an unsafe segment character; unsafe alone is a segment error.
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "a\u0085b", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "a\u200Bb", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_CONTROL_CHARACTER,
            RemoteRenamePolicy.validate("old.mkv", "a\u0001\uFF21", false).error
        )
        assertEquals(
            RemoteRenameError.INVALID_SEGMENT,
            RemoteRenamePolicy.validate("old.mkv", "\uFF21", false).error
        )
    }

    @Test
    fun isDuplicateMatchesReferenceIncludingCaseOnlyRename() {
        val random = Random(64)
        val names = listOf(
            "Show.mkv", "show.MKV", "Other.mkv", "SHOW.mkv", "x.txt",
            " Show.mkv ", "show.mkv ", " Other.mkv"
        )
        repeat(500) {
            val existing = names.shuffled(random).take(random.nextInt(0, 4)).toSet()
            val newName = names.random(random)
            val current = names.random(random)
            assertEquals(
                referenceDuplicate(newName, current, existing),
                RemoteRenamePolicy.isDuplicate(newName, current, existing)
            )
        }
        // Case/padding-only rename is never a duplicate of itself.
        assertFalse(
            RemoteRenamePolicy.isDuplicate(" show.MKV ", "Show.mkv", setOf("SHOW.mkv"))
        )
        assertTrue(
            RemoteRenamePolicy.isDuplicate("Other.mkv", "Show.mkv", setOf(" other.MKV "))
        )
    }
}
