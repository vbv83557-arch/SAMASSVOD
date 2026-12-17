package com.samavod.vod

/**
 * Keeps account comparison selection separate from account storage.
 * Excluding an account from comparison must never remove its saved profile.
 *
 * Account ids are base URLs, and the excluded set is persisted across
 * re-adds/restores, so both sides compare by the canonical account
 * identity (P12): a stored "HTTPS://A.EXAMPLE:443/" exclusion must
 * still exclude the re-saved "https://a.example" profile, and spelling
 * twins of one account are included once. The first original spelling
 * is returned so callers can match it against their saved profiles.
 */
object AccountComparisonSelection {
    fun includedAccountIds(accountIds: Collection<String>, excludedAccountIds: Set<String>): List<String> {
        val excluded = excludedAccountIds.mapTo(mutableSetOf()) { AccountTokenKey.normalize(it) }
        val seen = mutableSetOf<String>()
        return accountIds.filter { id ->
            val identity = AccountTokenKey.normalize(id)
            identity !in excluded && seen.add(identity)
        }
    }
}
