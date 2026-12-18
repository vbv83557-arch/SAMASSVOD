package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 43: deep edges of [OrganizationRuleEngine] beyond the
 * existing OrganizationRuleEngineTest coverage. Current behaviour is
 * pinned as-is; surprising behaviour is documented, not fixed here.
 */
class OrganizationRuleEngineDeepTest {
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
    fun orderedBreaksTiesByFoldedNameThenIdAndKeepsFullTiesStable() {
        val base = rule(extension = "mkv")
        val ordered = OrganizationRuleEngine.ordered(
            listOf(
                base.copy(id = 3, name = "beta", priority = 5),
                base.copy(id = 2, name = "Alpha", priority = 5),
                base.copy(id = 1, name = "alpha", priority = 5),
                base.copy(id = 4, name = "zzz", priority = -1),
                base.copy(id = 5, name = "aaa", priority = 9)
            )
        )
        assertEquals(listOf(5L, 1L, 2L, 3L, 4L), ordered.map { it.id })
        // Fully tied keys (priority, folded name, id) keep input order.
        val first = base.copy(id = 7, name = "same", priority = 1, extension = "mkv")
        val second = base.copy(id = 7, name = "SAME", priority = 1, extension = "mp4")
        assertEquals(
            listOf("mkv", "mp4"),
            OrganizationRuleEngine.ordered(listOf(first, second)).map { it.extension }
        )
        assertTrue(OrganizationRuleEngine.ordered(emptyList()).isEmpty())
    }

    @Test
    fun singleMatchAgreesWithMatchingFilesForValidAndInvalidRules() {
        val item = file("one.mkv", "/Inbox/one.mkv")
        assertTrue(OrganizationRuleEngine.matches(rule(extension = "mkv"), "https://a.example", item))
        assertFalse(OrganizationRuleEngine.matches(rule(extension = "mp4"), "https://a.example", item))
        assertFalse(
            OrganizationRuleEngine.matches(
                rule(extension = "mkv").copy(enabled = false), "https://a.example", item
            )
        )
        // A rule that fails validation matches nothing through either entry point.
        assertFalse(OrganizationRuleEngine.matches(rule(), "https://a.example", item))
        assertFalse(
            OrganizationRuleEngine.matches(
                rule(extension = "mkv", account = "https://b.example"), "https://a.example", item
            )
        )
    }

    @Test
    fun extensionEdgesDotfilesTrailingDotsAndPaddedNames() {
        val items = listOf(
            file(".mkv", "/Inbox/.mkv"),
            file("movie.", "/Inbox/movie."),
            file("movie", "/Inbox/movie"),
            file("movie.tar.mkv", "/Inbox/movie.tar.mkv"),
            file("movie.MKV ", "/Inbox/movie.MKV ")
        )
        // A dotfile named exactly ".mkv" counts as extension mkv, and a
        // padded file name "movie.MKV " does not match (the name itself
        // is never trimmed), pinned as-is.
        assertEquals(
            listOf("/Inbox/.mkv", "/Inbox/movie.tar.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://a.example", items)
                .map { it.path }
        )
        // "*..mkv" normalises through both prefixes to a plain extension.
        assertTrue(OrganizationRuleEngine.validate(rule(extension = "*..mkv")).isEmpty())
        assertEquals("mkv", OrganizationRuleEngine.canonicalExtension("*..MKV"))
        assertFalse(OrganizationRuleEngine.validate(rule(extension = "**mkv")).isEmpty())
        // A non-plain spelling is only trimmed, never hidden by canonicalisation.
        assertEquals("*.tar.gz", OrganizationRuleEngine.canonicalExtension(" *.tar.gz "))
        // Digits and non-Latin letters are plain extension characters.
        assertTrue(OrganizationRuleEngine.validate(rule(extension = "m4v")).isEmpty())
        assertEquals("i", OrganizationRuleEngine.canonicalExtension("I"))
    }

    @Test
    fun unknownNegativeSizeNeverMatchesASizeCondition() {
        val items = listOf(
            file("unknown.bin", "/Inbox/unknown.bin", size = -1),
            file("empty.bin", "/Inbox/empty.bin", size = 0),
            file("one.bin", "/Inbox/one.bin", size = 1)
        )
        // Maximum 0 is a real condition (empty files only); the unknown
        // negative size is rejected rather than treated as empty.
        assertEquals(
            listOf("/Inbox/empty.bin"),
            OrganizationRuleEngine.matchingFiles(rule(max = 0), "https://a.example", items)
                .map { it.path }
        )
        assertEquals(
            listOf("/Inbox/one.bin"),
            OrganizationRuleEngine.matchingFiles(rule(min = 1), "https://a.example", items)
                .map { it.path }
        )
        // Inclusive equal bounds match exactly that size.
        assertEquals(
            listOf("/Inbox/empty.bin"),
            OrganizationRuleEngine.matchingFiles(rule(min = 0, max = 0, extension = "bin"), "https://a.example", items)
                .map { it.path }
        )
    }

