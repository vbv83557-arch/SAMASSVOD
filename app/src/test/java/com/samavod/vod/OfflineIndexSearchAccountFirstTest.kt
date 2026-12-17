package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * Guards checking the memoized account-name match before the per-row
 * name/path scans: the result list must stay exactly the old one.
 */
class OfflineIndexSearchAccountFirstTest {
    private fun account(id: Long, name: String) =
        AccountProfile(id, name, "https://a$id.example", "k$id", "FULL", false, false)

    private fun oldFilter(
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

    @Test fun accountNameMatchReturnsEveryRowOfThatAccountOnly() {
        val sama = account(1, "SAMA SA 41")
        val other = account(2, "Other")
        val entries = listOf(
            sama to FileItem("a.mkv", "/x/a.mkv", false, 1, ""),
            other to FileItem("b.mkv", "/x/b.mkv", false, 1, ""),
            sama to FileItem("c.mkv", "/y/c.mkv", false, 1, "")
        )
        assertEquals(
            listOf("a.mkv", "c.mkv"),
            OfflineIndexSearch.filter(entries, "sama sa").map { it.second.name }
        )
        assertEquals(
            listOf("b.mkv"),
            OfflineIndexSearch.filter(entries, "other").map { it.second.name }
        )
    }

    @Test fun matchesOldFilterOnRandomEntries() {
        val random = Random(62)
        val accounts = listOf(
            account(1, "SAMA SA 41"), account(2, "SAMA SA 41"),
            account(3, "Movies"), account(4, "الحساب"), account(5, "")
        )
        val words = listOf("movie", "SAMA", "series", "الحلقة", "x", "41", "Movies")
        repeat(2_000) {
            val entries = List(random.nextInt(0, 40)) {
                val acc = accounts[random.nextInt(accounts.size)]
                val name = words[random.nextInt(words.size)] + random.nextInt(5) + ".mkv"
                acc to FileItem(name, "/" + words[random.nextInt(words.size)] + "/" + name, false, 1, "")
            }
            val query = listOf("", " ", "sama", "MOVIE", "الحلقة", "41", "zzz")[random.nextInt(7)]
            val scope = listOf(null, "", " ", accounts[0].baseUrl, "https://none.example")[random.nextInt(5)]
            val limit = listOf(-1, 0, 1, 3, 500)[random.nextInt(5)]
            assertEquals(
                oldFilter(entries, query, scope, limit),
                OfflineIndexSearch.filter(entries, query, scope, limit)
            )
        }
    }
}
