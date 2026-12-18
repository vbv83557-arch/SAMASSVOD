package com.samavod.vod

import android.content.Context
import android.net.Uri
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Item 15, gap 1 of the task-262 coverage map (data safety across SAF and
 * backup): the JVM-testable slice of [SafDownload] destination handling.
 * A real SAF picker, a revoked URI grant and provider behaviour on a device
 * stay NOT_RUN; these pin what the staging design must guarantee before any
 * byte reaches the chosen destination, and that no staged `.part` file is
 * left behind on any path.
 */
@RunWith(RobolectricTestRunner::class)
class SafDownloadDestinationSafetyTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun stagedPartFiles(): Set<String> =
        context.cacheDir.listFiles()
            ?.filter { it.name.startsWith("samavod_download_") && it.name.endsWith(".part") }
            ?.map { it.name }
            ?.toSet()
            ?: emptySet()

    @Test
    fun zeroByteDownloadReplacesTargetWithEmptyFile() {
        val target = File(context.cacheDir, "target-zero.bin").apply { writeText("old") }
        SafDownload.downloadTo(context, Uri.fromFile(target), 0) { }
        assertEquals("", target.readText())
        assertEquals(0L, target.length())
    }

    @Test
    fun unknownSizeDownloadSucceedsWithoutSizeGate() {
        val target = File(context.cacheDir, "target-unknown.bin").apply { writeText("old") }
        SafDownload.downloadTo(context, Uri.fromFile(target), -1) {
            it.write("payload".toByteArray())
        }
        assertEquals("payload", target.readText())
    }

    @Test
    fun unopenableDestinationFailsAndLeavesNoStagedPartFile() {
        // A directory stands in for a destination the provider refuses to
        // open for writing: the staged download completes, the destination
        // open fails, and nothing may be left staged in the cache.
        val destination = File(context.cacheDir, "destination-dir").apply { mkdirs() }
        val before = stagedPartFiles()
        assertThrows(Exception::class.java) {
            SafDownload.downloadTo(context, Uri.fromFile(destination), 3) {
                it.write("new".toByteArray())
            }
        }
        assertTrue(destination.isDirectory)
        assertEquals(before, stagedPartFiles())
    }

    @Test
    fun failedDownloadLeavesNoStagedPartFile() {
        val target = File(context.cacheDir, "target-cleanup-fail.bin").apply { writeText("old") }
        val before = stagedPartFiles()
        assertThrows(IllegalStateException::class.java) {
            SafDownload.downloadTo(context, Uri.fromFile(target), -1) {
                it.write("partial".toByteArray())
                throw IllegalStateException("network failed")
            }
        }
        assertEquals("old", target.readText())
        assertEquals(before, stagedPartFiles())
    }

    @Test
    fun sizeMismatchLeavesNoStagedPartFile() {
        val target = File(context.cacheDir, "target-cleanup-size.bin").apply { writeText("old") }
        val before = stagedPartFiles()
        assertThrows(IllegalStateException::class.java) {
            SafDownload.downloadTo(context, Uri.fromFile(target), 10) {
                it.write("short".toByteArray())
            }
        }
        assertEquals("old", target.readText())
        assertEquals(before, stagedPartFiles())
    }

    @Test
    fun successfulDownloadLeavesNoStagedPartFile() {
        val target = File(context.cacheDir, "target-cleanup-ok.bin").apply { writeText("old") }
        val before = stagedPartFiles()
        SafDownload.downloadTo(context, Uri.fromFile(target), 3) {
            it.write("new".toByteArray())
        }
        assertEquals("new", target.readText())
        assertEquals(before, stagedPartFiles())
    }
}
