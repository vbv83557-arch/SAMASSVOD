package com.samavod.vod

/**
 * Safety-critical transfer decisions must never be made from a stale cached
 * directory listing. OpenListRepository falls back to the cache when a
 * refresh fails and marks the page [DirectoryPage.fromStaleCache]; such a
 * page may predate a destination file (so a conflict check would miss it
 * and an upload would silently overwrite it), may miss source children
 * (so a move would delete files that were never copied), or may claim a
 * source item is gone when its deletion actually failed. The same rule is
 * already applied to delete verification and scan reconciliation.
 */
internal object TransferFreshListingPolicy {
    fun isFresh(page: DirectoryPage): Boolean = !page.fromStaleCache

    /** Throws with a retryable, explicit message when [page] is stale. */
    fun requireFresh(page: DirectoryPage, purpose: String): DirectoryPage {
        if (page.fromStaleCache) {
            throw IllegalStateException(
                "$purpose requires a fresh directory listing; " +
                    "the server could not be reached and only a stale cached listing is available, " +
                    "so nothing was overwritten or deleted"
            )
        }
        return page
    }
}
