package com.samavod.vod

import java.util.Locale

/**
 * Prompt 12 saved batch-workflow canonicalisation outside MainActivity.
 *
 * The editor only ever writes trimmed names, a bare lowercase extension,
 * renameMode -1..2, action NONE/COPY/MOVE, and an empty target for NONE,
 * but restore (and any older/hand-edited row) stored every field raw and
 * the run path compares literally:
 * - extension "*.MKV" / ".mkv" never equals a file's bare extension, so
 *   the workflow silently matched nothing;
 * - action "move" / " MOVE " is not "MOVE", so the run fell into its
 *   else branch and COPIED where the user asked to move, and an unknown
 *   action ("DELETE") also copied, to its target;
 * - COPY/MOVE with a blank target resolved the destination to "/",
 *   transferring into the account root;
 * - renameMode outside -1..2 kept names at run time but broke the
 *   editor spinner selection (mode + 1 into a 4-item adapter);
 * - a stale target under NONE was hidden on the card, re-exported in
 *   every backup, and reopened in the editor as if chosen.
 *
 * Canonical form mirrors the editor's invariants and fails inert:
 * a clear spelling of COPY/MOVE is honoured, anything unknown becomes
 * NONE (no transfer), a transfer without a target becomes NONE instead
 * of root, and an unknown rename mode becomes keep-names. A relative or
 * padded-segment target stays raw so preview still rejects it visibly
 * instead of canonicalisation redirecting a transfer. Rename arguments
 * are untouched: a prefix may legitimately end with a space.
 *
 * The editor also requires a non-blank name, but a restored blank name
 * showed as a card with no title at all and duplicate restored names
 * («أفلام» / «افلام» from a merged backup) as indistinguishable cards
 * whose preview/delete dialogs cannot be told apart. Restore mints an
 * identifiable unique name (see uniqueRestoredName), exactly as
 * restored automation rules and batch commands already do; unlike a
 * rule a workflow never runs on its own, so the invented name cannot
 * start a transfer -- every run still starts with a manual preview.
 * A blank name read from an old row stays blank in canonical(): only
 * restore mints the fallback, in the interface language.
 */
internal object SavedWorkflowPolicy {

    fun canonical(workflow: SavedWorkflow): SavedWorkflow {
        val action = when (workflow.action.trim().uppercase(Locale.ROOT)) {
            "COPY" -> "COPY"
            "MOVE" -> "MOVE"
            else -> "NONE"
        }
        val target = if (action == "NONE") {
            ""
        } else {
            OrganizationRuleEngine.canonicalRulePath(workflow.targetPath)
        }
        // A transfer with no destination must not resolve to "/".
        val safeAction = if (action != "NONE" && target.isBlank()) "NONE" else action
        return workflow.copy(
            name = workflow.name.trim(),
            extension = OrganizationRuleEngine.canonicalExtension(workflow.extension),
            containsText = OrganizationRuleEngine.canonicalContainsText(workflow.containsText),
            renameMode = if (workflow.renameMode in -1..2) workflow.renameMode else -1,
            action = safeAction,
            targetPath = if (safeAction == "NONE") "" else target
        )
    }

    /**
     * Unique identifiable name for a restored workflow: the first
     * spelling is kept (trimmed), later folded collisions get
     * « 2», « 3», ... skipping taken suffixes, and a blank name (or one
     * folding to the empty identity) gets a fallback in the interface
     * language instead of a titleless card. [takenFolded] accumulates
     * across the restored set and is folded here, so seeding it with
     * unfolded spellings still blocks duplicates.
     */
    fun uniqueRestoredName(
        name: String,
        takenFolded: MutableSet<String>,
        arabic: Boolean = false
    ): String {
        // A name that folds to the empty identity (diacritic- or
        // underscore-only) is as titleless as a blank one, so it mints
        // the same fallback instead of colliding on "".
        val trimmed = name.trim().takeIf { foldedName(it).isNotEmpty() }
            ?: if (arabic) "أمر جماعي مستعاد" else "Restored workflow"
        // Fold the seeded set here too: a caller that seeded unfolded
        // spellings must not get the duplicate back unsuffixed.
        val foldedTaken = takenFolded.mapTo(mutableSetOf()) { foldedName(it) }
        var candidate = trimmed
        var suffix = 2
        while (foldedName(candidate) in foldedTaken) {
            candidate = "$trimmed ${suffix++}"
        }
        takenFolded += foldedName(candidate)
        return candidate
    }

    // normalize already lowercases, folds Arabic variants, and
    // collapses/trims whitespace.
    private fun foldedName(name: String): String =
        VodEpisodeBrowser.normalize(name)
}
