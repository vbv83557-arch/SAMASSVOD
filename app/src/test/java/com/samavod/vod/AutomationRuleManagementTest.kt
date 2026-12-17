package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationRuleManagementTest {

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

    private fun applyMove(
        rules: List<AutomationRule>,
        ruleId: Long,
        direction: AutomationRuleManagement.Direction
    ): List<AutomationRule> {
        val changed = AutomationRuleManagement.move(rules, ruleId, direction)
            .associateBy { it.id }
        return rules.map { changed[it.id] ?: it }
    }

    @Test
    fun moveUpSwapsExactlyOneNeighbourEvenWithLargePriorityGap() {
        // The old +1 nudge could never cross a gap of 100 in one press.
        val rules = listOf(rule(1, "Top", 100), rule(2, "Middle", 0), rule(3, "Bottom", -50))

        val after = applyMove(rules, 2, AutomationRuleManagement.Direction.UP)

        assertEquals(listOf("Middle", "Top", "Bottom"), visibleNames(after))
    }

    @Test
    fun moveDownBreaksNameTieBreakThatUsedToSwallowThePress() {
        // Equal priorities sort by name, so "Alpha" stayed above "Beta"
        // after a single -1/+1 nudge round trip; a swap must win outright.
        val rules = listOf(rule(1, "Alpha", 0), rule(2, "Beta", 0))

        val after = applyMove(rules, 1, AutomationRuleManagement.Direction.DOWN)

        assertEquals(listOf("Beta", "Alpha"), visibleNames(after))
    }

    @Test
    fun prioritiesStayBoundedAndDistinctAfterRepeatedMoves() {
        var rules = listOf(rule(1, "A", 999), rule(2, "B", 999), rule(3, "C", 999))
        repeat(5) {
            rules = applyMove(rules, 3, AutomationRuleManagement.Direction.UP)
            rules = applyMove(rules, 3, AutomationRuleManagement.Direction.DOWN)
        }
        assertEquals(setOf(1, 2, 3), rules.map { it.priority }.toSet())
    }

    @Test
    fun impossibleMovesReturnNothingAndReportDisabled() {
        val rules = listOf(rule(1, "A", 2), rule(2, "B", 1))

        assertTrue(AutomationRuleManagement.move(rules, 1, AutomationRuleManagement.Direction.UP).isEmpty())
        assertTrue(AutomationRuleManagement.move(rules, 2, AutomationRuleManagement.Direction.DOWN).isEmpty())
        assertTrue(AutomationRuleManagement.move(rules, 99, AutomationRuleManagement.Direction.UP).isEmpty())
        assertFalse(AutomationRuleManagement.canMove(rules, 1, AutomationRuleManagement.Direction.UP))
        assertTrue(AutomationRuleManagement.canMove(rules, 1, AutomationRuleManagement.Direction.DOWN))
        assertFalse(AutomationRuleManagement.canMove(rules, 99, AutomationRuleManagement.Direction.DOWN))
    }

    @Test
    fun onlyRulesWhosePriorityChangesAreReturnedForPersistence() {
        val rules = listOf(rule(1, "A", 3), rule(2, "B", 2), rule(3, "C", 1))

        val changed = AutomationRuleManagement.move(rules, 3, AutomationRuleManagement.Direction.UP)

        // C and B swap priorities; A already holds its renormalised value.
        assertEquals(setOf(2L, 3L), changed.map { it.id }.toSet())
    }

    @Test
    fun cardWordingIsArabicInArabicInterface() {
        assertEquals("مفعّلة", AutomationRuleManagement.stateLabel(true, true))
        assertEquals("معطّلة", AutomationRuleManagement.stateLabel(true, false))
        assertEquals("الأولوية 3", AutomationRuleManagement.priorityLabel(true, 3))
        assertEquals("تعطيل", AutomationRuleManagement.toggleLabel(true, true))
        assertEquals("Enabled", AutomationRuleManagement.stateLabel(false, true))
        assertTrue(AutomationRuleManagement.moveUpDescription(true, "أفلام").contains("أفلام"))
    }

    @Test
    fun duplicateIsInertAndKeepsEveryCondition() {
        val original = AutomationRule(
            id = 7, name = "أفلام", extension = "mkv", containsText = "1080",
            targetPath = "/Movies", move = true, enabled = true, priority = 5,
            minSizeBytes = 10, maxSizeBytes = 99,
            modifiedBeforeMillis = 111, modifiedAfterMillis = 22,
            pathPrefix = "/in", accountUrl = "https://a.example",
            lastRunAtMillis = 12345, lastResult = "operation:9|Completed: 3/3"
        )

        val copy = AutomationRuleManagement.duplicate(listOf(original), 7, arabic = true)!!

        assertEquals(0L, copy.id)
        assertEquals("نسخة من أفلام", copy.name)
        // A duplicated MOVE rule must not act before review.
        assertFalse(copy.enabled)
        assertEquals(null, copy.lastRunAtMillis)
        assertEquals("", copy.lastResult)
        // Conditions, target, account and priority carry over unchanged.
        assertEquals(original.extension, copy.extension)
        assertEquals(original.containsText, copy.containsText)
        assertEquals(original.targetPath, copy.targetPath)
        assertEquals(original.move, copy.move)
        assertEquals(original.priority, copy.priority)
        assertEquals(original.minSizeBytes, copy.minSizeBytes)
        assertEquals(original.maxSizeBytes, copy.maxSizeBytes)
        assertEquals(original.modifiedBeforeMillis, copy.modifiedBeforeMillis)
        assertEquals(original.modifiedAfterMillis, copy.modifiedAfterMillis)
        assertEquals(original.pathPrefix, copy.pathPrefix)
        assertEquals(original.accountUrl, copy.accountUrl)
    }

    @Test
    fun duplicateNameStaysUniqueAcrossRepeatedCopies() {
        val rules = listOf(
            rule(1, "Movies", 3),
            rule(2, "Copy of Movies", 2),
            rule(3, "copy of movies 2", 1)
        )

        val copy = AutomationRuleManagement.duplicate(rules, 1, arabic = false)!!

        // Case-insensitive collision check skips both taken names.
        assertEquals("Copy of Movies 3", copy.name)
        assertEquals("تكرار", AutomationRuleManagement.duplicateLabel(true))
        assertEquals("Duplicate", AutomationRuleManagement.duplicateLabel(false))
    }

    @Test
    fun duplicateOfUnknownRuleIsNull() {
        assertEquals(null, AutomationRuleManagement.duplicate(listOf(rule(1, "A", 1)), 99, true))
        assertEquals(null, AutomationRuleManagement.duplicate(emptyList(), 1, false))
    }

    @Test
    fun editorNameConflictCatchesCaseSpaceAndArabicVariants() {
        val rules = listOf(rule(1, "المدرسة", 2), rule(2, "Movies", 1))

        // New rule (id 0) reusing a name in any spelling is refused,
        // with the error in the interface language.
        val arabicClash = AutomationRuleManagement.nameConflict(rules, rule(0, "  المدرسه ", 0), true)
        assertTrue(arabicClash!!.contains("المدرسه"))
        val englishClash = AutomationRuleManagement.nameConflict(rules, rule(0, " movies ", 0), false)
        assertTrue(englishClash!!.contains("already exists"))
    }

    @Test
    fun editorNameConflictAllowsSelfFreeAndBlankNames() {
        val rules = listOf(rule(1, "المدرسة", 2), rule(2, "Movies", 1))

        // Editing a rule without renaming it is not a conflict with itself.
        assertEquals(null, AutomationRuleManagement.nameConflict(rules, rule(1, "المدرسة", 2), true))
        // A genuinely new name is free; blank is validate()'s error.
        assertEquals(null, AutomationRuleManagement.nameConflict(rules, rule(0, "مسلسلات", 0), true))
        assertEquals(null, AutomationRuleManagement.nameConflict(rules, rule(0, "  ", 0), true))
        assertEquals(null, AutomationRuleManagement.nameConflict(emptyList(), rule(0, "Movies", 0), false))
    }

    @Test
    fun uniqueRestoredNameSuffixesFoldedCollisionsAndSkipsTakenSuffixes() {
        val taken = mutableSetOf<String>()
        assertEquals("أفلام", AutomationRuleManagement.uniqueRestoredName("أفلام", taken))
        // Same name in another Arabic spelling collides after folding.
        assertEquals("افلام 2", AutomationRuleManagement.uniqueRestoredName(" افلام ", taken))
        // A restored rule literally named with the taken suffix moves on.
        assertEquals("أفلام 2 2", AutomationRuleManagement.uniqueRestoredName("أفلام 2", taken))
        assertEquals("Movies", AutomationRuleManagement.uniqueRestoredName("Movies", taken))
        assertEquals("movies 2", AutomationRuleManagement.uniqueRestoredName("movies", taken))
        // A blank name gets an identifiable fallback, uniquified like
        // any other restored name, instead of a title-less card.
        assertEquals("Restored rule", AutomationRuleManagement.uniqueRestoredName("  ", taken))
        assertEquals("Restored rule 2", AutomationRuleManagement.uniqueRestoredName("", taken))
        assertEquals(
            "قاعدة مستعادة",
            AutomationRuleManagement.uniqueRestoredName(" ", mutableSetOf(), arabic = true)
        )
        // Padding is not part of a name; blank stays blank on read/save
        // (only restore mints the fallback, paired with disabled).
        assertEquals("Movies", AutomationRuleManagement.canonicalRuleName("  Movies "))
        assertEquals("", AutomationRuleManagement.canonicalRuleName("   "))
    }

    @Test
    fun canonicalPriorityClampsNegativeAndOverflowProneValues() {
        assertEquals(0, AutomationRuleManagement.canonicalPriority(-5))
        assertEquals(0, AutomationRuleManagement.canonicalPriority(Int.MIN_VALUE))
        assertEquals(0, AutomationRuleManagement.canonicalPriority(0))
        assertEquals(7, AutomationRuleManagement.canonicalPriority(7))
        assertEquals(
            AutomationRuleManagement.MAX_PRIORITY,
            AutomationRuleManagement.canonicalPriority(Int.MAX_VALUE)
        )
        // One more +1 press on the clamped maximum cannot overflow.
        assertTrue(AutomationRuleManagement.canonicalPriority(Int.MAX_VALUE) + 1 > 0)
        assertEquals("Priority 0", AutomationRuleManagement.priorityLabel(false, -5))
        assertEquals(
            "الأولوية ${AutomationRuleManagement.MAX_PRIORITY}",
            AutomationRuleManagement.priorityLabel(true, Int.MAX_VALUE)
        )
    }
}
