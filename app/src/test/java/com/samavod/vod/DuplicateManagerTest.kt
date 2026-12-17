package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateManagerTest {
    private fun account(id: Long, url: String) = AccountProfile(
        id = id, name = "Account $id", baseUrl = url, tokenKey = "token-$id",
        tier = "FULL", protected = false, active = false
    )

    private fun file(name: String, path: String, size: Long, directory: Boolean = false, hash: String? = null) =
        FileItem(name, path, directory, size, "2026-12-05T10:00:00Z", hash = hash)

    @Test fun hashMatchesAreStrongEvenWhenNamesDiffer() {
        val hash = """{"sha256":"abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789"}"""
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("first.bin", "/first.bin", 100, hash = hash),
            account(2, "https://two.example") to file("renamed.bin", "/renamed.bin", 100, hash = hash)
        ))

        assertEquals(1, groups.size)
        assertEquals("hash match", groups.single().confidence)
        assertFalse(groups.single().folder)
        assertEquals(2, groups.single().items.size)
    }

    @Test fun normalizedNameAndSizeAreOnlyAWeakCandidate() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movie.mkv", 500),
            account(2, "https://two.example") to file("Movie (1).mkv", "/Movie (1).mkv", 500)
        ))

        assertEquals(1, groups.size)
        assertEquals("normalized name + size", groups.single().confidence)
    }

    @Test fun sameNameWithDifferentSizeIsNotGroupedAsDuplicate() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movie.mkv", 500),
            account(2, "https://two.example") to file("Movie.mkv", "/Movie.mkv", 501)
        ))

        assertTrue(groups.isEmpty())
    }

    @Test fun sameNamedFoldersAreExplicitlyReviewOnly() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movies", "/Movies", 0, directory = true),
            account(2, "https://two.example") to file("Movies", "/Movies", 0, directory = true)
        ))

        assertEquals(1, groups.size)
        assertTrue(groups.single().folder)
        assertTrue(groups.single().confidence.contains("review contents"))
    }

    @Test fun duplicateAccountPathRowsAreDeduplicated() {
        val profile = account(1, "https://one.example")
        val item = file("Movie.mkv", "/Movie.mkv", 500)
        assertTrue(DuplicateManager().remoteGroups(listOf(profile to item, profile to item)).isEmpty())
    }

    @Test fun samePathInTwoAccountsIsOneCrossAccountGroup() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500),
            account(2, "https://two.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500)
        ))

        assertEquals(1, groups.size)
        assertEquals(2, groups.single().items.size)
        assertEquals(listOf(1L, 2L), groups.single().items.map { it.account.id }.sorted())
    }

    @Test fun identicalMetadataInTwoAccountsKeepsBothOwners() {
        // Same path, name, size and timestamp: only the account separates the two entries.
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("same.bin", "/shared/same.bin", 7),
            account(2, "https://two.example") to file("same.bin", "/shared/same.bin", 7)
        ))

        assertEquals(1, groups.size)
        assertEquals(
            setOf("https://one.example", "https://two.example"),
            groups.single().items.map { it.account.baseUrl }.toSet()
        )
        assertEquals(2, groups.single().items.size)
    }

    @Test fun repeatedEntryOfOneAccountIsCountedOncePerAccount() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500),
            account(1, "https://one.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500),
            account(2, "https://two.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500)
        ))

        assertEquals(1, groups.size)
        assertEquals(2, groups.single().items.size)
    }

    @Test fun oneAccountKeepsItsOwnGroupAcrossItsFolders() {
        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Show.mkv", "/a/Show.mkv", 500),
            account(1, "https://one.example") to file("Show.mkv", "/b/Show.mkv", 500)
        ))

        assertEquals(1, groups.size)
        assertEquals(listOf(1L, 1L), groups.single().items.map { it.account.id })
        assertEquals("normalized name + size", groups.single().confidence)
    }

    @Test fun localEngineDefaultIdentityStaysPathBased() {
        val item = file("x.bin", "/x.bin", 5)
        val result = DuplicateDetectionEngine().scan(listOf(item, item))

        assertEquals(DuplicateScanStatus.COMPLETED, result.status)
        assertTrue(result.groups.isEmpty())
    }

    @Test fun spellingTwinsOfOneEntryAreNotDuplicatesOfThemselves() {
        // Same profile and file under other account/path spellings:
        // one entry, so no self-duplicate group; the real second
        // account still forms the cross-account group.
        assertTrue(DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500),
            account(1, "HTTPS://ONE.EXAMPLE:443/") to file("Movie.mkv", "//Movies//Movie.mkv/", 500)
        )).isEmpty())

        val groups = DuplicateManager().remoteGroups(listOf(
            account(1, "https://one.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500),
            account(1, "HTTPS://ONE.EXAMPLE:443/") to file("Movie.mkv", "//Movies//Movie.mkv/", 500),
            account(2, "https://two.example") to file("Movie.mkv", "/Movies/Movie.mkv", 500)
        ))
        assertEquals(1, groups.size)
        assertEquals(listOf(1L, 2L), groups.single().items.map { it.account.id }.sorted())
    }
}
