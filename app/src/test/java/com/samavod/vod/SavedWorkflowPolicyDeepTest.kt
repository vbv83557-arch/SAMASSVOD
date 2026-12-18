package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Item 15 gap 50: deep edges of [SavedWorkflowPolicy] beyond the
 * happy-path canonicalisation coverage in [SavedWorkflowPolicyTest].
 * Current behaviour is pinned as-is, including the quirks documented
 * inline; nothing here fixes them.
 */
class SavedWorkflowPolicyDeepTest {

    private fun workflow(
        id: Long = 1L,
        name: String = "Movies",
        extension: String = "mkv",
        containsText: String = "",
        renameMode: Int = -1,
        first: String = "",
        second: String = "",
        action: String = "NONE",
        targetPath: String = ""
    ) = SavedWorkflow(
        id, name, extension, containsText, renameMode,
        first, second, action, targetPath
    )

    @Test
    fun actionSpellingIsTrimmedAndCaseFoldedOnly() {
        for (spelling in listOf("move", "Move", "mOvE", " MOVE\t")) {
            val c = SavedWorkflowPolicy.canonical(
                workflow(action = spelling, targetPath = "/Archive")
            )
            assertEquals(spelling, "MOVE", c.action)
            assertEquals(spelling, "/Archive", c.targetPath)
        }
        // Anything that is not exactly COPY/MOVE after trim+uppercase
        // fails inert and drops its target.
        for (spelling in listOf("MO VE", "COPY/MOVE", "MOVES", "نقل", " ")) {
            val c = SavedWorkflowPolicy.canonical(
                workflow(action = spelling, targetPath = "/Archive")
            )
            assertEquals(spelling, "NONE", c.action)
            assertEquals(spelling, "", c.targetPath)
        }
    }

    @Test
    fun rootTargetKeepsTransferAction() {
        // Quirk: a blank target downgrades MOVE to NONE, but the account
        // root itself is a non-blank canonical target, so "//" keeps the
        // transfer pointed at "/" exactly as stored.
        for (root in listOf("/", "//", "///")) {
            val c = SavedWorkflowPolicy.canonical(
                workflow(action = "MOVE", targetPath = root)
            )
            assertEquals(root, "MOVE", c.action)
            assertEquals(root, "/", c.targetPath)
        }
    }

    @Test
    fun invalidTargetsStayRawAndKeepAction() {
        // Canonicalisation never redirects a transfer: relative, padded,
        // dot-segment and backslash targets survive byte-for-byte with
        // the action intact, for preview to reject visibly.
        val rawTargets = listOf(
            "Archive",
            " /Archive",
            "/Archive ",
            "/./Archive",
            "/../Archive",
            "/Archive\\2026"
        )
        for (target in rawTargets) {
            val c = SavedWorkflowPolicy.canonical(
                workflow(action = "MOVE", targetPath = target)
            )
            assertEquals(target, "MOVE", c.action)
            assertEquals(target, target, c.targetPath)
        }
    }

    @Test
    fun slashSpellingsCollapseToOneTarget() {
        val c = SavedWorkflowPolicy.canonical(
            workflow(action = "COPY", targetPath = "//Archive//2026//")
        )
        assertEquals("COPY", c.action)
        assertEquals("/Archive/2026", c.targetPath)
    }

    @Test
    fun extensionSpellingsCanonicaliseOrStayVisible() {
        fun ext(raw: String) =
            SavedWorkflowPolicy.canonical(workflow(extension = raw)).extension
        assertEquals("mkv", ext("*.MKV"))
        assertEquals("mkv", ext(".mkv"))
        assertEquals("mkv", ext(" mkv "))
        // Both prefixes strip in sequence, so "*..mkv" still heals.
        assertEquals("mkv", ext("*..mkv"))
        assertEquals("mkv2", ext("MKV2"))
        // Non-plain spellings are only trimmed, never hidden.
        assertEquals("..mkv", ext("..mkv"))
        assertEquals("tar.gz", ext(" tar.gz "))
        assertEquals("*", ext("*"))
        assertEquals("m kv", ext("m kv"))
        assertEquals("", ext("   "))
    }

    @Test
    fun nameAndContainsTextAreTrimmedOnly() {
        val c = SavedWorkflowPolicy.canonical(
            workflow(name = "  My  Movies ", containsText = "\tحلقة  2 ")
        )
        // Internal spacing survives; only the edges are trimmed, and a
        // blank name stays blank on read (only restore mints one).
        assertEquals("My  Movies", c.name)
        assertEquals("حلقة  2", c.containsText)
        assertEquals("", SavedWorkflowPolicy.canonical(workflow(name = " ")).name)
    }

    @Test
    fun renameModeBoundaries() {
        fun mode(raw: Int) =
            SavedWorkflowPolicy.canonical(workflow(renameMode = raw)).renameMode
        assertEquals(-1, mode(-1))
        assertEquals(0, mode(0))
        assertEquals(1, mode(1))
        assertEquals(2, mode(2))
        assertEquals(-1, mode(-2))
        assertEquals(-1, mode(3))
        assertEquals(-1, mode(Int.MIN_VALUE))
        assertEquals(-1, mode(Int.MAX_VALUE))
    }

    @Test
    fun renameArgumentsAndIdAreUntouched() {
        // first/second are never canonicalised, even a stale second under
        // keep-names mode, and the row id passes through.
        val c = SavedWorkflowPolicy.canonical(
            workflow(
                id = 42L, renameMode = -1,
                first = " 2026 - ", second = " stale "
            )
        )
        assertEquals(42L, c.id)
        assertEquals(" 2026 - ", c.first)
        assertEquals(" stale ", c.second)
    }

