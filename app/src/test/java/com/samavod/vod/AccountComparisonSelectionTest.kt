package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountComparisonSelectionTest {
    @Test
    fun excludesOnlySelectedAccountsWithoutMutatingAccountInventory() {
        val savedAccounts = listOf("https://a.example", "https://b.example", "https://c.example")
        val excluded = setOf("https://b.example")

        assertEquals(
            listOf("https://a.example", "https://c.example"),
            AccountComparisonSelection.includedAccountIds(savedAccounts, excluded)
        )
        assertEquals(3, savedAccounts.size)
    }

    @Test
    fun ignoresUnknownExcludedIdsAndRemovesDuplicateIds() {
        assertEquals(
            listOf("https://a.example", "https://c.example"),
            AccountComparisonSelection.includedAccountIds(
                listOf("https://a.example", "https://a.example", "https://c.example"),
                setOf("https://missing.example")
            )
        )
    }

    @Test
    fun allAccountsCanBeExcluded() {
        assertEquals(
            emptyList<String>(),
            AccountComparisonSelection.includedAccountIds(
                listOf("https://a.example", "https://b.example"),
                setOf("https://a.example", "https://b.example")
            )
        )
    }

    @Test
    fun exclusionSeesAccountSpellingsButNotAnotherPort() {
        // Persisted exclusion in an older spelling still excludes the
        // re-saved profile; a non-default port is another account.
        assertEquals(
            listOf("https://a.example:8443"),
            AccountComparisonSelection.includedAccountIds(
                listOf("https://a.example", "HTTPS://A.EXAMPLE:443/", "https://a.example:8443"),
                setOf("HTTPS://A.EXAMPLE:443/")
            )
        )
    }
}
