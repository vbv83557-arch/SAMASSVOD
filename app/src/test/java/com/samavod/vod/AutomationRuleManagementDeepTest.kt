package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 47: deep edges of [AutomationRuleManagement] beyond the
 * happy-path move/duplicate/conflict coverage in
 * [AutomationRuleManagementTest]. Current behaviour is pinned as-is,
 * including the quirks documented inline; nothing here fixes them.
 */
class AutomationRuleManagementDeepTest {

    private fun rule(id: Long, name: String, priority: Int) = AutomationRule(
        id = id,
        name = name,
        extension = "mkv",
        containsText = "",
        targetPath = "/Archive",
        move = false,
        priority = priority
    )

    private fun visibleNames(rules: List<AutomationRule>): List<String> =
        OrganizationRuleEngine.ordered(rules).map { it.name }

    @Test
    fun emptyAndSingleRuleListsCannotMove() {
        assertTrue(
            AutomationRuleManagement.move(
                emptyList(), 1, AutomationRuleManagement.Direction.UP
            ).isEmpty()
        )
        assertFalse(
            AutomationRuleManagement.canMove(
                emptyList(), 1, AutomationRuleManagement.Direction.DOWN
            )
        )
        val single = listOf(rule(1, "Only", 5))
        assertTrue(
            AutomationRuleManagement.move(
                single, 1, AutomationRuleManagement.Direction.UP
            ).isEmpty()
        )
        assertTrue(
            AutomationRuleManagement.move(
                single, 1, AutomationRuleManagement.Direction.DOWN
            ).isEmpty()
        )
        assertFalse(
            AutomationRuleManagement.canMove(
                single, 1, AutomationRuleManagement.Direction.UP
            )
        )
        assertFalse(
            AutomationRuleManagement.canMove(
                single, 1, AutomationRuleManagement.Direction.DOWN
            )
        )
    }

    @Test
    fun canMoveMiddleRuleBothWaysAndEndsOneWay() {
        val rules = listOf(rule(1, "A", 3), rule(2, "B", 2), rule(3, "C", 1))
        assertFalse(AutomationRuleManagement.canMove(rules, 1, AutomationRuleManagement.Direction.UP))
        assertTrue(AutomationRuleManagement.canMove(rules, 1, AutomationRuleManagement.Direction.DOWN))
        assertTrue(AutomationRuleManagement.canMove(rules, 2, AutomationRuleManagement.Direction.UP))
        assertTrue(AutomationRuleManagement.canMove(rules, 2, AutomationRuleManagement.Direction.DOWN))
        assertTrue(AutomationRuleManagement.canMove(rules, 3, AutomationRuleManagement.Direction.UP))
        assertFalse(AutomationRuleManagement.canMove(rules, 3, AutomationRuleManagement.Direction.DOWN))
    }

    @Test
    fun moveReturnsChangedRulesInNewVisibleOrderWithExactPriorities() {
        val rules = listOf(
            rule(1, "A", 30), rule(2, "B", 20), rule(3, "C", 10), rule(4, "D", 0)
        )
        val changed = AutomationRuleManagement.move(
            rules, 3, AutomationRuleManagement.Direction.UP
        )
        // New order A, C, B, D renormalised to 4..1; every priority
        // differed from the stored one, so all four come back, in the
        // new visible order, with only priority altered.
        assertEquals(listOf("A", "C", "B", "D"), changed.map { it.name })
        assertEquals(listOf(4, 3, 2, 1), changed.map { it.priority })
        assertEquals(listOf(1L, 3L, 2L, 4L), changed.map { it.id })
        assertTrue(changed.all { it.extension == "mkv" && it.targetPath == "/Archive" })
    }

    @Test
    fun moveRoundTripRestoresOrderButNotOriginalPriorities() {
        val rules = listOf(rule(1, "A", 100), rule(2, "B", 50), rule(3, "C", -7))
        val down = AutomationRuleManagement.move(
            rules, 1, AutomationRuleManagement.Direction.DOWN
        ).associateBy { it.id }
        val afterDown = rules.map { down[it.id] ?: it }
        assertEquals(listOf("B", "A", "C"), visibleNames(afterDown))
        val up = AutomationRuleManagement.move(
            afterDown, 1, AutomationRuleManagement.Direction.UP
        ).associateBy { it.id }
        val restored = afterDown.map { up[it.id] ?: it }
        assertEquals(listOf("A", "B", "C"), visibleNames(restored))
        // Priorities stay renormalised to 3..1, never back to 100/50/-7.
        assertEquals(listOf(3, 2, 1), restored.map { it.priority })
    }

