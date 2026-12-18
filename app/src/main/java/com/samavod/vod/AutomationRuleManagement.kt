package com.samavod.vod

/**
 * Prompt 12 rule management outside MainActivity: priority reordering that
 * always changes the visible order, plus the bilingual state wording for a
 * rule card. MainActivity only wires buttons to [move] and persists the
 * returned rules with ScanDatabase.updateAutomationRule.
 *
 * The previous wiring nudged priority by ±1 with no bound: when the
 * neighbour's priority differed by more than one (or tied and won the
 * name tie-break in [OrganizationRuleEngine.ordered]) a press visibly did
 * nothing, and repeated presses drifted priorities without limit.
 */
internal object AutomationRuleManagement {

    enum class Direction { UP, DOWN }

    /**
     * Rules whose priority must be persisted after moving [ruleId] one step
     * in the visible ([OrganizationRuleEngine.ordered]) order, or an empty
     * list when the move is impossible (already first/last, unknown id).
     *
     * The whole list is renormalised to priorities size..1 in visible
     * order, so every press swaps exactly one neighbour, priorities stay
     * bounded and distinct, and the name/id tie-break can never undo a
     * user's reorder. Only rules whose priority actually changes are
     * returned, so persisting them is a handful of row updates.
     */
    fun move(rules: List<AutomationRule>, ruleId: Long, direction: Direction): List<AutomationRule> {
        val ordered = OrganizationRuleEngine.ordered(rules)
        val index = ordered.indexOfFirst { it.id == ruleId }
        if (index < 0) return emptyList()
        val target = when (direction) {
            Direction.UP -> index - 1
            Direction.DOWN -> index + 1
        }
        if (target !in ordered.indices) return emptyList()
        val reordered = ordered.toMutableList()
        val moved = reordered.removeAt(index)
        reordered.add(target, moved)
        return reordered.mapIndexedNotNull { position, rule ->
            val priority = reordered.size - position
            if (rule.priority == priority) null else rule.copy(priority = priority)
        }
    }

    /** Whether the move button for [ruleId] should be enabled at all. */
    fun canMove(rules: List<AutomationRule>, ruleId: Long, direction: Direction): Boolean {
        val ordered = OrganizationRuleEngine.ordered(rules)
        val index = ordered.indexOfFirst { it.id == ruleId }
        if (index < 0) return false
        return when (direction) {
            Direction.UP -> index > 0
            Direction.DOWN -> index < ordered.lastIndex
        }
    }

    // Rule-card wording. The card previously showed English state text
    // ("Enabled • Priority 3") even in the Arabic interface.
    fun stateLabel(arabic: Boolean, enabled: Boolean): String =
        if (arabic) if (enabled) "مفعّلة" else "معطّلة"
        else if (enabled) "Enabled" else "Disabled"

    // Live priority domain: restore renormalises to size..1 and move()
    // to size..1, but the editor's free numeric field and the old ±1
    // buttons stored raw values, so a rule could sit at -5 (card prints
    // "Priority -5", export carries it, restore then silently rewrites
    // it) or at Int.MAX_VALUE, where one more +1 press overflows to
    // Int.MIN_VALUE and drops the rule from first to last. Clamp to
    // 0..MAX_PRIORITY on save/update/read: 0 is the editor default and
    // the floor restore/move already imply, and the cap is far above
    // any real rule count while keeping ±1 far from overflow. Only
    // hand-typed extremes beyond the cap tie with each other.
    const val MAX_PRIORITY = 1_000_000

    fun canonicalPriority(raw: Int): Int = raw.coerceIn(0, MAX_PRIORITY)

    fun priorityLabel(arabic: Boolean, priority: Int): String =
        if (arabic) "الأولوية ${canonicalPriority(priority)}"
        else "Priority ${canonicalPriority(priority)}"

    fun moveUpDescription(arabic: Boolean, ruleName: String): String =
        if (arabic) "رفع أولوية قاعدة $ruleName" else "Raise priority of rule $ruleName"

    fun moveDownDescription(arabic: Boolean, ruleName: String): String =
        if (arabic) "خفض أولوية قاعدة $ruleName" else "Lower priority of rule $ruleName"

    fun toggleLabel(arabic: Boolean, enabled: Boolean): String =
        if (arabic) if (enabled) "تعطيل" else "تفعيل"
        else if (enabled) "Disable" else "Enable"

