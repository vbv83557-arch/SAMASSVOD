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
        val detectedTier = AccountSafety.tierFor(name, tier)
        val effectiveProtection = protected || AccountSafety.isCompleted(name)
        vault.put(AccountTokenKey.current(normalized), token)
        // The legacy key hashes the spelling it was stored under; clear both.
        runCatching { vault.remove(AccountTokenKey.legacy(trimmed)) }
        if (normalized != trimmed) runCatching { vault.remove(AccountTokenKey.legacy(normalized)) }
        db.saveSource(normalized, "")
        db.setAccount(normalized, name.trim(), detectedTier, effectiveProtection)
        return db.account(normalized) ?: throw NoSuchElementException("Collection contains no element matching the predicate.")
    }

    fun token(account: AccountProfile): String {
        val currentKey = AccountTokenKey.current(account.baseUrl)
        return when (val current = vault.getResult(currentKey)) {
            is SecureStore.Result.Value -> current.value
            is SecureStore.Result.Corrupt -> ""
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
            runCatching { vault.remove(AccountTokenKey.legacy(account.baseUrl)) }
        }
        return removed
    }

    private fun migrateLegacyToken(url: String, currentKey: String): String {
        val legacyKey = AccountTokenKey.legacy(url)
        val legacy = vault.getResult(legacyKey)
        if (legacy !is SecureStore.Result.Value) return ""
        return try {
            vault.put(currentKey, legacy.value)
            runCatching { vault.remove(legacyKey) }
            legacy.value
        } catch (_: Exception) {
            legacy.value
        }
    }
}
