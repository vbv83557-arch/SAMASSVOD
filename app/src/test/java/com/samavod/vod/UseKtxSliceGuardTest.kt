package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * HANA-107: guard for the bounded UseKtx lint slice outside MainActivity.
 *
 * The slice converted 16 sites in five small files to core-ktx extensions
 * (String.toUri, Int.toDrawable, SharedPreferences.edit). This test pins
 * that state so a later edit cannot silently reintroduce the flagged
 * patterns in those files, and pins the durability semantics that made
 * the slice safe:
 *
 * - RemoteScanService quota writes that used commit() must stay
 *   synchronous via edit(commit = true). Since batch 11 task 101 (#310)
 *   merged, that includes the throttled heartbeat: an apply() still queued
 *   when the process is killed would lose exactly the slice the heartbeat
 *   exists to bound.
 * - SecureStore and ScheduledBackupService were deliberately NOT
 *   converted: they check the Boolean result of commit(), while the KTX
 *   edit extension returns Unit, so converting them would drop the
 *   failure signal. Their checked commit() calls must remain.
 */
class UseKtxSliceGuardTest {

    private fun repoFile(relativeFromRepoRoot: String): File {
        val candidates = listOf(
            File(relativeFromRepoRoot),
            File(relativeFromRepoRoot.removePrefix("app/"))
        )
        return candidates.firstOrNull { it.isFile }
            ?: fail("Cannot locate $relativeFromRepoRoot from ${File(".").absolutePath}")
                .let { candidates.first() }
    }

    private fun source(name: String): String =
        repoFile("app/src/main/java/com/samavod/vod/$name").readText()

    @Test
    fun convertedFilesKeepKtxFormsAndDropFlaggedPatterns() {
        val fileOps = source("FileOps.kt")
        assertTrue(fileOps.contains("import androidx.core.net.toUri"))
        assertEquals(4, Regex("""item\.uri\.toUri\(\)""").findAll(fileOps).count())
        assertFalse(fileOps.contains("Uri.parse("))

        val cache = source("CacheManager.kt")
        assertTrue(cache.contains("import androidx.core.content.edit"))
        assertFalse(cache.contains(".apply()"))
        // invalidate/invalidatePrefix/clear check commit() results (durable
        // cache clear); KTX edit returns Unit, so those stay unconverted.
        assertEquals(3, Regex("""\.commit\(\)""").findAll(cache).count())

        val contrast = source("Contrast.kt")
        assertTrue(contrast.contains("import androidx.core.content.edit"))
        assertFalse(contrast.contains(".edit()."))

        val help = source("HelpCenterDialog.kt")
        assertTrue(help.contains("import androidx.core.graphics.drawable.toDrawable"))
        assertTrue(help.contains("Ds.card().toDrawable()"))
        assertFalse(help.contains("ColorDrawable("))

        val remote = source("RemoteScanService.kt")
        assertTrue(remote.contains("import androidx.core.content.edit"))
        assertFalse(remote.contains(".edit()."))
    }

    @Test
    fun remoteScanQuotaCommitsStaySynchronous() {
        val remote = source("RemoteScanService.kt")
        // Session start, the throttled heartbeat (task 101), and both
        // session-end paths commit durably; all four must remain
        // commit-style after the slice.
        assertEquals(
            4,
            Regex("""\.edit\(commit\s*=\s*true\)""").findAll(remote).count()
        )
        // No plain apply-style edit { ... } write of the open-session key
        // may remain: the heartbeat is commit-style since task 101.
        assertEquals(
            0,
            Regex("""\.edit\{putString\(QUOTA_OPEN_KEY""").findAll(remote).count()
        )
    }

    @Test
    fun checkedCommitSitesStayUnconverted() {
        // KTX edit returns Unit, so these checked commit() results cannot
        // be expressed with it without losing failure detection.
        val secure = source("SecureStore.kt")
        assertTrue(secure.contains("check("))
        assertEquals(2, Regex("""\.commit\(\)""").findAll(secure).count())

        val scheduled = source("ScheduledBackupService.kt")
        assertEquals(2, Regex("""\.commit\(\)""").findAll(scheduled).count())
    }
}
