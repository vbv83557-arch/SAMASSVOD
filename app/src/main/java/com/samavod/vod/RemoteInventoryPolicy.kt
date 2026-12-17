package com.samavod.vod

/**
 * Prompt 12 remote-inventory (`remote_inventory`) canonicalisation
 * outside MainActivity.
 *
 * Live scan commits write scanner rows as-is, but the backup paths
 * (restoreSnapshot cloud group, incremental upserts through
 * saveRemoteInventory) inserted account/path/name/size/hash raw:
 * - a padded or trailing-slash account orphaned every restored row
 *   from remoteInventory(account.baseUrl) while it kept being
 *   re-exported, and "//Movies//a.mkv", "/Movies/" and the relative
 *   "Movies/a.mkv" twinned against "/Movies/a.mkv" -- double counts,
 *   double size, and a subtree/remove that never reached the twin;
 * - a blank name stored mime application/octet-stream, so the file
 *   vanished from recent videos and showed nameless;
 * - a negative size subtracted from the known-total-size card, and
 *   a whitespace hash grouped unrelated files as duplicates.
 *
 * Canonical form trims the account the way AccountRepository.save
 * stores baseUrl, makes the path account-absolute with repeated
 * slashes and "." segments collapsed (".." kept as written, never
 * resolved into a different folder), falls back to the last path
 * segment for a blank name, floors size at 0, and trims
 * modified/hash with a blank hash becoming null. Host-case/port
 * account spelling stays distinct, exactly as the stored baseUrl
 * does; healing already-stored padded-account rows needs a
 * migration and is not claimed here.
 */
internal object RemoteInventoryPolicy {

    data class Entry(
        val account: String,
        val path: String,
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val modified: String,
        val hash: String?,
        val thumbnail: String?
    ) {
        fun toFileItem(): FileItem = FileItem(
            name, path, isDirectory, size, modified,
            hash = hash, thumbnail = thumbnail
        )
    }

    // One account identity everywhere: the same normalisation
    // favorites/recent, automation-rule accounts, orphan cleanup and
    // the token key already use (lowercase scheme/host, default port
    // dropped, no trailing slash; a non-default port or base path is
    // a different account and stays). Trim-only canonicalisation here
    // orphaned the whole index when the account was re-added as
    // "https://Example.COM:443/": favorites still recognised it, but
    // remoteInventory/counters/clear read a different account.
    fun canonicalAccount(account: String): String =
        AccountTokenKey.normalize(account)

    fun canonicalPath(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isBlank()) return ""
        val segments = trimmed.split('/').filter { it.isNotEmpty() && it != "." }
        if (segments.isEmpty()) return "/"
        return "/" + segments.joinToString("/")
    }

    fun canonicalName(name: String, path: String): String {
        val clean = name.trim().substringAfterLast('/').trim()
        if (clean.isNotBlank()) return clean
        return path.substringAfterLast('/').ifBlank { "" }
    }

    fun canonical(
        account: String,
        name: String,
        path: String,
        isDirectory: Boolean,
        size: Long,
        modified: String,
        hash: String?,
        thumbnail: String? = null
    ): Entry? {
        val cleanAccount = canonicalAccount(account)
        val cleanPath = canonicalPath(path)
        if (cleanAccount.isBlank() || cleanPath.isBlank()) return null
        return Entry(
            account = cleanAccount,
            path = cleanPath,
            name = canonicalName(name, cleanPath),
            isDirectory = isDirectory,
            size = size.coerceAtLeast(0L),
            modified = modified.trim(),
            hash = hash?.trim()?.ifBlank { null },
            thumbnail = VodThumbnailPolicy.persistableThumbnail(thumbnail)
        )
    }

    fun canonical(account: String, item: FileItem): Entry? = canonical(
        account, item.name, item.path, item.isDirectory, item.size,
        item.modified, item.hash, item.thumbnail
    )
}
