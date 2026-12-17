package com.samavod.vod

/**
 * Prompt 16 file-metadata display consumer.
 *
 * `show_file_size` / `show_file_modified` were only read once into
 * MainActivity fields at onCreate, so a restored or externally changed value
 * (backup restore, another screen) never reached the file cards until the
 * process restarted, and no code outside MainActivity could honour them.
 * This pure policy is the single decision display code consults, fed by the
 * fresh [SettingsRepository.showFileSize] / [SettingsRepository.showFileModified]
 * readers; it performs no I/O and preserves the existing card semantics:
 * folders show only the folder label, files show size then modified date,
 * each only when its toggle is on and its label is present.
 */
internal object FileMetadataDisplayPolicy {

    fun metadata(
        isDir: Boolean,
        sizeLabel: String?,
        modifiedLabel: String?,
        showFileSize: Boolean,
        showFileModified: Boolean,
        rtl: Boolean
    ): List<String> {
        if (isDir) return listOf(if (rtl) "مجلد" else "Folder")
        val parts = mutableListOf<String>()
        if (showFileSize && !sizeLabel.isNullOrBlank()) parts += sizeLabel
        if (showFileModified && !modifiedLabel.isNullOrBlank()) parts += modifiedLabel
        return parts
    }

    /** Joined card line, or null when there is nothing to show. */
    fun line(
        isDir: Boolean,
        sizeLabel: String?,
        modifiedLabel: String?,
        showFileSize: Boolean,
        showFileModified: Boolean,
        rtl: Boolean
    ): String? = metadata(isDir, sizeLabel, modifiedLabel, showFileSize, showFileModified, rtl)
        .takeIf { it.isNotEmpty() }
        ?.joinToString("  •  ")
}
