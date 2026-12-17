package com.samavod.vod

/**
 * Prompt 12 source-account (`sources`) canonicalisation outside
 * MainActivity.
 *
 * Re-saving an existing account went through CONFLICT_REPLACE, which
 * deletes the row and inserts defaults: editing the active account
 * silently deactivated it (no active account left), dropped its
 * protection until setAccount ran, and changed its id. Stored or
 * restored spellings (" https://host/ ", tier " temp ", a blank
 * name) also twinned accounts, because every lookup matched the url
 * exactly -- activateAccount even cleared every active flag before
 * discovering its padded target matched nothing.
 *
 * Canonical form is the one account identity every other table now
 * uses (AccountTokenKey.normalize: lowercase scheme/host, default
 * port dropped, no trailing slash; a non-default port or base path
 * stays a different account). Trim-only canonicalisation here was
 * the last holdout: re-adding the account as
 * "https://Example.COM:443/" twinned its source row while
 * favorites/inventory recognised it, splitting the active flag
 * across two rows and making activate/set/remove with the other
 * spelling miss. The token column is never carried here and stays
 * empty.
 */
internal object SourceAccountPolicy {

    fun canonicalUrl(url: String): String = AccountTokenKey.normalize(url)

    fun isValidUrl(url: String): Boolean {
        val clean = canonicalUrl(url)
        val host = clean.removePrefix("https://").removePrefix("http://")
        return (clean.startsWith("https://") || clean.startsWith("http://")) &&
            host.isNotBlank() && host.none { it.isWhitespace() }
    }

    fun hostOf(url: String): String = canonicalUrl(url)
        .removePrefix("https://").removePrefix("http://")
        .substringBefore('/')

    fun canonicalName(name: String, url: String): String =
        name.trim().ifBlank { hostOf(url) }

    fun canonicalTier(name: String, tier: String): String {
        val raw = tier.trim().uppercase()
        return AccountSafety.tierFor(name, if (raw == "TEMP") "TEMP" else "FULL")
    }

    fun canonicalPath(path: String): String =
        RemoteInventoryPolicy.canonicalPath(path).ifBlank { "/" }
}
