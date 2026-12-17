package com.samavod.vod

/**
 * Prompt 12 saved scan pages (`remote_scan_page_items` plus the
 * page cursor on `remote_scan_checkpoint`) canonicalisation
 * outside MainActivity.
 *
 * A resumed folder trusts these rows as its already-fetched pages,
 * but they were stored and read raw:
 * - a folder spelled "//Movies//" twinned "/Movies": the exact
 *   read missed the saved pages, the exact reset/delete left the
 *   twin behind to resurrect on a later resume, and
 *   beginRemoteScanFolder reset the cursor for the same folder in
 *   another spelling, discarding fetched pages;
 * - the same item saved on two pages (the listing shifted between
 *   fetches) came back twice, double-counting the folder and
 *   queueing a child folder twice;
 * - a blank name stayed nameless (only a null name fell back), a
 *   negative size subtracted from totals, a whitespace hash
 *   grouped unrelated files, and a signed thumbnail stored by an
 *   older build was handed back as-is;
 * - page 0/negative and a negative total were stored, so the
 *   cursor claimed a next page the resume check (page > 1) could
 *   never validate, and a padded first-page fingerprint never
 *   matched the computed one, forcing a needless page reset.
 *
 * Canonical form reuses the remote-inventory path/name rules,
 * floors page at 1 and total at 0, trims the fingerprint, and
 * collapses items by canonical path (the later page wins).
 */
internal object RemoteScanPagePolicy {

    fun canonicalFolder(path: String): String =
        RemoteInventoryPolicy.canonicalPath(path).ifBlank { "/" }

    /** Blank stays blank: no active folder is not the root folder. */
    fun canonicalActivePath(path: String): String =
        if (path.isBlank()) "" else canonicalFolder(path)

    fun canonicalPage(page: Int): Int = page.coerceAtLeast(1)

    fun canonicalTotal(total: Int): Int = total.coerceAtLeast(0)

    fun canonicalFingerprint(fingerprint: String): String = fingerprint.trim()

    fun canonical(item: FileItem): FileItem? = canonical(
        item.name, item.path, item.isDirectory, item.size,
        item.modified, item.hash, item.thumbnail
    )

    fun canonical(
        name: String,
        path: String,
        isDirectory: Boolean,
        size: Long,
        modified: String,
        hash: String?,
        thumbnail: String?
    ): FileItem? {
        val cleanPath = RemoteInventoryPolicy.canonicalPath(path)
        if (cleanPath.isBlank()) return null
        return FileItem(
            name = RemoteInventoryPolicy.canonicalName(name, cleanPath),
            path = cleanPath,
            isDirectory = isDirectory,
            size = size.coerceAtLeast(0L),
            modified = modified.trim(),
            hash = hash?.trim()?.ifBlank { null },
            thumbnail = VodThumbnailPolicy.persistableThumbnail(thumbnail)
        )
    }
}
