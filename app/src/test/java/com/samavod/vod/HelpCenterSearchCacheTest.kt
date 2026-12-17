package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterSearchCacheTest {
    @Test fun cachedSearchMatchesBruteForceFilterForEveryQuery() {
        val queries = listOf(
            "backup", "BACKUP", "النسخ الاحتياطي", "download", "expired session",
            "الأفلام", "settings", "مقارنة", "favorites", "openlist",
            "no-such-topic-123", "  scan  "
        )
        for (query in queries) {
            val terms = HelpCenterCatalog.normalizeForSearch(query)
                .split(Regex("\\s+")).filter { it.isNotEmpty() }
            val expected = HelpCenterCatalog.guides.filter { guide ->
                val text = HelpCenterCatalog.normalizeForSearch(guide.searchableText())
                terms.all { term -> text.contains(term) }
            }
            assertEquals("query=$query", expected, HelpCenterCatalog.search(query))
            // A second call reuses the cached texts and must agree exactly.
            assertEquals("query=$query (repeat)", expected, HelpCenterCatalog.search(query))
        }
    }

    @Test fun emptySearchStillReturnsAllGuidesInOrder() {
        assertEquals(HelpCenterCatalog.guides, HelpCenterCatalog.search(""))
        assertEquals(HelpCenterCatalog.guides, HelpCenterCatalog.search("   "))
    }

    @Test fun relatedResolvesInDeclaredOrderAndUnknownGuideIsEmpty() {
        val intro = HelpCenterCatalog.guides.first { it.id == "intro" }
        assertEquals(
            listOf("account", "browse", "offline"),
            HelpCenterCatalog.related(intro).map { it.id }
        )
        assertEquals(
            HelpCenterCatalog.related(intro),
            HelpCenterCatalog.related(intro)
        )
        val unknown = intro.copy(id = "no-such-guide")
        assertTrue(HelpCenterCatalog.related(unknown).isEmpty())
        for (guide in HelpCenterCatalog.guides) {
            assertTrue(HelpCenterCatalog.related(guide).isNotEmpty())
        }
    }
}
