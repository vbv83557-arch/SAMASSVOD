package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-109: guard for the bounded UseKtx slice in SettingsRepository.
 *
 * Fourteen display/appearance setters were converted from
 * prefs.edit().putX(...).apply() to the core-ktx prefs.edit { putX(...) }
 * form, which is apply()-style and returns Unit exactly like the unchecked
 * calls it replaces. HANA-121 rebased the HANA-115 operational slice (the
 * ten cache/notification/backup/history/diagnostic/delete setters) onto
 * this slice, and HANA-123 rebased the setThemeMode closing slice
 * (#319, multi-put with the legacy dark-key sync) onto both, so all 25
 * sites now use the KTX form and no apply() remains. None of the 25
 * sites in this file checks a commit()
 * result, so no failure signal is lost by the conversion.
 */
class SettingsUseKtxSliceGuardTest {

    private fun source(): String {
        val relative = "app/src/main/java/com/samavod/vod/SettingsRepository.kt"
        val candidates = listOf(File(relative), File(relative.removePrefix("app/")))
        val file = candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relative from ${File(".").absolutePath}")
                .let { candidates.first() }
        return file.readText()
    }

    @Test
    fun convertedSettersKeepKtxForm() {
        val settings = source()
        assertTrue(settings.contains("import androidx.core.content.edit"))
        assertEquals(25, Regex("""prefs\.edit(\(commit=true\))?\{""").findAll(settings).count())
        for (key in listOf(
            "KEY_LANGUAGE", "KEY_TEXT_SCALE", "KEY_ICON_SCALE", "KEY_PAGE_SIZE",
            "KEY_ANIMATIONS", "KEY_HIGH_CONTRAST", "KEY_OPERATION_NOTIFICATIONS",
            "KEY_GRID_VIEW", "KEY_SORT_ORDER", "KEY_SORT_DESCENDING",
            "KEY_SHOW_FILE_SIZE", "KEY_SHOW_FILE_MODIFIED", "KEY_DATE_FORMAT",
            "KEY_FOLDERS_FIRST"
        )) {
            assertTrue(
                "$key must stay in KTX edit form",
                Regex("""prefs\.edit(\(commit=true\))?\{put\w+\($key,""").containsMatchIn(settings)
            )
        }
    }

    @Test
    fun noApplyRemainsAfterClosingSlice() {
        val settings = source()
        // HANA-123 closing counts: every setter is in KTX form.
        assertEquals(0, Regex("""\.apply\(\)""").findAll(settings).count())
        // The theme setter still syncs the legacy key in one editor.
        assertTrue(settings.contains("putBoolean(KEY_DARK,"))
        // No checked commit() result exists in this file to preserve.
        assertFalse(settings.contains(".commit()"))
    }
}