    @Test
    fun moveWithExtremePrioritiesRenormalisesWithoutOverflow() {
        val rules = listOf(
            rule(1, "Top", Int.MAX_VALUE),
            rule(2, "Mid", 0),
            rule(3, "Bottom", Int.MIN_VALUE)
        )
        val changed = AutomationRuleManagement.move(
            rules, 3, AutomationRuleManagement.Direction.UP
        )
        assertEquals(listOf("Top", "Bottom", "Mid"), changed.map { it.name })
        assertEquals(listOf(3, 2, 1), changed.map { it.priority })
    }

    @Test
    fun sameNameAndPriorityTieBreaksByIdAndSecondCanMoveUp() {
        // ordered(): priority desc, lowercase name, then id ascending.
        val rules = listOf(rule(9, "Same", 5), rule(4, "same", 5), rule(7, "Other", 5))
        assertEquals(listOf("Other", "same", "Same"), visibleNames(rules))
        val changed = AutomationRuleManagement.move(
            rules, 9, AutomationRuleManagement.Direction.UP
        )
        // "Same" (id 9) swaps with "same" (id 4); renormalised 3..1
        // changes every stored priority, so all three are returned.
        assertEquals(listOf(7L, 9L, 4L), changed.map { it.id })
        assertEquals(listOf(3, 2, 1), changed.map { it.priority })
    }

    @Test
    fun duplicateIdMovesOnlyTheFirstMatchingRule() {
        // Quirk pinned as-is: two rules sharing an id (corrupt/restored
        // data) — indexOfFirst finds the first in visible order, so the
        // second twin can never be the one moved, and both changed rows
        // carry the same id for persistence.
        val rules = listOf(
            rule(1, "First", 3), rule(1, "Twin", 2), rule(2, "Last", 1)
        )
        val changed = AutomationRuleManagement.move(
            rules, 1, AutomationRuleManagement.Direction.DOWN
        )
        assertEquals(listOf("Twin", "First"), changed.map { it.name })
        assertEquals(listOf(1L, 1L), changed.map { it.id })
        assertEquals(listOf(3, 2), changed.map { it.priority })
    }

    @Test
    fun duplicateOfPaddedOrBlankNameUsesTrimmedBase() {
        val padded = AutomationRuleManagement.duplicate(
            listOf(rule(1, "  Movies  ", 1)), 1, arabic = false
        )!!
        assertEquals("Copy of Movies", padded.name)
        // A blank/padded-only original name has nothing to copy, so
        // the base names a generic rule instead of a bare "Copy of ".
        val blank = AutomationRuleManagement.duplicate(
            listOf(rule(1, "   ", 1)), 1, arabic = false
        )!!
        assertEquals("Copy of rule", blank.name)
        val blankArabic = AutomationRuleManagement.duplicate(
            listOf(rule(1, "", 1)), 1, arabic = true
        )!!
        assertEquals("نسخة من قاعدة", blankArabic.name)
        // A diacritic-only name folds to nothing and takes the same
        // generic base; uniquification still applies on top of it.
        val diacritic = AutomationRuleManagement.duplicate(
            listOf(rule(1, "ً", 2), rule(2, "Copy of rule", 1)), 1, arabic = false
        )!!
        assertEquals("Copy of rule 2", diacritic.name)
    }

    @Test
    fun duplicateSuffixSkipsFoldedSeparatorAndArabicVariants() {
        // foldedName is VodEpisodeBrowser.normalize: '-'/'_'/'.' become
        // spaces and ة folds to ه, so these spellings already occupy
        // the base and the " 2" suffix.
        val rules = listOf(
            rule(1, "Movies", 4),
            rule(2, "Copy-of-Movies", 3),
            rule(3, "copy_of_movies_2", 2)
        )
        assertEquals(
            "Copy of Movies 3",
            AutomationRuleManagement.duplicate(rules, 1, arabic = false)!!.name
        )
        val arabicRules = listOf(
            rule(1, "المدرسة", 3),
            rule(2, "نسخة من المدرسه", 2)
        )
        assertEquals(
            "نسخة من المدرسة 2",
            AutomationRuleManagement.duplicate(arabicRules, 1, arabic = true)!!.name
        )
    }

    @Test
    fun duplicateOfACopyClampsExtremePriority() {
        val original = rule(1, "Copy of Movies", Int.MAX_VALUE)
        val copy = AutomationRuleManagement.duplicate(
            listOf(original), 1, arabic = false
        )!!
        assertEquals("Copy of Copy of Movies", copy.name)
        // The copied priority is clamped to the canonical domain, so
        // a raw extreme never lands in the new row.
        assertEquals(AutomationRuleManagement.MAX_PRIORITY, copy.priority)
        val negative = AutomationRuleManagement.duplicate(
            listOf(rule(1, "Movies", -5)), 1, arabic = false
        )!!
        assertEquals(0, negative.priority)
        assertFalse(copy.enabled)
    }

