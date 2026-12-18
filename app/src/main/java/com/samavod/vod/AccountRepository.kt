package com.samavod.vod

class AccountRepository(
    private val db: ScanDatabase,
    private val vault: SecureStore
) {
    fun all() = db.accounts()

    fun save(
        name: String,
        url: String,
        token: String,
        tier: String = "FULL",
        protected: Boolean = false
    ): AccountProfile {
        val trimmed = url.trim().trimEnd('/')
        // Same canonical identity as sources/token key: host case and a default
        // port spelling is the same account, and accounts() returns that form,
        // so matching the raw spelling here would throw after saving.
        val normalized = AccountTokenKey.normalize(trimmed)
        Connection.requireSecureUrl(normalized)
        require(name.isNotBlank()) { "Enter an account name" }
        val completed = AccountSafety.isCompleted(name)
        val detectedTier = AccountSafety.tierFor(name, tier, completed)
        val effectiveProtection = protected || completed
        vault.put(AccountTokenKey.current(normalized), token)
        // The legacy key hashes the spelling it was stored under; clear both.
        // Both removals always run (main behaviour); a failure of either is
        // one cleanup-failure event for this save, as in the original slice.
        var legacyCleanupFailed = false
        runCatching { vault.remove(AccountTokenKey.legacy(trimmed)) }
            .onFailure { legacyCleanupFailed = true }
        if (normalized != trimmed) {
            runCatching { vault.remove(AccountTokenKey.legacy(normalized)) }
                .onFailure { legacyCleanupFailed = true }
        }
        if (legacyCleanupFailed) {
            vault.legacyUsage.record(LegacyUsageCounters.CLEANUP_FAILED)
        }
        db.saveSource(normalized, "")
        db.setAccount(normalized, name.trim(), detectedTier, effectiveProtection)
        return db.account(normalized) ?: throw NoSuchElementException("Collection contains no element matching the predicate.")
    }

    fun token(account: AccountProfile): String {
        val currentKey = AccountTokenKey.current(account.baseUrl)
        return when (val current = vault.getResult(currentKey)) {
            is SecureStore.Result.Value -> current.value
            is SecureStore.Result.Corrupt -> {
                vault.legacyUsage.record(LegacyUsageCounters.TOKEN_CORRUPT_CURRENT)
                ""
            }
            SecureStore.Result.Absent -> migrateLegacyToken(account.baseUrl, currentKey)
        }
    }

    fun activate(account: AccountProfile) {
        db.activateAccount(account.baseUrl)
    }

    fun remove(account: AccountProfile): Boolean {
        val removed = db.removeAccount(account.baseUrl)
        if (removed) {
            runCatching { vault.remove(AccountTokenKey.current(account.baseUrl)) }
            runCatching { vault.remove(AccountTokenKey.legacy(account.baseUrl)) }.onFailure {
                vault.legacyUsage.record(LegacyUsageCounters.CLEANUP_FAILED)
            }
        }
        return removed
    }

    private fun migrateLegacyToken(url: String, currentKey: String): String {
        val legacyKey = AccountTokenKey.legacy(url)
        val legacy = vault.getResult(legacyKey)
        if (legacy !is SecureStore.Result.Value) {
            // Absent is the normal new-account case and stays silent; a
            // present-but-unreadable legacy entry means a locked-out user
            // and must be counted, or a zero snapshot cannot distinguish
            // "no legacy entries" from "corrupt legacy entries".
            if (legacy is SecureStore.Result.Corrupt) {
                vault.legacyUsage.record(LegacyUsageCounters.TOKEN_CORRUPT_LEGACY)
            }
            return ""
        }
        return try {
            vault.put(currentKey, legacy.value)
            vault.legacyUsage.record(LegacyUsageCounters.TOKEN_MIGRATED)
            runCatching { vault.remove(legacyKey) }.onFailure {
                vault.legacyUsage.record(LegacyUsageCounters.CLEANUP_FAILED)
            }
            legacy.value
        } catch (_: Exception) {
            vault.legacyUsage.record(LegacyUsageCounters.TOKEN_MIGRATE_WRITE_FAILED)
            legacy.value
        }
    }
}
