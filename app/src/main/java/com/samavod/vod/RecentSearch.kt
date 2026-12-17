package com.samavod.vod

/**
 * Prompt 14 recent-history search outside MainActivity.
 *
 * The recent screen filtered folders and files with a raw
 * case-insensitive `contains` over path/label/account URL, so the same
 * Arabic spelling variants [FavoriteSearch] already handles found
 * nothing here, and searching by the account name shown on the row
 * never matched. This applies the shared [ArabicSearch] folding to
 * both halves of the screen; a blank query returns the entries
 * untouched, in their newest-first order.
 */
internal object RecentSearch {

    /**
     * Recent files matching [query]. [accountName] resolves an account
     * URL to the profile name displayed on the row, or null when the
     * account is unavailable; the URL itself stays searchable either way.
     */
    fun filterFiles(
        entries: List<RecentFileEntry>,
        query: String,
        accountName: (String) -> String? = { null }
    ): List<RecentFileEntry> {
        val tokens = ArabicSearch.tokens(query)
        if (tokens.isEmpty()) return entries
        return entries.filter { entry ->
            ArabicSearch.matches(
                tokens,
                arrayOf(entry.label, entry.path, entry.account, accountName(entry.account))
            )
        }
    }

    /**
     * Recent folders matching [query], as the (account, path, opened)
     * triples [ScanDatabase.recent] returns. The folder's own name is
     * the last path segment, so it is searchable through the path.
     */
    fun filterFolders(
        folders: List<Triple<String, String, Long>>,
        query: String,
        accountName: (String) -> String? = { null }
    ): List<Triple<String, String, Long>> {
        val tokens = ArabicSearch.tokens(query)
        if (tokens.isEmpty()) return folders
        return folders.filter { (account, path, _) ->
            ArabicSearch.matches(tokens, arrayOf(path, account, accountName(account)))
        }
    }
}
