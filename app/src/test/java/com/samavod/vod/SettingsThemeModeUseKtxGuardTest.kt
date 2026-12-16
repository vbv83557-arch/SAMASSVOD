package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-118: guard for the closing setThemeMode UseKtx slice.
 *
 * setThemeMode was converted from prefs.edit().putString(...).putBoolean(...)
 * .apply() to the core-ktx prefs.edit { putString(...); putBoolean(...) }
 * form. It returns Unit, checks no commit() result, and writes the same two
 * keys in the same order inside one editor, with the legacy dark key still
 * synced from the same when(mode) value, so there is no semantic difference
 * from the other setters. The edit { } form is apply()-style by default.
 *
 * The apply() accounting below is key-scoped so it holds in any merge order
 * with the display slice (#316) and the operational slice (#317): every
 * remaining .apply() must belong to one of those slices' 24 keys, so once
 * both have landed the remaining count is necessarily zero.
 */
class SettingsThemeModeUseKtxGuardTest {

    private fun source(): String {
        val relative = "app/src/main/java/com/samavod/vod/SettingsRepository.kt"
        val candidates = listOf(File(relative), File(relative.removePrefix("app/")))
        val file = candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relative from ${File(".").absolutePath}")
                .let { candidates.first() }
        return file.readText()
    }

    @Test
    fun themeModeKeepsKtxFormAndLegacySync() {
        val settings = source()
        assertTrue(settings.contains("import androidx.core.content.edit"))
        val start = settings.indexOf("fun setThemeMode")
        val end = settings.indexOf("fun setLanguage", start)
        assertTrue(start >= 0 && end > start)
        val theme = settings.substring(start, end)
        assertTrue(theme.contains("prefs.edit{"))
        assertTrue(theme.contains("putString(KEY_THEME_MODE,mode.storedValue)"))
        assertTrue(theme.contains("putBoolean(KEY_DARK,when(mode)"))
        assertTrue(
            theme.indexOf("KEY_THEME_MODE") < theme.indexOf("KEY_DARK")
        )
        assertFalse(theme.contains("prefs.edit()"))
        assertFalse(theme.contains(".apply()"))
        assertFalse(settings.contains(".commit()"))
    }

    @Test
    fun everyRemainingApplyBelongsToEarlierSlices() {
        val settings = source()
        val earlierSliceKeys = listOf(
            // Display slice (#316).
            "KEY_LANGUAGE", "KEY_TEXT_SCALE", "KEY_ICON_SCALE", "KEY_PAGE_SIZE",
            "KEY_ANIMATIONS", "KEY_HIGH_CONTRAST", "KEY_OPERATION_NOTIFICATIONS",
            "KEY_GRID_VIEW", "KEY_SORT_ORDER", "KEY_SORT_DESCENDING",
            "KEY_SHOW_FILE_SIZE", "KEY_SHOW_FILE_MODIFIED", "KEY_DATE_FORMAT",
            "KEY_FOLDERS_FIRST",
            // Operational slice (#317).
            "KEY_CACHE_ENABLED", "KEY_CACHE_TTL_MINUTES",
            "KEY_DOWNLOAD_NETWORK_POLICY",
            "KEY_OPERATION_NOTIFICATION_PROGRESS",
            "KEY_OPERATION_NOTIFICATION_COMPLETION",
            "KEY_OPERATION_NOTIFICATION_FAILURE",
            "KEY_AUTO_BACKUP_AFTER_FULL", "KEY_RECENT_HISTORY_ENABLED",
            "KEY_DIAGNOSTIC_LOGGING_ENABLED", "KEY_CONFIRM_BEFORE_DELETE"
        )
        val stillApplyForm = earlierSliceKeys.count { key ->
            Regex("""prefs\.edit\(\)\.put\w+\($key,""").containsMatchIn(settings)
        }
        // Each remaining apply() is accounted for by exactly one key above;
        // after #316 and #317 land this forces the apply() count to zero.
        assertEquals(
            stillApplyForm,
            Regex("""\.apply\(\)""").findAll(settings).count()
        )
    }
}
