package com.samavod.vod

/**
 * Decides whether a paged directory listing used by a transfer is finished.
 *
 * The server-reported [total] is never trusted on its own: a stale or wrong
 * total that understates the real count would otherwise hide source children
 * (deleted with the source folder on move) or an existing destination item
 * (silently overwritten). A full page therefore always probes one more page,
 * and a short page that contradicts a larger total is inconsistent rather
 * than complete, so callers abort and retain the source instead of acting
 * on a listing that cannot be proven complete.
 */
internal object TransferListingPaginationPolicy {
    enum class Decision { MORE, COMPLETE, INCONSISTENT, TOO_LARGE }

    const val MAX_PAGES = 1000

    fun decide(page: Int, pageSize: Int, returned: Int, total: Int): Decision {
        require(page >= 1 && pageSize > 0 && returned >= 0)
        val seenBeforePage = (page - 1).toLong() * pageSize
        if (returned > pageSize) {
            // The server ignored the requested page size; paging cannot be
            // proven to cover the claimed total, so only a total already
            // covered by this oversized page is complete.
            return if (total.toLong() <= seenBeforePage + returned) Decision.COMPLETE
            else Decision.INCONSISTENT
        }
        if (returned < pageSize) {
            // A short page proves the end unless the total claims entries
            // that never arrived.
            return if (total.toLong() > seenBeforePage + returned) Decision.INCONSISTENT
            else Decision.COMPLETE
        }
        // Full page: more entries may exist whatever the total claims.
        return if (page >= MAX_PAGES) Decision.TOO_LARGE else Decision.MORE
    }
}
