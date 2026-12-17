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
 * Canonical form is the spelling AccountRepository.save stores
 * (trimmed, no trailing slash); the token column is never carried
 * here and stays empty. Host-case/port spelling stays distinct,
 * exactly as the stored baseUrl does.
 */
internal object SourceAccountPolicy {

    fun canonicalUrl(url: String): String = url.trim().trimEnd('/')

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

    /** SQL predicate matching every stored spelling of [url]. */
    const val URL_MATCH = "trim(rtrim(trim(url),'/'))=?"
}
