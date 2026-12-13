package com.samavod.vod

/**
 * Prevents overlapping first-page and "load more" requests.
 * A new search/listing supersedes the previous loading state; only a completed
 * current request reopens pagination.
 */
internal class RemotePageLoadGate {
    @Volatile private var loading = false
    @Volatile private var paginationBlocked = false

    @Synchronized
    fun startNewRequest() {
        paginationBlocked = false
        loading = true
    }

    @Synchronized
    fun tryBeginPage(): Boolean {
        if (loading || paginationBlocked) return false
        loading = true
        return true
    }

    /** Stops repeated page requests after an empty or duplicate-only response. */
    @Synchronized
    fun blockPagination() {
        paginationBlocked = true
        loading = false
    }

    fun isPaginationBlocked(): Boolean = paginationBlocked

    @Synchronized
    fun complete() {
        loading = false
    }

    fun isLoading(): Boolean = loading
}
