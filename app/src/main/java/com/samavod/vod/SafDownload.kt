package com.samavod.vod

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object SafDownload {
    /**
     * Buffer for copying whole media files. Kotlin's copyTo default is
     * 8 KiB, so staging a multi-gigabyte download to its SAF destination
     * (and FileOps.copy of a local item) issued one read/write pair per
     * 8 KiB. 128 KiB cuts those syscalls sixteen-fold for a single
     * transient allocation, matching the spirit of Connection's existing
     * 32 KiB network buffer. Bytes copied and error behavior are
     * unchanged: copyTo still stops at end of stream and propagates I/O
     * failures to the caller.
     */
    internal const val COPY_BUFFER_BYTES = 128 * 1024

    internal fun copyLarge(input: java.io.InputStream, output: java.io.OutputStream): Long =
        input.copyTo(output, COPY_BUFFER_BYTES)


    /**
     * Prompt 16 download-network policy, as a pure decision so it is testable
     * without a live network: any-network always allows; unmetered-only
     * blocks a metered connection. A download already running is not cut
     * off mid-file — the gate is checked once, before any byte is fetched.
     */
    internal fun networkAllows(policy: DownloadNetworkPolicy, metered: Boolean): Boolean =
        policy == DownloadNetworkPolicy.ANY || !metered

    fun downloadTo(
        context: Context,
        target: Uri,
        expectedSize: Long,
        download: (java.io.OutputStream) -> Unit
    ) {
        // Enforce the setting at the single download-engine entry point, so
        // both the immediate and the restored-operation paths obey it. The
        // failure message follows the in-app language and tells the user the
        // next step instead of failing with a generic network error.
        val settings = SettingsRepository(context).read()
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        // Item 136 gate unification: unknown network state blocks under
        // UNMETERED_ONLY (DownloadNetworkGatePolicy), instead of the old
        // networkAllows treating unknown as allowed. Intentional change.
        val metered = connectivity?.isActiveNetworkMetered
        val decision = DownloadNetworkGatePolicy.decide(settings.downloadNetworkPolicy, metered)
        DownloadNetworkGatePolicy.message(decision, settings.language == "ar")?.let {
            throw IllegalStateException(it)
        }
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
            output.use { staged.inputStream().use { input -> copyLarge(input, it) } }
        } finally {
            staged.delete()
        }
    }
}
