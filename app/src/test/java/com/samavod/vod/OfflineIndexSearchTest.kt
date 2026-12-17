package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineIndexSearchTest {
    private val accountA = AccountProfile(1, "الحساب الأول", "https://a.example", "a", "FULL", false, true)
    private val accountB = AccountProfile(2, "Account B", "https://b.example", "b", "FULL", false, false)
    private val entries = listOf(
        accountA to FileItem("فيلم_عربي.mp4", "/أفلام/فيلم_عربي.mp4", false, 100, "2026-12-01"),
        accountB to FileItem("movie.mp4", "/Movies/movie.mp4", false, 200, "2026-12-02"),
        accountB to FileItem("Series", "/Series", true, 0, "2026-12-03")
    )

    @Test
    fun searchesArabicNamesAndPathsCaseInsensitivelyAcrossSavedMetadata() {
        val result = OfflineIndexSearch.filter(entries, "أفلام")
        assertEquals(listOf("فيلم_عربي.mp4"), result.map { it.second.name })
    }

    @Test
    fun accountScopeNeverReturnsAnotherAccountsRows() {
        val result = OfflineIndexSearch.filter(entries, query = "", accountUrl = accountA.baseUrl)
        assertEquals(1, result.size)
        assertEquals(accountA.baseUrl, result.single().first.baseUrl)
    }

    @Test
    fun accountScopeSeesAccountSpellingsButNotAnotherPort() {
        // Same account spelled with uppercase scheme/host, default port and
        // trailing slash must still scope to its rows (P12-67).
        val spelled = OfflineIndexSearch.filter(entries, query = "", accountUrl = "HTTPS://A.EXAMPLE:443/")
        assertEquals(listOf("فيلم_عربي.mp4"), spelled.map { it.second.name })
        // A non-default port is a different account and matches nothing here.
        assertEquals(0, OfflineIndexSearch.filter(entries, query = "", accountUrl = "https://a.example:8443").size)
    }

    @Test
    fun searchCanMatchAccountNameAndRespectsResultLimit() {
        assertEquals(2, OfflineIndexSearch.filter(entries, "account b").size)
        assertEquals(1, OfflineIndexSearch.filter(entries, "", limit = 1).size)
        assertEquals(0, OfflineIndexSearch.filter(entries, "", limit = 0).size)
    }
}
