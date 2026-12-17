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
    fun containsConditionFoldsArabicSpellingButKeepsPhraseOrder() {
        val items = listOf(
            file("المدرسة الكبيرة.mkv", "/a.mkv"),
            file("الكبيرة المدرسة.mkv", "/b.mkv"),
            file("الحلقة ١٢.mkv", "/c.mkv")
        )
        // ة typed as ه, and the phrase must appear in order.
        assertEquals(
            listOf("/a.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(contains = "المدرسه الكبيره"), "https://a.example", items).map { it.path }
        )
        // Arabic-Indic digits in the file name match Western digits typed.
        assertEquals(
            listOf("/c.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(contains = "الحلقه 12"), "https://a.example", items).map { it.path }
        )
    }

    @Test
    fun extensionSpellingsNormaliseAndInvalidExtensionIsAnError() {
        val items = listOf(file("one.mkv", "/one.mkv"), file("two.mp4", "/two.mp4"))
        for (spelling in listOf("mkv", ".MKV", "*.mkv", " mkv ")) {
            assertEquals(
                listOf("/one.mkv"),
                OrganizationRuleEngine.matchingFiles(rule(extension = spelling), "https://a.example", items).map { it.path }
            )
            assertTrue(OrganizationRuleEngine.validate(rule(extension = spelling)).isEmpty())
        }
        // "*" alone or a dotted pair can never match a single extension;
        // say so instead of silently matching nothing forever.
        assertFalse(OrganizationRuleEngine.validate(rule(extension = "*")).isEmpty())
        assertFalse(OrganizationRuleEngine.validate(rule(extension = "tar.gz")).isEmpty())
        assertTrue(
            OrganizationRuleEngine.validate(rule(extension = "*"), arabic = true)
                .single().contains("الامتداد")
        )
    }

    @Test
    fun containsConditionThatFoldsToEmptyIsAValidationError() {
        // Tatweel/diacritics/separators only: the phrase folds to empty,
        // so the rule used to stay enabled and silently match nothing.
        for (phantom in listOf("ـــ", "ًٌٍ", "._-", " ـ ")) {
            assertFalse(
                "phantom contains condition accepted: $phantom",
                OrganizationRuleEngine.validate(rule(contains = phantom)).isEmpty()
            )
            // Even combined with a real condition it must be called out,
            // not quietly veto every match.
            assertFalse(OrganizationRuleEngine.validate(rule(extension = "mkv", contains = phantom)).isEmpty())
        }
        assertTrue(
            OrganizationRuleEngine.validate(rule(contains = "ـــ"), arabic = true)
                .single().contains("الاسم يحتوي")
        )
        // A real phrase with tatweel/diacritics inside stays valid.
        assertTrue(OrganizationRuleEngine.validate(rule(contains = "المــدرسة")).isEmpty())
        assertTrue(OrganizationRuleEngine.validate(rule(contains = "show")).isEmpty())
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
    fun fileAlreadyInTargetFolderDoesNotMatchAgain() {
        // Default rule target is /Archive: the file already there must
        // not be copied/moved onto itself on every run, a subfolder of
        // the target still matches, and a trailing slash is tolerated.
        val items = listOf(
            file("there.mkv", "/Archive/there.mkv"),
            file("nested.mkv", "/Archive/Sub/nested.mkv"),
            file("elsewhere.mkv", "/Inbox/elsewhere.mkv")
        )
        assertEquals(
            listOf("/Archive/Sub/nested.mkv", "/Inbox/elsewhere.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://a.example", items).map { it.path }
        )
        assertEquals(
            listOf("/Archive/there.mkv", "/Archive/Sub/nested.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv").copy(targetPath = "/Inbox/"), "https://a.example", items
            ).map { it.path }
        )
    }

    @Test
    fun ordersHigherPriorityRulesFirst() {
        val ordered = OrganizationRuleEngine.ordered(
            listOf(rule(extension = "mkv").copy(id = 1, priority = 1), rule(extension = "mp4").copy(id = 2, priority = 5))
        )
        assertEquals(listOf(2L, 1L), ordered.map { it.id })
    }

    @Test
    fun accountScopeToleratesUrlSpellingsOfTheSameAccount() {
        val items = listOf(file("one.mkv", "/Inbox/one.mkv"))
        // The rule was saved against one spelling; the account was later
        // re-added/restored in another. Same account, so it must match.
        for (spelling in listOf(
            "https://a.example/",
            "HTTPS://A.EXAMPLE",
            "https://a.example:443/",
            " https://a.example/ "
        )) {
            assertEquals(
                spelling,
                listOf("/Inbox/one.mkv"),
                OrganizationRuleEngine.matchingFiles(
                    rule(extension = "mkv", account = spelling), "https://a.example", items
                ).map { it.path }
            )
            assertTrue(OrganizationRuleEngine.validate(rule(extension = "mkv", account = spelling)).isEmpty())
        }
        // And the reverse: rule stored plainly, account presented spelled out.
        assertEquals(
            listOf("/Inbox/one.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", account = "https://a.example"), "https://A.example:443/", items
            ).map { it.path }
        )
    }

    @Test
    fun accountScopeStillIsolatesDifferentAccounts() {
        val items = listOf(file("one.mkv", "/Inbox/one.mkv"))
        val scoped = rule(extension = "mkv", account = "https://a.example")
        for (other in listOf(
            "https://b.example",
            "https://a.example:8443",
            "https://a.example/openlist",
            "http://a.example"
        )) {
            assertTrue(other, OrganizationRuleEngine.matchingFiles(scoped, other, items).isEmpty())
            assertFalse(
                other,
                OrganizationRuleEngine.matches(scoped, other, items.single())
            )
        }
        // A rule with no account condition still applies to every account.
        assertEquals(
            listOf("/Inbox/one.mkv"),
            OrganizationRuleEngine.matchingFiles(rule(extension = "mkv"), "https://b.example", items).map { it.path }
        )
    }

    @Test
    fun rootPathConditionAloneIsAValidationError() {
        // "/" scopes to every folder: alone it matched every file
        // outside the target while looking scoped on the card.
        for (root in listOf("/", "//")) {
            assertFalse(
                "root-only path condition accepted: $root",
                OrganizationRuleEngine.validate(rule(path = root)).isEmpty()
            )
            assertTrue(
                OrganizationRuleEngine.matchingFiles(
                    rule(path = root), "https://a.example",
                    listOf(file("film.mkv", "/Movies/film.mkv"))
                ).isEmpty()
            )
        }
        assertTrue(
            OrganizationRuleEngine.validate(rule(path = "/"), arabic = true)
                .single().contains("لا تضيّق المطابقة")
        )
        // Beside a real condition the root scope stays valid and means
        // "everywhere": the extension still does the matching.
        assertTrue(OrganizationRuleEngine.validate(rule(extension = "mkv", path = "/")).isEmpty())
        assertEquals(
            listOf("/Movies/film.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", path = "/"), "https://a.example",
                listOf(file("film.mkv", "/Movies/film.mkv"), file("notes.txt", "/Docs/notes.txt"))
            ).map { it.path }
        )
        // A narrower folder alone remains a real condition.
        assertTrue(OrganizationRuleEngine.validate(rule(path = "/Movies")).isEmpty())
    }

    @Test
    fun noOpConditionsAloneOrCombinedAreAValidationError() {
        // Minimum size 0, a from-epoch date, and the root path each
        // matched every known file while looking like a condition;
        // combined (root + min 0) they still swept the account.
        val items = listOf(file("film.mkv", "/Movies/film.mkv"), file("notes.txt", "/Docs/notes.txt"))
        for (noOp in listOf(
            rule(min = 0L),
            rule(after = 0L),
            rule(after = -86_400_000L),
            rule(path = "/", min = 0L),
            rule(path = "//", after = 0L),
            rule(min = 0L, after = 0L)
        )) {
            assertFalse("no-op-only rule accepted: $noOp", OrganizationRuleEngine.validate(noOp).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(noOp, "https://a.example", items).isEmpty())
        }
        assertTrue(
            OrganizationRuleEngine.validate(rule(min = 0L), arabic = true)
                .single().contains("لا تضيّق المطابقة")
        )
        // Beside a real condition the same values are harmless.
        assertTrue(OrganizationRuleEngine.validate(rule(extension = "mkv", min = 0L, after = 0L)).isEmpty())
        assertEquals(
            listOf("/Movies/film.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", min = 0L), "https://a.example", items
            ).map { it.path }
        )
        // A maximum of 0 (empty files only) and a positive minimum are real.
        assertTrue(OrganizationRuleEngine.validate(rule(max = 0L)).isEmpty())
        assertTrue(OrganizationRuleEngine.validate(rule(min = 1L)).isEmpty())
        assertTrue(OrganizationRuleEngine.validate(rule(after = 1L)).isEmpty())
    }

    @Test
    fun hostlessAccountConditionIsAValidationErrorNotASilentDeadRule() {
        val items = listOf(file("one.mkv", "/one.mkv"))
        // Prefix-only or unparseable account conditions used to pass
        // validation and then match no account on any run.
        for (dead in listOf("https://", "https:///path", "https://exa mple.com", "example.com", "ftp://a.example")) {
            val rule = rule(extension = "mkv", account = dead)
            assertFalse("dead account accepted: $dead", OrganizationRuleEngine.validate(rule).isEmpty())
            assertFalse(OrganizationRuleEngine.validate(rule, arabic = true).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(rule, "https://a.example", items).isEmpty())
        }
        // Real account spellings stay valid: padding, case, default
        // port, trailing slash and a base path.
        for (live in listOf(
            "https://a.example", " https://A.example:443/ ", "http://a.example:8080/openlist"
        )) {
            assertTrue("live account rejected: $live", OrganizationRuleEngine.validate(rule(extension = "mkv", account = live)).isEmpty())
        }
        assertEquals(
            listOf("/one.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", account = "https://A.example:443/"),
                "https://a.example",
                items
            ).map { it.path }
        )
    }

    @Test
    fun modifiedUntilEpochIsAValidationErrorNotASilentDeadRule() {
        val items = listOf(file("one.mkv", "/one.mkv"))
        // At/before the epoch the until-date matches no real file, even
        // beside a real extension condition it silently kills.
        for (dead in listOf(0L, -1L, -86_400_000L)) {
            val rule = rule(extension = "mkv", before = dead)
            assertFalse("dead until-date accepted: $dead", OrganizationRuleEngine.validate(rule).isEmpty())
            assertFalse(OrganizationRuleEngine.validate(rule, arabic = true).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(rule, "https://a.example", items).isEmpty())
        }
        // The editor's earliest real until-date (1970-01-01 end of day)
        // and any later date stay valid and match by date as before.
        assertTrue(OrganizationRuleEngine.validate(rule(before = 86_399_999L)).isEmpty())
        val until2026 = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli()
        assertEquals(
            listOf("/one.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", before = until2026), "https://a.example", items
            ).map { it.path }
        )
    }

    @Test
    fun accountConditionWithQueryFragmentCredentialsOrBadPortIsAValidationError() {
        val items = listOf(file("one.mkv", "/one.mkv"))
        // These parse with a host, so they used to pass validation,
        // but AccountTokenKey.normalize keeps the extra parts, so
        // they can never equal a real account URL: a silent dead
        // rule (and embedded credentials would export in backups).
        for (dead in listOf(
            "https://a.example?token=abc",
            "https://a.example/openlist#section",
            "https://user:pass@a.example",
            "https://a.example:0",
            "https://a.example:99999"
        )) {
            val rule = rule(extension = "mkv", account = dead)
            assertFalse("dead account accepted: $dead", OrganizationRuleEngine.validate(rule).isEmpty())
            assertFalse(OrganizationRuleEngine.validate(rule, arabic = true).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(rule, "https://a.example", items).isEmpty())
        }
        // Real account spellings stay valid and keep matching.
        for (live in listOf(
            "https://a.example", " https://A.example:443/ ", "http://a.example:8080/openlist"
        )) {
            assertTrue("live account rejected: $live", OrganizationRuleEngine.validate(rule(extension = "mkv", account = live)).isEmpty())
        }
        assertEquals(
            listOf("/one.mkv"),
            OrganizationRuleEngine.matchingFiles(
                rule(extension = "mkv", account = "http://a.example:8080/openlist"),
                "http://a.example:8080/openlist/",
                items
            ).map { it.path }
        )
    }

    @Test
    fun paddedFolderNamesInTargetOrPathConditionAreAValidationError() {
        val items = listOf(file("film.mkv", "/Movies/film.mkv"))
        // "/Movies " is a different folder from "/Movies": as a path
        // condition it silently matched nothing, and as a target it
        // would copy/move into a look-alike folder.
        for (padded in listOf("/Movies ", "/ Movies", "/Movies/ Series", "/Movies\t")) {
            val scoped = rule(extension = "mkv", path = padded)
            assertFalse("padded path condition accepted: '$padded'", OrganizationRuleEngine.validate(scoped).isEmpty())
            assertFalse(OrganizationRuleEngine.validate(scoped, arabic = true).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(scoped, "https://a.example", items).isEmpty())
            val targeted = rule(extension = "mkv").copy(targetPath = padded)
            assertFalse("padded target accepted: '$padded'", OrganizationRuleEngine.validate(targeted).isEmpty())
            assertTrue(OrganizationRuleEngine.matchingFiles(targeted, "https://a.example", items).isEmpty())
        }
        // Spaces inside a folder name, and a trailing slash, stay valid.
        val spaced = rule(extension = "mkv", path = "/My Movies").copy(targetPath = "/My Archive/")
        assertTrue(OrganizationRuleEngine.validate(spaced).isEmpty())
        assertEquals(
            listOf("/My Movies/film.mkv"),
            OrganizationRuleEngine.matchingFiles(
                spaced, "https://a.example",
                listOf(file("film.mkv", "/My Movies/film.mkv"))
            ).map { it.path }
        )
    }

    @Test
    fun extensionAndContainsSpellingsCanonicalizeWithoutHidingInvalidOnes() {
        // "*.MKV" typed in the editor was stored verbatim (only one
        // leading dot was stripped): matching normalised it, but the
        // summary printed ".*.mkv" and backups re-exported it.
        for (spelling in listOf("*.MKV", ".mkv", " mkv ", "MKV")) {
            assertEquals("mkv", OrganizationRuleEngine.canonicalExtension(spelling))
        }
        assertEquals("", OrganizationRuleEngine.canonicalExtension("   "))
        // Not a plain extension: only trimmed, so validate() still
        // rejects it visibly instead of it being silently rewritten.
        assertEquals("tar.gz", OrganizationRuleEngine.canonicalExtension(" tar.gz "))
        assertEquals("*", OrganizationRuleEngine.canonicalExtension(" * "))
        assertFalse(
            OrganizationRuleEngine.validate(
                rule(extension = OrganizationRuleEngine.canonicalExtension(" tar.gz "))
            ).isEmpty()
        )
        assertEquals("حلقة", OrganizationRuleEngine.canonicalContainsText("  حلقة  "))
        assertEquals("", OrganizationRuleEngine.canonicalContainsText("   "))
        // The card summary shows the canonical spelling too.
        val summary = AutomationRuleSummary.summary(
            rule(extension = "*.MKV", contains = "  حلقة  "), arabic = true
        )
        assertTrue(summary, summary.contains("الامتداد .mkv"))
        assertTrue(summary, summary.contains("«حلقة»"))
        assertFalse(summary, summary.contains(".*."))
    }

    @Test
    fun rulePathSlashSpellingsCanonicalizeWithoutHidingInvalidOnes() {
        // "//Movies//Series/" passed validation (matching normalises
        // slashes) but was printed on the card, exported in backups,
        // and handed verbatim to the copy/move engine as destination.
        assertEquals("/Movies/Series", OrganizationRuleEngine.canonicalRulePath("//Movies//Series/"))
        assertEquals("/My Movies", OrganizationRuleEngine.canonicalRulePath("/My Movies/"))
        assertEquals("/.hidden", OrganizationRuleEngine.canonicalRulePath("//.hidden/"))
        assertEquals("/", OrganizationRuleEngine.canonicalRulePath("//"))
        assertEquals("", OrganizationRuleEngine.canonicalRulePath(""))
        assertEquals("", OrganizationRuleEngine.canonicalRulePath("   "))
        // Invalid spellings stay byte-for-byte raw so validate() still
        // rejects them visibly; trimming "/Movies " could redirect a
        // MOVE into a different folder than the one named.
        for (invalid in listOf("/Movies ", "/ Movies", "/Movies/../etc", "/Movies/./x", "Movies", "/Movies\\x")) {
            assertEquals(invalid, OrganizationRuleEngine.canonicalRulePath(invalid))
            assertFalse(
                "invalid path accepted: '$invalid'",
                OrganizationRuleEngine.validate(
                    rule(extension = "mkv").copy(
                        targetPath = OrganizationRuleEngine.canonicalRulePath(invalid)
                    )
                ).isEmpty()
            )
        }
        val summary = AutomationRuleSummary.summary(
            rule(extension = "mkv", path = "//Movies//").copy(targetPath = "//Archive//"),
            arabic = false
        )
        assertTrue(summary, summary.contains("Inside /Movies"))
        assertTrue(summary, summary.endsWith("Copy to /Archive"))
    }

    @Test
    fun accountUrlSpellingsCanonicalizeWithoutHidingInvalidOnes() {
        // " https://Example.COM:443/ " validated and matched by identity
        // but was stored/exported raw, and the editor's literal account
        // comparison could refuse to open the rule.
        assertEquals(
            "https://example.com",
            OrganizationRuleEngine.canonicalAccountUrl(" https://Example.COM:443/ ")
        )
        assertEquals(
            "http://example.com/openlist",
            OrganizationRuleEngine.canonicalAccountUrl("HTTP://example.com:80/openlist/")
        )
        // A non-default port or base path is a different account: kept.
        assertEquals(
            "https://example.com:8443/base",
            OrganizationRuleEngine.canonicalAccountUrl("https://EXAMPLE.com:8443/base/")
        )
        assertEquals("", OrganizationRuleEngine.canonicalAccountUrl("   "))
        // Invalid account conditions are only trimmed, so validate()
        // still rejects them visibly instead of canonicalisation
        // quietly turning them into a working (or wider) rule.
        for (invalid in listOf(
            "https://", "https://example.com?x=1", "https://example.com#frag",
            "https://user:pass@example.com", "https://example.com:99999"
        )) {
            assertEquals(invalid, OrganizationRuleEngine.canonicalAccountUrl(" $invalid "))
            assertFalse(
                "invalid account accepted: '$invalid'",
                OrganizationRuleEngine.validate(
                    rule(extension = "mkv").copy(
                        accountUrl = OrganizationRuleEngine.canonicalAccountUrl(invalid)
                    )
                ).isEmpty()
            )
        }
    }
}
