package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FileMetadataDisplayPolicyTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() =
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun reset() { prefs.edit().clear().commit() }
    @After fun clear() { prefs.edit().clear().commit() }

    @Test fun fileShowsSizeThenModifiedWhenBothOn() {
        assertEquals(listOf("1.5 GB", "2026-12-16"),
            FileMetadataDisplayPolicy.metadata(false, "1.5 GB", "2026-12-16", true, true, false))
        assertEquals("1.5 GB  •  2026-12-16",
            FileMetadataDisplayPolicy.line(false, "1.5 GB", "2026-12-16", true, true, true))
    }

    @Test fun eachToggleHidesOnlyItsOwnPart() {
        assertEquals(listOf("2026-12-16"),
            FileMetadataDisplayPolicy.metadata(false, "1.5 GB", "2026-12-16", false, true, false))
        assertEquals(listOf("1.5 GB"),
            FileMetadataDisplayPolicy.metadata(false, "1.5 GB", "2026-12-16", true, false, false))
        assertNull(FileMetadataDisplayPolicy.line(false, "1.5 GB", "2026-12-16", false, false, false))
    }

    @Test fun folderShowsOnlyFolderLabelRegardlessOfToggles() {
        assertEquals(listOf("مجلد"),
            FileMetadataDisplayPolicy.metadata(true, "1.5 GB", "2026-12-16", true, true, true))
        assertEquals(listOf("Folder"),
            FileMetadataDisplayPolicy.metadata(true, null, null, false, false, false))
    }

    @Test fun blankOrMissingLabelsAreSuppressedNotShownEmpty() {
        assertEquals(listOf("2026-12-16"),
            FileMetadataDisplayPolicy.metadata(false, "  ", "2026-12-16", true, true, false))
        assertNull(FileMetadataDisplayPolicy.line(false, null, "", true, true, false))
    }

    @Test fun freshReadersReflectStoredValueAndCorruptionFallsBack() {
        val repo = SettingsRepository(context)
        assertTrue(repo.showFileSize())
        assertTrue(repo.showFileModified())
        repo.setShowFileSize(false)
        assertFalse(repo.showFileSize())
        assertTrue(repo.showFileModified())
        // A restored value of the wrong type must fall back, not throw.
        prefs.edit().putInt(SettingsRepository.KEY_SHOW_FILE_MODIFIED, 7).commit()
        assertTrue(repo.showFileModified())
    }
}
