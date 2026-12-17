package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-115: guard for the operational UseKtx slice in SettingsRepository.
 *
 * The ten operational setters left by HANA-109 (cache, cache TTL, download
 * network policy, operation-notification progress/completion/failure, auto
 * backup, recent history, diagnostic logging, confirm-before-delete) were
 * converted from prefs.edit().putX(...).apply() to the core-ktx
 * prefs.edit { putX(...) } form, which is apply()-style and returns Unit
 * exactly like the unchecked calls it replaces. setThemeMode deliberately
 * stays for its own later slice (multi-put with the legacy dark-key sync),
 * and no site in this file checks a commit() result, so no failure signal
 * is lost. Assertions are key-scoped rather than total counts so this guard
 * stays valid when the HANA-109 display slice (#316) lands before or after.
 */
class SettingsUseKtxOperationalSliceGuardTest {

    private fun source(): String {
        val relative = "app/src/main/java/com/samavod/vod/SettingsRepository.kt"
        val candidates = listOf(File(relative), File(relative.removePrefix("app/")))
        val file = candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relative from ${File(".").absolutePath}")
                .let { candidates.first() }
        return file.readText()
    }

    @Test
    fun operationalSettersKeepKtxForm() {
        val settings = source()
        assertTrue(settings.contains("import androidx.core.content.edit"))
        for (key in listOf(
            "KEY_CACHE_ENABLED", "KEY_CACHE_TTL_MINUTES",
            "KEY_DOWNLOAD_NETWORK_POLICY",
            "KEY_OPERATION_NOTIFICATION_PROGRESS",
            "KEY_OPERATION_NOTIFICATION_COMPLETION",
            "KEY_OPERATION_NOTIFICATION_FAILURE",
            "KEY_AUTO_BACKUP_AFTER_FULL", "KEY_RECENT_HISTORY_ENABLED",
            "KEY_DIAGNOSTIC_LOGGING_ENABLED", "KEY_CONFIRM_BEFORE_DELETE"
        )) {
            assertTrue(
                "$key must stay in KTX edit form",
                Regex("""prefs\.edit(\(commit=true\))?\{put\w+\($key,""").containsMatchIn(settings)
            )
        }
    }

    @Test
    fun themeSetterKeepsKtxFormAfterClosingSlice() {
        val settings = source()
        // setThemeMode syncs the legacy key in one KTX editor (HANA-123).
        assertTrue(settings.contains("putBoolean(KEY_DARK,"))
        assertTrue(
            Regex("""fun setThemeMode[\s\S]*?prefs\.edit\{""").containsMatchIn(settings)
        )
        assertFalse(settings.contains(".apply()"))
        // No checked commit() result exists in this file to preserve.
        assertFalse(settings.contains(".commit()"))
    }
}
