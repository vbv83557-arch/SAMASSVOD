package com.samavod.vod

/**
 * Prevents overlapping first-page and "load more" requests.
 * A new search/listing supersedes the previous loading state; only a completed
 * current request reopens pagination.
 */
internal class RemotePageLoadGate {
    @Volatile private var loading = false

    @Synchronized
    fun startNewRequest() {
        loading = true
    }

    @Synchronized
    fun tryBeginPage(): Boolean {
        if (loading) return false
        loading = true
        return true
    }

    @Synchronized
    fun complete() {
        loading = false
    }

    fun isLoading(): Boolean = loading
}