    @Test
    fun canonicalIsIdempotentOnMessyRows() {
        val messy = workflow(
            name = "  أفلام ", extension = "*.MKV", containsText = " حلقة ",
            renameMode = 99, first = "x ", action = " move ",
            targetPath = "//Archive//2026/"
        )
        val once = SavedWorkflowPolicy.canonical(messy)
        assertEquals(once, SavedWorkflowPolicy.canonical(once))
        // Also for a raw invalid target that canonicalisation refuses to
        // redirect: the second pass changes nothing either.
        val raw = workflow(action = "MOVE", targetPath = "/Archive ")
        val rawOnce = SavedWorkflowPolicy.canonical(raw)
        assertEquals(rawOnce, SavedWorkflowPolicy.canonical(rawOnce))
    }

    @Test
    fun uniqueRestoredNameFoldsSearchNormaliserVariants() {
        // The folded identity is the episode-search normaliser: ة/ه,
        // أ/ا, tatweel, diacritics, _ . - as spaces, Arabic-Indic digits
        // and case all collide.
        val taken = mutableSetOf<String>()
        assertEquals(
            "مدرسة",
            SavedWorkflowPolicy.uniqueRestoredName("مدرسة", taken)
        )
        assertEquals(
            "مدرسه 2",
            SavedWorkflowPolicy.uniqueRestoredName("مدرسه", taken)
        )
        assertEquals(
            "My_Workflow",
            SavedWorkflowPolicy.uniqueRestoredName("My_Workflow", taken)
        )
        assertEquals(
            "my workflow 2",
            SavedWorkflowPolicy.uniqueRestoredName("my workflow", taken)
        )
        assertEquals(
            "أفلامـ",
            SavedWorkflowPolicy.uniqueRestoredName("أفلامـ", taken)
        )
        assertEquals(
            "افلام 2",
            SavedWorkflowPolicy.uniqueRestoredName("افلام", taken)
        )
        assertEquals(
            "Workflow ٢",
            SavedWorkflowPolicy.uniqueRestoredName("Workflow ٢", taken)
        )
        assertEquals(
            "workflow 2 2",
            SavedWorkflowPolicy.uniqueRestoredName("workflow 2", taken)
        )
    }

    @Test
    fun uniqueRestoredNameSkipsTakenSuffixesButFillsGaps() {
        val taken = mutableSetOf("movies", "movies 2", "movies 4")
        // Suffix search starts at 2 and takes the first free slot, so a
        // gap at 3 is filled rather than jumping past 4.
        assertEquals(
            "Movies 3",
            SavedWorkflowPolicy.uniqueRestoredName("Movies", taken)
        )
        assertEquals(
            "Movies 5",
            SavedWorkflowPolicy.uniqueRestoredName("Movies", taken)
        )
    }

    @Test
    fun uniqueRestoredNameAppendsToNumberedNames() {
        val taken = mutableSetOf<String>()
        assertEquals(
            "Movies 2",
            SavedWorkflowPolicy.uniqueRestoredName("Movies 2", taken)
        )
        assertEquals(
            "Movies 2 2",
            SavedWorkflowPolicy.uniqueRestoredName("Movies 2", taken)
        )
    }

    @Test
    fun diacriticOnlyNameFoldsToEmptyAndSuffixes() {
        // Quirk: a diacritic-only name is not blank, so no fallback is
        // minted; it folds to the empty identity and the next such name
        // collides with it and takes a suffix.
        val taken = mutableSetOf<String>()
        assertEquals(
            "ً",
            SavedWorkflowPolicy.uniqueRestoredName("ً", taken)
        )
        assertEquals(
            "ٌ 2",
            SavedWorkflowPolicy.uniqueRestoredName("ٌ", taken)
        )
        // An underscore-only name folds to empty too and collides as well;
        // its " 2" candidate folds to "2", already taken by the previous
        // suffix, so it lands on " 3".
        assertEquals(
            "_ 3",
            SavedWorkflowPolicy.uniqueRestoredName("_", taken)
        )
    }

    @Test
    fun takenSetMustAlreadyHoldFoldedNames() {
        // Quirk/contract: takenFolded is compared against folded
        // candidates as-is. A caller that seeds it with unfolded
        // spellings gets duplicates back instead of suffixes.
        val taken = mutableSetOf("Movies")
        assertEquals(
            "Movies",
            SavedWorkflowPolicy.uniqueRestoredName("Movies", taken)
        )
        // The call itself records the folded form, so the next identical
        // name does suffix.
        assertEquals(
            "Movies 2",
            SavedWorkflowPolicy.uniqueRestoredName("Movies", taken)
        )
    }

    @Test
    fun blankFallbackCollidesAcrossLanguagesBySpelling() {
        val taken = mutableSetOf<String>()
        assertEquals(
            "Restored workflow",
            SavedWorkflowPolicy.uniqueRestoredName("", taken)
        )
        // A literal workflow already carrying the fallback spelling is
        // indistinguishable from a minted one and suffixes the next blank.
        assertEquals(
            "Restored workflow 2",
            SavedWorkflowPolicy.uniqueRestoredName("  ", taken)
        )
        assertEquals(
            "أمر جماعي مستعاد",
            SavedWorkflowPolicy.uniqueRestoredName("", taken, arabic = true)
        )
    }
}
