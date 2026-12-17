package com.samavod.vod

/**
 * Prompt 12 local-media (`media` / backup `localFiles`)
 * canonicalisation outside MainActivity.
 *
 * Live scans write SAF rows as-is, but both backup restore paths
 * (snapshot `localFiles`, incremental `localUpserts`) inserted
 * name/uri/size/mime/modified/hash raw through put():
 * - a padded uri twinned against the trimmed one under the UNIQUE
 *   constraint, so count/totalSize double-counted one file and
 *   remove(uri) / localScannedIndex missed the twin; a padded
 *   " null " uri passed the blank check and stored a dead row;
 * - a blank name showed nameless and never matched search, and a
 *   missing mime defaulted to application/octet-stream, so a
 *   restored video vanished from recentVideos and the video filter
 *   even though its name carried the extension;
 * - a negative size subtracted from the known total, a future
 *   modified pinned the row atop recent videos forever, a future
 *   scanned was never pruned as stale, and a whitespace hash
 *   grouped unrelated files as duplicates.
 *
 * Canonical form trims the uri (blank or "null" in any spelling is
 * no identity), falls back to the uri's last segment for a blank
 * name, lower-cases the mime without parameters and derives it
 * from the name extension when blank or the generic octet-stream
 * default, floors size at 0, clamps modified/scanned to [0, now],
 * and trims the hash. A specific stored mime is never overridden.
 */
internal object LocalMediaPolicy {

    data class Entry(
        val id: Long,
        val name: String,
        val uri: String,
        val size: Long,
        val mime: String,
        val modified: Long,
        val hash: String,
        val scanned: Long
    ) {
        fun toMediaItem(): MediaItem =
            MediaItem(id, name, uri, size, mime, modified, hash)
    }

    fun canonicalUri(uri: String): String {
        val clean = uri.trim()
        return if (clean.equals("null", ignoreCase = true)) "" else clean
    }

    fun canonicalName(name: String, uri: String): String {
        val clean = name.trim().substringAfterLast('/').trim()
        if (clean.isNotBlank() && !clean.equals("null", ignoreCase = true)) {
            return clean
        }
        val segment = uri.substringBefore('?').substringBefore('#')
            .trimEnd('/').substringAfterLast('/')
        return percentDecode(segment).substringAfterLast('/').trim()
    }

    private fun percentDecode(value: String): String {
        if ('%' !in value) return value
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < value.length) {
            val hex = if (value[i] == '%' && i + 2 < value.length) {
                value.substring(i + 1, i + 3).toIntOrNull(16)
            } else null
            if (hex != null) {
                bytes.write(hex)
                i += 3
            } else {
                bytes.write(value[i].toString().toByteArray(Charsets.UTF_8))
                i++
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    fun mimeForName(name: String): String =
        when (name.substringAfterLast('.', "").lowercase()) {
            "mkv", "mp4", "avi", "mov", "wmv", "flv", "webm",
            "m4v", "ts", "mpg", "mpeg" -> "video/*"
            "srt", "ass", "ssa", "vtt", "sub" -> "text/*"
            "mp3", "aac", "flac", "wav", "m4a" -> "audio/*"
            else -> "application/octet-stream"
        }

    fun canonicalMime(mime: String, name: String): String {
        val clean = mime.substringBefore(';').trim().lowercase()
        if (clean.isBlank() || clean == "application/octet-stream" ||
            clean.equals("null", ignoreCase = true)
        ) {
            return mimeForName(name)
        }
        return clean
    }

    fun canonical(
        id: Long,
        name: String,
        uri: String,
        size: Long,
        mime: String,
        modified: Long,
        hash: String,
        scanned: Long = 0L,
        now: Long = System.currentTimeMillis()
    ): Entry? {
        val cleanUri = canonicalUri(uri)
        if (cleanUri.isBlank()) return null
        val cleanName = canonicalName(name, cleanUri)
        return Entry(
            id = id,
            name = cleanName,
            uri = cleanUri,
            size = size.coerceAtLeast(0L),
            mime = canonicalMime(mime, cleanName),
            modified = modified.coerceIn(0L, now),
            hash = hash.trim(),
            scanned = scanned.coerceIn(0L, now)
        )
    }
}