    @Test
    fun modifiedParsingScalesEpochSecondsAndPinsTheBoundaryJump() {
        // 2025-01-01T00:00:00Z as epoch seconds and as epoch millis both
        // land on the same instant.
        val after = 1735689600000L
        val items = listOf(
            file("seconds.bin", "/Inbox/seconds.bin", modified = "1735689600"),
            file("millis.bin", "/Inbox/millis.bin", modified = "1735689600000"),
            file("date.bin", "/Inbox/date.bin", modified = "2025-01-01"),
            file("offset.bin", "/Inbox/offset.bin", modified = "2025-01-01T03:00:00+03:00"),
            file("padded.bin", "/Inbox/padded.bin", modified = " 2025-01-01T00:00:00Z ")
        )
        assertEquals(
            items.map { it.path },
            OrganizationRuleEngine.matchingFiles(
                rule(before = after, after = after), "https://a.example", items
            ).map { it.path }
        )
        // The seconds/millis heuristic jumps at 100_000_000_000: that
        // value is scaled to millis (year 5138) while one more is read
        // as millis (1973), pinned as-is.
        val boundary = listOf(
            file("scaled.bin", "/Inbox/scaled.bin", modified = "100000000000"),
            file("raw.bin", "/Inbox/raw.bin", modified = "100000000001")
        )
        assertEquals(
            listOf("/Inbox/scaled.bin"),
            OrganizationRuleEngine.matchingFiles(
                rule(after = 200000000000L), "https://a.example", boundary
            ).map { it.path }
        )
        assertEquals(
            listOf("/Inbox/raw.bin"),
            OrganizationRuleEngine.matchingFiles(
                rule(before = 200000000000L), "https://a.example", boundary
            ).map { it.path }
        )
        // A negative epoch is scaled too, and an unparseable date never
        // satisfies a date condition.
        val negative = listOf(
            file("neg.bin", "/Inbox/neg.bin", modified = "-1"),
            file("junk.bin", "/Inbox/junk.bin", modified = "not-a-date")
        )
        assertEquals(
            listOf("/Inbox/neg.bin"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "bin", after = -2000L, before = 1000L), "https://a.example", negative
            ).map { it.path }
        )
    }

    @Test
    fun rootTargetExcludesRootFilesButNotSubfolderFiles() {
        val items = listOf(
            file("root.mkv", "/root.mkv"),
            file("nested.mkv", "/Sub/nested.mkv")
        )
        // With target "/", a root file is already in the exact target
        // folder and never matches; a subfolder file still does.
        assertEquals(
            listOf("/Sub/nested.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv").copy(targetPath = "/"), "https://a.example", items
            ).map { it.path }
        )
        // A root path condition beside a real condition matches everywhere.
        assertEquals(
            items.map { it.path },
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", path = "/"), "https://a.example", items
            ).map { it.path }
        )
    }

    @Test
    fun pathPrefixCanNameTheFileItselfAndSlashSpellingsCollapse() {
        val items = listOf(
            file("a.mkv", "/Movies/a.mkv"),
            file("extra.mkv", "/Movies/a.mkv/extra.mkv"),
            file("b.mkv", "/Movies/b.mkv")
        )
        // The prefix is a path boundary, not necessarily a folder: it
        // matches the named file and anything under that name.
        assertEquals(
            listOf("/Movies/a.mkv", "/Movies/a.mkv/extra.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(path = "/Movies/a.mkv"), "https://a.example", items
            ).map { it.path }
        )
        // Duplicate slashes in the candidate path collapse for both the
        // prefix check and the already-in-target check.
        val sloppy = listOf(file("a.mkv", "//Movies//a.mkv"))
        assertEquals(
            listOf("//Movies//a.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(path = "/Movies"), "https://a.example", sloppy
            ).map { it.path }
        )
        assertTrue(
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv").copy(targetPath = "/Movies"),
                "https://a.example", sloppy
            ).isEmpty()
        )
    }

    @Test
    fun unsafeCandidatePathsNeverMatchButHiddenSegmentsDo() {
        val items = listOf(
            file("relative.mkv", "Movies/relative.mkv"),
            file("backslash.mkv", "/Movies\\backslash.mkv"),
            file("dot.mkv", "/Movies/./dot.mkv"),
            file("dotdot.mkv", "/Movies/../dotdot.mkv"),
            file("hidden.mkv", "/Movies/.hidden/hidden.mkv"),
            file("dots.mkv", "/Movies/..hidden/dots.mkv"),
            file("padded.mkv", "/ Movies/padded.mkv"),
            file("trailing.mkv", "/Movies /trailing.mkv"),
            file("padded-name.mkv ", "/Movies/padded-name.mkv ")
        )
        // Only exact "." / ".." segments are unsafe; ".hidden" and
        // "..hidden" are ordinary folder names. A padded segment in the
        // candidate path (leading/trailing space in a folder or file
        // name) is a look-alike and matches nothing, not even an
        // extension-only rule, exactly as padding is rejected in the
        // rule's own paths.
        assertEquals(
            listOf("/Movies/.hidden/hidden.mkv", "/Movies/..hidden/dots.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://a.example", items)
                .map { it.path }
        )
        // ...but the padded folder is not the "/Movies" prefix.
        assertEquals(
            listOf("/Movies/.hidden/hidden.mkv", "/Movies/..hidden/dots.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(path = "/Movies"), "https://a.example", items)
                .map { it.path }
        )
    }

    @Test
    fun validateAccumulatesEveryErrorInOrder() {
        val broken = rule(
            extension = "*",
            contains = "ـــ",
            min = -5,
            max = -10,
            before = 0L,
            after = 1000L,
            path = "relative",
            account = "https://"
        ).copy(name = " ", targetPath = "relative")
        val errors = OrganizationRuleEngine.validate(broken)
        assertEquals(11, errors.size)
        assertEquals("Rule name is required", errors.first())
        assertTrue(errors.last().startsWith("Account condition"))
        // The same rule in Arabic reports the same count.
        assertEquals(11, OrganizationRuleEngine.validate(broken, arabic = true).size)
    }

    @Test
    fun accountUrlPortAndHostEdges() {
        for (valid in listOf(
            "https://a.example:65535",
            "http://a.example:80",
            "https://[::1]:8443",
            "https://a.example/base"
        )) {
            assertTrue(valid, OrganizationRuleEngine.validate(
                rule(extension = "mkv", account = valid)
            ).isEmpty())
        }
        for (invalid in listOf(
            "https://a.example:0",
            "https://a.example:65536",
            "ftp://a.example",
            "a.example"
        )) {
            assertFalse(invalid, OrganizationRuleEngine.validate(
                rule(extension = "mkv", account = invalid)
            ).isEmpty())
        }
        // An invalid account spelling canonicalises to its trimmed raw
        // form so the validation error stays visible.
        assertEquals(
            "https://a.example:0",
            OrganizationRuleEngine.canonicalAccountUrl(" https://a.example:0 ")
        )
        // No account condition scopes to every account, even a blank or
        // unparseable one, pinned as-is.
        val item = file("one.mkv", "/Inbox/one.mkv")
        assertTrue(OrganizationRuleEngine.matches(rule(extension = "mkv"), "", item))
        assertTrue(OrganizationRuleEngine.matches(rule(extension = "mkv"), "not a url", item))
    }

    @Test
    fun canonicalRulePathEdges() {
        assertEquals("", OrganizationRuleEngine.canonicalRulePath(""))
        assertEquals("", OrganizationRuleEngine.canonicalRulePath("   "))
        assertEquals("/", OrganizationRuleEngine.canonicalRulePath("//"))
        assertEquals("/Movies/Series", OrganizationRuleEngine.canonicalRulePath("/Movies//Series/"))
        assertEquals("/My Movies/a", OrganizationRuleEngine.canonicalRulePath("/My Movies//a"))
        // Anything validation must reject stays byte-for-byte raw.
        assertEquals("/Movies ", OrganizationRuleEngine.canonicalRulePath("/Movies "))
        assertEquals("Movies", OrganizationRuleEngine.canonicalRulePath("Movies"))
        assertEquals("/a/./b", OrganizationRuleEngine.canonicalRulePath("/a/./b"))
        assertEquals("/a\\b", OrganizationRuleEngine.canonicalRulePath("/a\\b"))
        assertEquals("", OrganizationRuleEngine.canonicalContainsText("   "))
        assertEquals("حلقة", OrganizationRuleEngine.canonicalContainsText("  حلقة  "))
    }

    @Test
    fun matchingFilesPreservesInputOrderAndDuplicates() {
        val item = file("one.mkv", "/Inbox/one.mkv")
        val other = file("two.mkv", "/Inbox/two.mkv")
        // Duplicates in the inventory are returned twice; de-duplication
        // is the caller's job, pinned as-is.
        assertEquals(
            listOf("/Inbox/two.mkv", "/Inbox/one.mkv", "/Inbox/two.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv"), "https://a.example", listOf(other, item, other)
            ).map { it.path }
        )
        assertTrue(
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://a.example", emptyList())
                .isEmpty()
        )
    }
}
