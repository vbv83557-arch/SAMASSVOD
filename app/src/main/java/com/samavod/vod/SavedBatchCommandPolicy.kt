package com.samavod.vod

/**
 * Prompt 12 saved bulk-rename command canonicalisation outside
 * MainActivity, mirroring SavedWorkflowPolicy for batch_workflows.
 *
 * The editor only ever saves a trimmed non-blank name, a non-blank
 * pattern, mode 0..3 (prefix / suffix / find-and-replace / numbering),
 * and a second argument only for modes 2 and 3, but restore (and any
 * older/hand-edited row) stored every field raw and the rename path
 * compares literally:
 * - a mode outside 0..3 fell into the numbering else-branch, so a
 *   restored mode 99 silently renamed the selection to
 *   first + 01, 02, ... while its form hid the starting-number field;
 * - a blank find text (mode 2) makes replace("", second) insert the
 *   replacement between every character, and a blank numbering prefix
 *   (mode 3) renames everything to bare 01, 02, ...;
 * - a numbering start that is not a number silently became 1, a
 *   negative start printed "-5", "-4", ..., and Int.MAX_VALUE + index
 *   overflowed into negative numbers;
 * - a stale second argument under prefix/suffix was hidden in the
 *   form yet re-exported in every backup;
 * - a blank or duplicate restored name showed as an empty or
 *   indistinguishable row in the choose/manage lists.
 *
 * Canonical form mirrors the editor's invariants and fails inert: an
 * unknown mode or a blank pattern becomes an empty prefix, whose
 * preview changes nothing, instead of numbering or inserting text.
 * The pattern itself is untouched (a prefix may legitimately end with
 * a space); only the numbering start is parsed and clamped. Restore
 * additionally mints an identifiable unique name for blank/duplicate
 * names, exactly as restored automation rules already do; a blank
 * name read from an old row stays blank here because inventing one on
 * read would re-export a name the user never chose.
 */
internal object SavedBatchCommandPolicy {

    const val MAX_NUMBERING_START = 1_000_000_000

    fun canonical(command: SavedBatchCommand): SavedBatchCommand {
        val name = command.name.trim()
        if (command.mode !in 0..3 || command.first.isBlank()) {
            return command.copy(name = name, mode = 0, first = "", second = "")
        }
        val second = when (command.mode) {
            2 -> command.second
            3 -> canonicalNumberingStart(command.second)
            else -> ""
        }
        return command.copy(name = name, second = second)
    }

    private fun canonicalNumberingStart(raw: String): String {
        val parsed = raw.trim().toIntOrNull() ?: 1
        return parsed.coerceIn(0, MAX_NUMBERING_START).toString()
    }

    /**
     * Unique identifiable name for a restored command: the first
     * spelling is kept (trimmed), later folded collisions («أفلام» /
     * «افلام», or the same name twice from a merged backup) get
     * « 2», « 3», ... skipping taken suffixes, and a blank name gets a
     * fallback in the interface language instead of an empty row.
     * [takenFolded] accumulates across the restored set.
     */
    fun uniqueRestoredName(
        name: String,
        takenFolded: MutableSet<String>,
        arabic: Boolean = false
    ): String {
        val trimmed = name.trim().ifEmpty {
            if (arabic) "أمر مستعاد" else "Restored command"
        }
        var candidate = trimmed
        var suffix = 2
        while (foldedName(candidate) in takenFolded) {
            candidate = "$trimmed ${suffix++}"
        }
        takenFolded += foldedName(candidate)
        return candidate
    }

    // normalize already lowercases, folds Arabic variants, and
    // collapses/trims whitespace.
    private fun foldedName(name: String): String =
        VodMediaLibraryPolicy.normalize(name)
}