    @Test
    fun nameConflictExcludesOnlyTheEditedId() {
        // Editing rule 1 while rule 2 already carries the same folded
        // name is still a conflict: only the candidate's own id is
        // excluded, not every rule with that name.
        val rules = listOf(rule(1, "Movies", 2), rule(2, "movies", 1))
        val clash = AutomationRuleManagement.nameConflict(
            rules, rule(1, "MOVIES", 2), arabic = false
        )
        assertEquals(
            "A rule named \"MOVIES\" already exists; choose a different name so you can tell them apart.",
            clash
        )
    }

    @Test
    fun nameConflictFoldsSeparatorsAndDiacriticOnlyNamesAreBlank() {
        val rules = listOf(rule(1, "My Movies", 1))
        assertTrue(
            AutomationRuleManagement.nameConflict(
                rules, rule(0, "my-movies", 0), arabic = false
            ) != null
        )
        // A name of Arabic diacritics only normalises to empty, so it is
        // treated like a blank name: validate()'s error, not a conflict.
        assertNull(
            AutomationRuleManagement.nameConflict(
                rules, rule(0, "ًٌ", 0), arabic = true
            )
        )
        // The reported name is trimmed but its inner spelling is kept.
        val arabic = AutomationRuleManagement.nameConflict(
            listOf(rule(1, "أفلام", 1)), rule(0, "  افلام  ", 0), arabic = true
        )
        assertEquals(
            "يوجد قاعدة باسم «افلام» أصلًا؛ اختر اسمًا مختلفًا حتى تميّز بينهما.",
            arabic
        )
    }

    @Test
    fun uniqueRestoredNameAccumulatesTakenAndSkipsSequence() {
        val taken = mutableSetOf("movies", "movies 2", "movies 3")
        assertEquals(
            "Movies 4",
            AutomationRuleManagement.uniqueRestoredName("Movies", taken)
        )
        assertTrue("movies 4" in taken)
        // The Arabic fallback collides and suffixes the same way.
        val arabicTaken = mutableSetOf<String>()
        assertEquals(
            "قاعدة مستعادة",
            AutomationRuleManagement.uniqueRestoredName("", arabicTaken, arabic = true)
        )
        assertEquals(
            "قاعدة مستعادة 2",
            AutomationRuleManagement.uniqueRestoredName("  ", arabicTaken, arabic = true)
        )
    }

    @Test
    fun uniqueRestoredNameDiacriticOnlyNameTakesFallback() {
        // A diacritic-only restored name folds to nothing, so it
        // takes the identifiable fallback like a blank name; a
        // second such name suffixes the fallback instead of
        // colliding on the empty folded form.
        val taken = mutableSetOf<String>()
        assertEquals(
            "Restored rule",
            AutomationRuleManagement.uniqueRestoredName("ً", taken)
        )
        assertEquals(
            "Restored rule 2",
            AutomationRuleManagement.uniqueRestoredName("ٌ", taken)
        )
        val arabicTaken = mutableSetOf<String>()
        assertEquals(
            "قاعدة مستعادة",
            AutomationRuleManagement.uniqueRestoredName("ً", arabicTaken, arabic = true)
        )
    }

    @Test
    fun canonicalPriorityBoundariesAndWordingMatrix() {
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY - 1,
            AutomationRuleManagement.canonicalPriority(
                AutomationRuleManagement.MAX_PRIORITY - 1
            )
        )
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY,
            AutomationRuleManagement.canonicalPriority(
                AutomationRuleManagement.MAX_PRIORITY
            )
        )
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY,
            AutomationRuleManagement.canonicalPriority(
                AutomationRuleManagement.MAX_PRIORITY + 1
            )
        )
        assertEquals("الأولوية 0", AutomationRuleManagement.priorityLabel(true, -1))
        assertEquals("Disabled", AutomationRuleManagement.stateLabel(false, false))
        assertEquals("معطّلة", AutomationRuleManagement.stateLabel(true, false))
        assertEquals("Enable", AutomationRuleManagement.toggleLabel(false, false))
        assertEquals("تفعيل", AutomationRuleManagement.toggleLabel(true, false))
        assertEquals(
            "Raise priority of rule Movies",
            AutomationRuleManagement.moveUpDescription(false, "Movies")
        )
        assertEquals(
            "خفض أولوية قاعدة أفلام",
            AutomationRuleManagement.moveDownDescription(true, "أفلام")
        )
        // Descriptions embed the name raw, padding included.
        assertEquals(
            "Raise priority of rule  Movies ",
            AutomationRuleManagement.moveUpDescription(false, " Movies ")
        )
    }
}
