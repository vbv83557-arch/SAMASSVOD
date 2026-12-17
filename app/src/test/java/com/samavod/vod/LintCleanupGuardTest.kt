package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Batch 11 task 105 (item 14): guards for the small Lint fixes outside
 * MainActivity. minSdk is 26, so `SDK_INT >= 26` guards in
 * [OperationNotifications] and [RemoteScanService] were dead branches
 * (Lint ObsoleteSdkInt); the seven palette colors and the `cairo_font`
 * string were verified unreferenced (Lint UnusedResources) and removed.
 * HANA-124 removed the last ObsoleteSdkInt outside MainActivity: the
 * adaptive icon moved from mipmap-anydpi-v26 to mipmap-anydpi, since
 * minSdk 26 makes the v26 qualifier redundant. This test reads the
 * shipped files so none of these can silently return.
 */
class LintCleanupGuardTest {

    private fun repoFile(relativeFromRepoRoot: String): File {
        val candidates = listOf(
            File(relativeFromRepoRoot),
            File(relativeFromRepoRoot.removePrefix("app/"))
        )
        return candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relativeFromRepoRoot from ${File(".").absolutePath}")
                .let { candidates.first() }
    }

    @Test
    fun noDeadSdk26GuardsOutsideMainActivity() {
        val notifications = repoFile(
            "app/src/main/java/com/samavod/vod/OperationNotifications.kt"
        ).readText()
        val scanService = repoFile(
            "app/src/main/java/com/samavod/vod/RemoteScanService.kt"
        ).readText()
        assertFalse(notifications.contains("SDK_INT>=26"))
        assertFalse(notifications.contains("SDK_INT >= 26"))
        assertFalse(scanService.contains("SDK_INT>=26"))
        assertFalse(scanService.contains("SDK_INT >= 26"))
        // The notification channels and foreground start must remain.
        assertTrue(notifications.contains("createNotificationChannel"))
        assertTrue(scanService.contains("createNotificationChannel"))
        assertTrue(scanService.contains("startForegroundService"))
    }

    @Test
    fun unusedPaletteColorsStayRemovedAndBrandStays() {
        val colors = repoFile("app/src/main/res/values/colors.xml").readText()
        assertTrue(colors.contains("name=\"brand\""))
        for (removed in listOf(
            "brand_dark", "surface", "ink", "surface_card",
            "surface_secondary", "teal", "text_secondary"
        )) {
            assertFalse("unused color $removed returned", colors.contains("name=\"$removed\""))
        }
    }

    @Test
    fun adaptiveIconHasNoObsoleteV26Qualifier() {
        val icon = repoFile(
            "app/src/main/res/mipmap-anydpi/ic_launcher.xml"
        ).readText()
        assertTrue(icon.contains("<adaptive-icon"))
        assertTrue(icon.contains("@drawable/ic_samavod_foreground"))
        for (candidate in listOf(
            File("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml"),
            File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml")
        )) {
            assertFalse(
                "obsolete v26 icon qualifier returned: $candidate",
                candidate.isFile
            )
        }
    }
}