    /**
     * A copy of rule [ruleId] ready for ScanDatabase.saveAutomationRule,
     * or null when the id is unknown. Until now the only way to reuse a
     * rule's conditions was retyping every field in the editor.
     *
     * The copy is deliberately inert: disabled (a duplicated MOVE rule
     * must not act, and two enabled copies would double-run the same
     * conditions, before the user reviews and enables it), with no run
     * history of its own, and id 0 so saving inserts a new row instead
     * of overwriting the original. Conditions, target and account carry
     * over unchanged and the priority is clamped to the canonical
     * domain, so it lands next to the original in the visible order
     * without carrying a raw extreme (Int.MAX_VALUE) into the new row.
     * The name is made unique against [rules]
     * («نسخة من X», then «نسخة من X 2», …) so repeated duplicates never
     * produce indistinguishable cards. A blank (or diacritic-only)
     * original name has nothing to copy, so the base names a generic
     * rule instead of minting a bare «Copy of ».
     */
    fun duplicate(rules: List<AutomationRule>, ruleId: Long, arabic: Boolean): AutomationRule? {
        val original = rules.firstOrNull { it.id == ruleId } ?: return null
        val originalName = canonicalRuleName(original.name)
            .takeIf { foldedName(it).isNotEmpty() }
            ?: if (arabic) "قاعدة" else "rule"
        val base = if (arabic) "نسخة من $originalName" else "Copy of $originalName"
        val taken = rules.map { foldedName(it.name) }.toSet()
        var name = base
        var suffix = 2
        while (foldedName(name) in taken) {
            name = "$base ${suffix++}"
        }
        return original.copy(
            id = 0L,
            name = name,
            enabled = false,
            priority = canonicalPriority(original.priority),
            lastRunAtMillis = null,
            lastResult = ""
        )
    }

    fun duplicateLabel(arabic: Boolean): String =
        if (arabic) "تكرار" else "Duplicate"

    /**
     * Prompt 12 editor guard: [duplicate] already refuses to mint a
     * second card with the same name, but the editor itself happily
     * saved two rules both called «أفلام» — indistinguishable cards,
     * and preview/run results the user cannot attribute. Returns the
     * honest bilingual error when another rule (not the one being
     * edited, matched by id) already carries [candidate]'s name, or
     * null when the name is free. Comparison folds case, surrounding
     * spaces and Arabic spelling variants (ة/ه, أ/ا, diacritics) the
     * same way the app's searches do, so «المدرسة» and «المدرسه» are
     * the same name. A blank name returns null: that is
     * OrganizationRuleEngine.validate's error to report, not this one.
     */
    fun nameConflict(
        rules: List<AutomationRule>,
        candidate: AutomationRule,
        arabic: Boolean
    ): String? {
        val folded = foldedName(candidate.name)
        if (folded.isEmpty()) return null
        val clash = rules.any { it.id != candidate.id && foldedName(it.name) == folded }
        if (!clash) return null
        val name = candidate.name.trim()
        return if (arabic) "يوجد قاعدة باسم «$name» أصلًا؛ اختر اسمًا مختلفًا حتى تميّز بينهما."
        else "A rule named \"$name\" already exists; choose a different name so you can tell them apart."
    }

    /**
     * Prompt 12 restore guard: the editor refuses a second rule with the
     * same name ([nameConflict]) and [duplicate] mints a unique one, but
     * backup restore inserted names raw, so a backup holding «أفلام» and
     * «افلام» (or the same name twice from a merged/edited backup) came
     * back as indistinguishable cards whose results cannot be attributed.
     * Restore keeps the first name exactly and suffixes later collisions
     * («أفلام 2», «أفلام 3», skipping taken suffixes) instead of failing
     * the whole restore; ids are untouched, so item results still point
     * at their rule. [takenFolded] accumulates across the restored set.
     * A blank name (missing, spaces only in a hand-edited backup, or
     * diacritics only, which fold to nothing and would collide with
     * every other such name on the empty folded form)
     * used to restore as a card with no title at all -- indistinguishable
     * from any other blank card, and impossible to tell apart in results
     * -- so it now gets an identifiable fallback name in the interface
     * language, uniquified the same way. The fallback alone never
     * enables the rule: restore still validates the original blank
     * name, so such a rule comes back disabled for the user to rename
     * and enable deliberately (a restored MOVE must not start acting
     * because we invented its name).
     */
    fun uniqueRestoredName(
        name: String,
        takenFolded: MutableSet<String>,
        arabic: Boolean = false
    ): String {
        val trimmed = canonicalRuleName(name)
            .takeIf { foldedName(it).isNotEmpty() }
            ?: if (arabic) "قاعدة مستعادة" else "Restored rule"
        var candidate = trimmed
        var suffix = 2
        while (foldedName(candidate) in takenFolded) {
            candidate = "$trimmed ${suffix++}"
        }
        takenFolded += foldedName(candidate)
        return candidate
    }

    // Padding around a rule name is not part of it (the editor trims,
    // name-conflict folding ignores it), but a stored/restored padded
    // name was printed on the card, reopened in the editor, exported
    // in backups, and doubled in a duplicate's «نسخة من  X ». Blank
    // stays blank here: inventing a name on read could turn a stored
    // enabled-but-invalid rule live, so only restore mints the
    // fallback above, paired with restoring disabled.
    fun canonicalRuleName(raw: String): String = raw.trim()

    // normalize already lowercases, folds Arabic variants, and
    // collapses/trims whitespace.
    private fun foldedName(name: String): String =
        VodEpisodeBrowser.normalize(name)
}
