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
}
