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

    /**
     * Item 136: the one download-network gate every byte-fetching entry
     * point consults before starting — SAF downloads below, in-app file
     * previews, and cross-account transfers (whose bytes stream through
     * this device: CrossAccountTransfer downloads from the source and
     * uploads to the target). Returns the localized block message, or
     * null when the download may start. Unknown network state blocks
     * under UNMETERED_ONLY (DownloadNetworkGatePolicy), instead of the
     * old networkAllows treating unknown as allowed. Same-server
     * copy/move, uploads and external-player streaming fetch no bytes
     * through the app and stay outside this gate, matching the setting
     * text. A transfer/download already running is not cut off mid-file.
     */
    internal fun downloadBlockMessage(context: Context): String? {
        val settings = SettingsRepository(context).read()
        val metered = context.getSystemService(ConnectivityManager::class.java)
            ?.isActiveNetworkMetered
        val decision = DownloadNetworkGatePolicy.decide(settings.downloadNetworkPolicy, metered)
        return DownloadNetworkGatePolicy.message(decision, settings.language == "ar")
    }

    fun downloadTo(
        context: Context,
        target: Uri,
        expectedSize: Long,
        download: (java.io.OutputStream) -> Unit
    ) {
        // Enforce the setting at the download-engine entry point, so both
        // the immediate and the restored-operation paths obey it.
        downloadBlockMessage(context)?.let { throw IllegalStateException(it) }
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
