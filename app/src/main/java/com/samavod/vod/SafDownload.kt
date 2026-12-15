package com.samavod.vod

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object SafDownload {
    fun downloadTo(
        context: Context,
        target: Uri,
        expectedSize: Long,
        download: (java.io.OutputStream) -> Unit
    ) {
        val staged = File.createTempFile("samavod_download_", ".part", context.cacheDir)
        try {
            FileOutputStream(staged).use(download)
            if (expectedSize >= 0 && staged.length() != expectedSize) {
                throw IllegalStateException(
                    "Downloaded size ${staged.length()} does not match expected $expectedSize"
                )
            }
            val output = context.contentResolver.openOutputStream(target, "wt")
                ?: throw IllegalStateException("Cannot open selected destination")
            output.use { staged.inputStream().use { input -> input.copyTo(it) } }
        } finally {
            staged.delete()
        }
    }
}
