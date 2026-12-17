package com.samavod.vod

/**
 * Prompt 14 favorites search outside MainActivity.
 *
 * The favorites screen filtered with a raw case-insensitive `contains`
 * over label/path/account URL, so Arabic spelling variants found
 * nothing and searching by the account name shown on the row never
 * matched. The folding itself lives in [ArabicSearch], shared with
 * [RecentSearch]; a blank query returns the entries untouched, in
 * their incoming order — sorting stays [FavoriteSort]'s job.
 */
internal object FavoriteSearch {

    /**
     * Entries matching [query]. [accountName] resolves an account URL to
     * the profile name displayed on the row, or null when the account is
     * unavailable; the URL itself stays searchable either way.
     */
    fun filter(
        entries: List<FavoriteEntry>,
        query: String,
        accountName: (String) -> String? = { null }
    ): List<FavoriteEntry> {
        val tokens = ArabicSearch.tokens(query)
        if (tokens.isEmpty()) return entries
        return entries.filter { entry ->
            ArabicSearch.matches(
                tokens,
                arrayOf(entry.label, entry.path, entry.account, accountName(entry.account))
            )
        }
    }

    /** Whether one favorite matches [query]; blank queries match all. */
    fun matches(entry: FavoriteEntry, query: String, accountName: String? = null): Boolean =
        ArabicSearch.matches(query, entry.label, entry.path, entry.account, accountName)
}
