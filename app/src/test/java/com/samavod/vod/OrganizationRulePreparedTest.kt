package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P0-04: matchingFiles prepares the rule once for the whole inventory.
 * These tests pin that the prepared path returns exactly what the
 * per-file matches() path returns, including unsafe paths and ordering.
 */
class OrganizationRulePreparedTest {
    private fun file(
        name: String,
        path: String,
        size: Long = 100L,
        modified: String = "2025-01-15T10:00:00Z",
        directory: Boolean = false
    ) = FileItem(name, path, directory, size, modified)

    private fun rule(
        id: Long = 1,
        name: String = "Organize",
        extension: String = "",
        contains: String = "",
        min: Long? = null,
        max: Long? = null,
        before: Long? = null,
        after: Long? = null,
        path: String = "",
        account: String = "",
        priority: Int = 0
    ) = AutomationRule(
        id = id,
        name = name,
        extension = extension,
        containsText = contains,
        targetPath = "/Archive",
        move = false,
        priority = priority,
        minSizeBytes = min,
        maxSizeBytes = max,
        modifiedBeforeMillis = before,
        modifiedAfterMillis = after,
        pathPrefix = path,
        accountUrl = account
    )

    @Test
    fun matchingFilesAgreesWithPerFileMatches() {
        val scoped = rule(
            extension = ".MKV",
            contains = "show",
            min = 50,
            max = 500,
            path = "/media/",
            account = "https://a.example"
        )
        val items = listOf(
            file("My Show S01E01.mkv", "/media/Series/one.mkv"),
            file("My Show S01E02.MKV", "/media/Series/two.MKV", size = 500),
            file("My Show small.mkv", "/media/small.mkv", size = 49),
            file("My Show big.mkv", "/media/big.mkv", size = 501),
            file("My Show film.mp4", "/media/film.mp4"),
            file("Other.mkv", "/media/Other.mkv"),
            file("My Show outside.mkv", "/media2/outside.mkv"),
            file("My Show unsafe.mkv", "/media/../private/unsafe.mkv"),
            file("My Show dot.mkv", "/media/./dot.mkv"),
            file("My Show backslash.mkv", "/media\\backslash.mkv"),
            file("My Show relative.mkv", "media/relative.mkv"),
            file("My Show folder.mkv", "/media/folder.mkv", directory = true),
            file("My Show unknown.mkv", "/media/unknown.mkv", size = -1)
        )
        val bulk = OrganizationRuleEngine.matchingFiles(scoped, "https://a.example", items)
        val perFile = items.filter { OrganizationRuleEngine.matches(scoped, "https://a.example", it) }
        assertEquals(perFile.map { it.path }, bulk.map { it.path })
        assertEquals(
            listOf("/media/Series/one.mkv", "/media/Series/two.MKV"),
            bulk.map { it.path }
        )
        assertTrue(OrganizationRuleEngine.matchingFiles(scoped, "https://b.example", items).isEmpty())
    }

    @Test
    fun rootPrefixAndTrailingSlashBehaveAsBefore() {
        val items = listOf(
            file("a.mkv", "/a.mkv"),
            file("b.mkv", "/media/b.mkv"),
            file("c.mkv", "/media2/c.mkv")
        )
        assertEquals(
            items.map { it.path },
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv", path = "/"), "", items).map { it.path }
        )
        assertEquals(
            listOf("/media/b.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv", path = "/media/"), "", items).map { it.path }
        )
        assertEquals(
            listOf("/media/b.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv", path = "//media//"), "", items).map { it.path }
        )
    }

    @Test
    fun disabledInvalidAndDatelessRulesMatchNothing() {
        val items = listOf(file("a.mkv", "/a.mkv", modified = "unknown"))
        assertTrue(
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv").copy(enabled = false), "", items
            ).isEmpty()
        )
        assertTrue(OrganizationRuleEngine.matchingFiles(rule(), "", items).isEmpty())
        assertTrue(
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", after = 0L), "", items
            ).isEmpty()
        )
        assertFalse(OrganizationRuleEngine.matches(rule(extension = "mkv", after = 0L), "", items[0]))
    }

    @Test
    fun orderedKeepsPriorityNameAndIdTieBreaking() {
        val rules = listOf(
            rule(id = 3, name = "beta", extension = "mkv", priority = 1),
            rule(id = 2, name = "Alpha", extension = "mkv", priority = 1),
            rule(id = 1, name = "alpha", extension = "mkv", priority = 1),
            rule(id = 4, name = "zulu", extension = "mkv", priority = 5),
            rule(id = 5, name = "aardvark", extension = "mkv", priority = 0)
        )
        assertEquals(
            listOf(4L, 1L, 2L, 3L, 5L),
            OrganizationRuleEngine.ordered(rules).map { it.id }
        )
    }

    @Test
    fun largeInventoryKeepsInputOrderAndCount() {
        val items = (0 until 5_000).map { index ->
            file(
                "Show $index.${if (index % 2 == 0) "mkv" else "mp4"}",
                "/media/$index.${if (index % 2 == 0) "mkv" else "mp4"}"
            )
        }
        val matched = OrganizationRuleEngine.matchingFiles(
            rule(extension = "mkv", contains = "show", path = "/media"), "", items
        )
        assertEquals(2_500, matched.size)
        assertEquals("/media/0.mkv", matched.first().path)
        assertEquals("/media/4998.mkv", matched.last().path)
    }
}
