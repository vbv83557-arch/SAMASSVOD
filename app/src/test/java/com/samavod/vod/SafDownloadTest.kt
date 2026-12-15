package com.samavod.vod

import android.content.Context
import android.net.Uri
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SafDownloadTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun successfulDownloadCopiesStagedFileToTarget() {
        val target = File(context.cacheDir, "target.bin").apply { writeText("old") }
        SafDownload.downloadTo(context, Uri.fromFile(target), 3) { it.write("new".toByteArray()) }
        assertEquals("new", target.readText())
    }

    @Test
    fun failedDownloadLeavesTargetUntouched() {
        val target = File(context.cacheDir, "target-fail.bin").apply { writeText("old") }
        assertThrows(IllegalStateException::class.java) {
            SafDownload.downloadTo(context, Uri.fromFile(target), -1) {
                it.write("partial".toByteArray())
                throw IllegalStateException("network failed")
            }
        }
        assertEquals("old", target.readText())
    }

    @Test
    fun sizeMismatchLeavesTargetUntouched() {
        val target = File(context.cacheDir, "target-size.bin").apply { writeText("old") }
        assertThrows(IllegalStateException::class.java) {
            SafDownload.downloadTo(context, Uri.fromFile(target), 10) {
                it.write("short".toByteArray())
            }
        }
        assertEquals("old", target.readText())
    }
}
