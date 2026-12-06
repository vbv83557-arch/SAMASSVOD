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
}
