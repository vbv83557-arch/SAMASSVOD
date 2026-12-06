package com.samavod.vod

/**
 * Keeps account comparison selection separate from account storage.
 * Excluding an account from comparison must never remove its saved profile.
 */
object AccountComparisonSelection {
    fun includedAccountIds(accountIds: Collection<String>, excludedAccountIds: Set<String>): List<String> =
        accountIds.distinct().filterNot { it in excludedAccountIds }
}
