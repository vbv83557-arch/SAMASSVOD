package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedWorkflowPolicyTest {

    private fun workflow(
        name: String = "Movies",
        extension: String = "mkv",
        containsText: String = "",
        renameMode: Int = -1,
        first: String = "",
        second: String = "",
        action: String = "NONE",
        targetPath: String = ""
    ) = SavedWorkflow(1L, name, extension, containsText, renameMode, first, second, action, targetPath)

    @Test
    fun spellingsCanonicalizeToEditorForm() {
        val c = SavedWorkflowPolicy.canonical(
            workflow(
                name = "  Movies ",
                extension = "*.MKV",
                containsText = "  حلقة ",
                renameMode = 0,
                first = "2026 - ",
                action = " move ",
                targetPath = "//Archive//2026/"
            )
        )
        assertEquals("Movies", c.name)
        assertEquals("mkv", c.extension)
        assertEquals("حلقة", c.containsText)
        assertEquals("MOVE", c.action)
        assertEquals("/Archive/2026", c.targetPath)
        // A rename prefix may legitimately end with a space.
        assertEquals("2026 - ", c.first)
    }

    @Test
    fun unknownOrTargetlessTransferFailsInertNotCopyOrRoot() {
        // "move" used to fall into the run path's else branch and copy;
        // an unknown action copied too, and a blank target meant "/".
        assertEquals(
            "NONE",
            SavedWorkflowPolicy.canonical(workflow(action = "DELETE", targetPath = "/Archive")).action
        )
        assertEquals(
            "",
            SavedWorkflowPolicy.canonical(workflow(action = "DELETE", targetPath = "/Archive")).targetPath
        )
        assertEquals(
            "NONE",
            SavedWorkflowPolicy.canonical(workflow(action = "MOVE", targetPath = "  ")).action
        )
        assertEquals(
            "NONE",
            SavedWorkflowPolicy.canonical(workflow(action = "", targetPath = "/Archive")).action
        )
        // A clear COPY spelling is honoured, not downgraded.
        assertEquals(
            "COPY",
            SavedWorkflowPolicy.canonical(workflow(action = "copy", targetPath = "/Archive")).action
        )
    }

    @Test
    fun staleTargetUnderNoneAndBadRenameModeHeal() {
        val c = SavedWorkflowPolicy.canonical(
            workflow(renameMode = 99, action = "NONE", targetPath = "/Old")
        )
        assertEquals(-1, c.renameMode)
        assertEquals("", c.targetPath)
        assertEquals(-1, SavedWorkflowPolicy.canonical(workflow(renameMode = -5)).renameMode)
        assertEquals(2, SavedWorkflowPolicy.canonical(workflow(renameMode = 2)).renameMode)
    }

    @Test
    fun invalidTargetStaysRawForVisiblePreviewRejection() {
        // Relative / padded-segment targets are not silently redirected.
        assertEquals(
            "Movies",
            SavedWorkflowPolicy.canonical(workflow(action = "MOVE", targetPath = "Movies")).targetPath
        )
        assertEquals(
            "/Movies ",
            SavedWorkflowPolicy.canonical(workflow(action = "MOVE", targetPath = "/Movies ")).targetPath
        )
        assertEquals(
            "MOVE",
            SavedWorkflowPolicy.canonical(workflow(action = "MOVE", targetPath = "Movies")).action
        )
    }

    @Test
    fun uniqueRestoredNameSuffixesFoldedCollisionsAndBlankFallback() {
        val taken = mutableSetOf<String>()
        assertEquals(
            "أفلام",
            SavedWorkflowPolicy.uniqueRestoredName("  أفلام ", taken, arabic = true)
        )
        assertEquals(
            "افلام 2",
            SavedWorkflowPolicy.uniqueRestoredName("افلام", taken, arabic = true)
        )
        // A taken suffix is skipped, not reused.
        assertEquals(
            "افلام 3",
            SavedWorkflowPolicy.uniqueRestoredName("افلام", taken, arabic = true)
        )
        assertEquals(
            "أمر جماعي مستعاد",
            SavedWorkflowPolicy.uniqueRestoredName("  ", taken, arabic = true)
        )
        assertEquals(
            "أمر جماعي مستعاد 2",
            SavedWorkflowPolicy.uniqueRestoredName("", taken, arabic = true)
        )
        val english = mutableSetOf<String>()
        assertEquals(
            "Restored workflow",
            SavedWorkflowPolicy.uniqueRestoredName("", english)
        )
        // Canonical read still only trims: only restore mints a name.
        assertEquals("", SavedWorkflowPolicy.canonical(workflow(name = "  ")).name)
    }
}
