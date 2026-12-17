package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class SearchFiltersPreparedTest {
    private val accountA =
        AccountProfile(1, "الحساب الأول", "https://a.example", "a", "FULL", false, true)
    private val accountB =
        AccountProfile(2, "Account B", "https://b.example", "b", "FULL", false, false)
    private val accountBSameName =
        AccountProfile(3, "Account B", "https://c.example", "c", "FULL", false, false)

    /** The pre-optimization sequence filter, kept as the semantic reference. */
    private fun oldOffline(
        entries: List<Pair<AccountProfile, FileItem>>,
        query: String,
        accountUrl: String?,
        limit: Int
    ): List<Pair<AccountProfile, FileItem>> {
        val term = query.trim()
        return entries.asSequence()
            .filter { accountUrl.isNullOrBlank() || it.first.baseUrl == accountUrl }
            .filter {
                term.isBlank() ||
                    it.second.name.contains(term, ignoreCase = true) ||
                    it.second.path.contains(term, ignoreCase = true) ||
                    it.first.name.contains(term, ignoreCase = true)
            }
            .take(limit.coerceAtLeast(0))
            .toList()
    }

    private fun oldLog(entries: List<String>, category: String, query: String): List<String> =
        entries.filter { entry ->
            (category == "all" || entry.contains(category, ignoreCase = true)) &&
                entry.contains(query, ignoreCase = true)
        }

    @Test
    fun offlineBlankTermAndScopeKeepOrderAndCap() {
        val entries = listOf(
            accountA to FileItem("فيلم.mp4", "/أفلام/فيلم.mp4", false, 100, "2026-12-01"),
            accountB to FileItem("movie.mp4", "/Movies/movie.mp4", false, 200, "2026-12-02"),
            accountB to FileItem("Series", "/Series", true, 0, "2026-12-03")
        )
        assertEquals(entries.take(2), OfflineIndexSearch.filter(entries, "  ", limit = 2))
        assertEquals(entries, OfflineIndexSearch.filter(entries, "", accountUrl = " "))
        assertEquals(
            listOf(entries[1], entries[2]),
            OfflineIndexSearch.filter(entries, "", accountUrl = accountB.baseUrl)
        )
        assertEquals(emptyList<Pair<AccountProfile, FileItem>>(),
            OfflineIndexSearch.filter(entries, "movie", limit = 0))
        assertEquals(emptyList<Pair<AccountProfile, FileItem>>(),
            OfflineIndexSearch.filter(entries, "movie", limit = -3))
    }

    @Test
    fun offlineAccountNameMatchIsMemoizedPerNameNotPerAccount() {
        // Interleaved accounts, two sharing one name: the memo must not
        // leak a match (or a miss) across different names.
        val entries = listOf(
            accountB to FileItem("one.mp4", "/one.mp4", false, 1, ""),
            accountA to FileItem("two.mp4", "/two.mp4", false, 1, ""),
            accountBSameName to FileItem("three.mp4", "/three.mp4", false, 1, ""),
            accountA to FileItem("four.mp4", "/four.mp4", false, 1, "")
        )
        val result = OfflineIndexSearch.filter(entries, "account b")
        assertEquals(listOf("one.mp4", "three.mp4"), result.map { it.second.name })
        assertEquals(
            oldOffline(entries, "account b", null, 500).map { it.second.name },
            result.map { it.second.name }
        )
    }

    @Test
    fun offlineMatchesOldFilterOnRandomEntries() {
        val random = Random(22)
        val accounts = listOf(accountA, accountB, accountBSameName)
        val names = listOf("Movie.MP4", "فيلم.mp4", "Series", "a b", "ACCOUNT notes", "x")
        val paths = listOf("/Movies/movie.mp4", "/أفلام/فيلم.mp4", "/Series", "/a b/c", "/x")
        val queries = listOf("", " ", "movie", "MOVIE", "account b", "أفلام", "x", "series")
        val scopes = listOf(null, "", " ", accountA.baseUrl, accountB.baseUrl, "https://none")
        val limits = listOf(-1, 0, 1, 3, 500)
        repeat(2_000) {
            val entries = List(random.nextInt(0, 9)) {
                accounts.random(random) to FileItem(
                    names.random(random), paths.random(random), false, 1, ""
                )
            }
            val query = queries.random(random)
            val scope = scopes.random(random)
            val limit = limits.random(random)
            assertEquals(
                oldOffline(entries, query, scope, limit),
                OfflineIndexSearch.filter(entries, query, scope, limit)
            )
        }
    }

    @Test
    fun logFilterBranchesKeepOldSemantics() {
        val entries = listOf(
            "[API] GET /", "[Error] Request failed", "[Warning] Slow response", "all here", ""
        )
        // "ALL" is not the "all" sentinel: it is a substring category.
        assertEquals(oldLog(entries, "ALL", ""), LogEntryFilter.filter(entries, "ALL", ""))
        assertEquals(entries, LogEntryFilter.filter(entries, "all", ""))
        assertEquals(
            listOf("[Error] Request failed"),
            LogEntryFilter.filter(entries, "error", "FAILED")
        )
        assertEquals(
            listOf("[Warning] Slow response"),
            LogEntryFilter.filter(entries, "all", "SLOW")
        )
        assertEquals(
            listOf("[API] GET /"),
            LogEntryFilter.filter(entries, "API", "")
        )
    }

    @Test
    fun logFilterMatchesOldFilterOnRandomEntries() {
        val random = Random(23)
        val pool = listOf("[API] GET /", "[Error] Failed", "[Warning] slow", "all here", "")
        val categories = listOf("all", "ALL", "error", "API", "missing", "")
        val queries = listOf("", "failed", "SLOW", "all")
        repeat(2_000) {
            val entries = List(random.nextInt(0, 7)) { pool.random(random) }
            val category = categories.random(random)
            val query = queries.random(random)
            assertEquals(oldLog(entries, category, query), LogEntryFilter.filter(entries, category, query))
        }
    }
}
