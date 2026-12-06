package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class OrganizationRuleEngineTest {
    private fun file(
        name: String,
        path: String,
        size: Long = 100L,
        modified: String = "2025-01-15T10:00:00Z",
        directory: Boolean = false
    ) = FileItem(name, path, directory, size, modified)

    private fun rule(
        extension: String = "",
        contains: String = "",
        min: Long? = null,
        max: Long? = null,
        before: Long? = null,
        after: Long? = null,
        path: String = "",
        account: String = ""
    ) = AutomationRule(
        id = 1,
        name = "Organize",
        extension = extension,
        containsText = contains,
        targetPath = "/Archive",
        move = false,
        minSizeBytes = min,
        maxSizeBytes = max,
        modifiedBeforeMillis = before,
        modifiedAfterMillis = after,
        pathPrefix = path,
        accountUrl = account
    )

    @Test
    fun matchesExtensionAndNameCaseInsensitively() {
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(extension = ".MKV", contains = "show"),
            "https://a.example",
            listOf(file("My Show S01E01.mkv", "/Series/one.mkv"), file("Film.mp4", "/Movies/film.mp4"))
        )
        assertEquals(listOf("/Series/one.mkv"), matches.map { it.path })
    }

    @Test
    fun appliesMinimumAndMaximumSizeBoundaries() {
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(min = 100, max = 200),
            "https://a.example",
            listOf(file("small.bin", "/small.bin", 99), file("min.bin", "/min.bin", 100), file("max.bin", "/max.bin", 200), file("large.bin", "/large.bin", 201))
        )
        assertEquals(listOf("/min.bin", "/max.bin"), matches.map { it.path })
    }

    @Test
    fun appliesModifiedBeforeAndAfterDateBounds() {
        val before = Instant.parse("2025-01-15T10:00:00Z").toEpochMilli()
        val after = Instant.parse("2025-01-01T00:00:00Z").toEpochMilli()
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(before = before, after = after),
            "https://a.example",
            listOf(
                file("in-range.bin", "/in-range.bin", modified = "2025-01-10T00:00:00Z"),
                file("too-old.bin", "/too-old.bin", modified = "2024-12-31T23:59:59Z"),
                file("too-new.bin", "/too-new.bin", modified = "2025-01-16T00:00:00Z"),
                file("unknown-date.bin", "/unknown-date.bin", modified = "unknown")
            )
        )
        assertEquals(listOf("/in-range.bin"), matches.map { it.path })
    }

    @Test
    fun pathPrefixUsesSegmentBoundaryAndAccountIsIsolated() {
        val scoped = rule(path = "/media", account = "https://a.example")
        val items = listOf(
            file("one.mp4", "/media/one.mp4"),
            file("two.mp4", "/media2/two.mp4"),
            file("unsafe.mp4", "/media/../private/unsafe.mp4")
        )
        assertEquals(
            listOf("/media/one.mp4"),
            OrganizationRuleEngine.matchingFiles(scoped, "https://a.example", items).map { it.path }
        )
        assertTrue(OrganizationRuleEngine.matchingFiles(scoped, "https://b.example", items).isEmpty())
    }

    @Test
    fun ignoresDirectoriesAndDisabledRules() {
        val directory = file("Movies", "/Movies", directory = true)
        assertTrue(OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://a.example", listOf(directory)).isEmpty())
        assertTrue(OrganizationRuleEngine.matchingFiles(rule(extension = "mkv").copy(enabled = false), "https://a.example", listOf(file("one.mkv", "/one.mkv"))).isEmpty())
    }

    @Test
    fun rejectsMissingConditionsUnsafePathsAndInvalidRanges() {
        assertFalse(OrganizationRuleEngine.validate(rule()).isEmpty())
        assertFalse(OrganizationRuleEngine.validate(rule(account = "https://a.example")).isEmpty())
        assertFalse(OrganizationRuleEngine.validate(rule(extension = "mkv").copy(targetPath = "/archive/../private")).isEmpty())
        assertFalse(OrganizationRuleEngine.validate(rule(min = 500, max = 100)).isEmpty())
        assertFalse(OrganizationRuleEngine.validate(rule(path = "/media/../private")).isEmpty())
    }

    @Test
    fun returnsNoMatchesWhenNoFileSatisfiesTheRule() {
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(extension = "mkv", contains = "season"),
            "https://a.example",
            listOf(file("movie.mp4", "/movie.mp4"), file("episode.mkv", "/episode.mkv"))
        )

        assertTrue(matches.isEmpty())
    }

    @Test
    fun ordersHigherPriorityRulesFirst() {
        val ordered = OrganizationRuleEngine.ordered(
            listOf(rule(extension = "mkv").copy(id = 1, priority = 1), rule(extension = "mp4").copy(id = 2, priority = 5))
        )
        assertEquals(listOf(2L, 1L), ordered.map { it.id })
    }
}
