package com.samavod.vod

/**
 * Prompt 12 temporary-scan (`temporary_scan`) canonicalisation
 * outside MainActivity.
 *
 * A TEMP scan replaced rows by exact account spelling and stored
 * scanner rows raw: a padded/trailing-slash account left the old
 * rows behind as a second, stale temporary library that the exact
 * read never reached, "//Movies//a.mkv" twinned "/Movies/a.mkv",
 * a blank name showed nameless, a negative size subtracted from
 * totals, and a whitespace hash grouped unrelated files.
 *
 * Rows reuse the remote-inventory canonical form; the root is an
 * account-absolute path defaulting to "/".
 */
internal object TemporaryScanPolicy {

    fun canonicalAccount(account: String): String =
        RemoteInventoryPolicy.canonicalAccount(account)

    fun canonicalRoot(root: String): String =
        RemoteInventoryPolicy.canonicalPath(root).ifBlank { "/" }

    fun canonical(account: String, item: FileItem): RemoteInventoryPolicy.Entry? =
        RemoteInventoryPolicy.canonical(account, item)

    fun canonical(
        account: String, name: String, path: String, isDirectory: Boolean,
        size: Long, modified: String, hash: String?
    ): RemoteInventoryPolicy.Entry? = RemoteInventoryPolicy.canonical(
        account, name, path, isDirectory, size, modified, hash
    )

    /** SQL predicate matching every stored spelling of the account. */
    const val ACCOUNT_MATCH = "trim(rtrim(trim(account_url),'/'))=?"
}
