package com.samavod.vod

/** Searches saved metadata only; it never opens or downloads file content. */
internal object OfflineIndexSearch {
    fun filter(
        entries: List<Pair<AccountProfile, FileItem>>,
        query: String,
        accountUrl: String? = null,
        limit: Int = 500
    ): List<Pair<AccountProfile, FileItem>> {
        val capped = limit.coerceAtLeast(0)
        if (capped == 0 || entries.isEmpty()) return emptyList()
        val term = query.trim()
        // Account identity is canonical (P12): a scope spelled with another
        // case/default port/trailing slash is the same saved account, while a
        // non-default port stays a different account.
        val scope = accountUrl?.takeIf { it.isNotBlank() }
            ?.let { AccountTokenKey.normalize(it) }
        // Blank term with no account scope matches everything up to the cap;
        // the invariants are decided once instead of per entry.
        if (scope == null && term.isBlank()) return entries.take(capped)

        val result = ArrayList<Pair<AccountProfile, FileItem>>(minOf(capped, entries.size))
        // The account-name match depends only on the name and the term, and
        // entries arrive grouped by account, so memoize the last name checked
        // instead of rescanning it for every row of the same account. It is
        // checked first: when the account itself matches, every row of that
        // account is a result, so the per-row name/path scans are skipped
        // entirely instead of being paid before the account check. When it
        // does not match, only the memoized boolean is consulted per row.
        // The canonical scope match is memoized the same way per baseUrl.
        var lastAccountName: String? = null
        var lastAccountMatches = false
        var lastBaseUrl: String? = null
        var lastScopeMatches = false
        for (entry in entries) {
            if (scope != null) {
                if (entry.first.baseUrl != lastBaseUrl) {
                    lastBaseUrl = entry.first.baseUrl
                    lastScopeMatches =
                        AccountTokenKey.normalize(entry.first.baseUrl) == scope
                }
                if (!lastScopeMatches) continue
            }
            if (term.isNotBlank()) {
                val accountName = entry.first.name
                if (accountName != lastAccountName) {
                    lastAccountName = accountName
                    lastAccountMatches = accountName.contains(term, ignoreCase = true)
                }
                if (!lastAccountMatches &&
                    !entry.second.name.contains(term, ignoreCase = true) &&
                    !entry.second.path.contains(term, ignoreCase = true)
                ) continue
            }
            result.add(entry)
            if (result.size == capped) break
        }
        return result
    }
}
