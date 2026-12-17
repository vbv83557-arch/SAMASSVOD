package com.samavod.vod

/**
 * Prompt 12 inventory-fingerprint (`inventory_fingerprints`)
 * canonicalisation outside MainActivity.
 *
 * Live scan commits write canonical rows, but both backup restore
 * paths inserted account/path/fingerprint/algorithm/created raw:
 * - a padded or trailing-slash account, or a folder path spelled
 *   "folder://Movies/" / "folder:Movies", orphaned the row from
 *   folderFingerprint(account.baseUrl, "/Movies"), so a restored
 *   smart scan never skipped an unchanged folder and the cached
 *   subtree counts read zero, while the row kept being re-exported;
 * - a folder row whose algorithm was missing got the item default
 *   SAMAVOD-META-SHA256-v1 (and a padded/lowercase spelling matched
 *   nothing), so the exact algorithm predicate in every folder
 *   lookup missed it the same way;
 * - twin spellings of one path coexisted under the
 *   (account_url,path) primary key, inflating fingerprintCount and
 *   surviving a Path Scan prune that only deleted canonical paths.
 *
 * Canonical form trims the account the way the stored baseUrl is
 * written, collapses the path through RemoteInventoryPolicy (the
 * "folder:" prefix is kept, case-insensitively recognised), trims
 * the fingerprint value, clamps created to [0, now], and resolves
 * the algorithm: blank means the path kind's algorithm, a known
 * algorithm spelled any way becomes the path kind's algorithm (a
 * folder fingerprint is never an item fingerprint), and an unknown
 * non-blank algorithm is kept trimmed -- its value is not
 * comparable with ours, so it must not pretend to be. Host-case /
 * port account spelling stays distinct, exactly as baseUrl does.
 */
internal object InventoryFingerprintPolicy {

    const val ITEM_ALGORITHM = "SAMAVOD-META-SHA256-v1"
    const val FOLDER_ALGORITHM = "SAMAVOD-FOLDER-META-SHA256-v1"
    private const val FOLDER_PREFIX = "folder:"

    data class Entry(
        val account: String,
        val path: String,
        val fingerprint: String,
        val algorithm: String,
        val created: Long
    ) {
        val isFolder: Boolean get() = path.startsWith(FOLDER_PREFIX)
        val folderPath: String get() = path.removePrefix(FOLDER_PREFIX)
    }

    fun canonicalAccount(account: String): String =
        RemoteInventoryPolicy.canonicalAccount(account)

    /** Canonical stored path: item path, or "folder:" + folder path. */
    fun canonicalPath(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith(FOLDER_PREFIX, ignoreCase = true)) {
            val folder = RemoteInventoryPolicy.canonicalPath(
                trimmed.substring(FOLDER_PREFIX.length)
            )
            if (folder.isBlank()) "" else FOLDER_PREFIX + folder
        } else {
            RemoteInventoryPolicy.canonicalPath(trimmed)
        }
    }

    fun folderPath(path: String): String {
        val folder = RemoteInventoryPolicy.canonicalPath(path)
        return if (folder.isBlank()) "" else FOLDER_PREFIX + folder
    }

    fun canonicalAlgorithm(algorithm: String, isFolder: Boolean): String {
        val clean = algorithm.trim().uppercase()
        val kindAlgorithm = if (isFolder) FOLDER_ALGORITHM else ITEM_ALGORITHM
        return when {
            clean.isBlank() -> kindAlgorithm
            clean.equals(ITEM_ALGORITHM, ignoreCase = true) ||
                clean.equals(FOLDER_ALGORITHM, ignoreCase = true) -> kindAlgorithm
            else -> algorithm.trim()
        }
    }

    fun canonical(
        account: String,
        path: String,
        fingerprint: String,
        algorithm: String,
        created: Long,
        now: Long = System.currentTimeMillis()
    ): Entry? {
        val cleanAccount = canonicalAccount(account)
        val cleanPath = canonicalPath(path)
        val cleanFingerprint = fingerprint.trim()
        if (cleanAccount.isBlank() || cleanPath.isBlank() ||
            cleanFingerprint.isBlank()
        ) return null
        return Entry(
            account = cleanAccount,
            path = cleanPath,
            fingerprint = cleanFingerprint,
            algorithm = canonicalAlgorithm(
                algorithm, cleanPath.startsWith(FOLDER_PREFIX)
            ),
            created = created.coerceIn(0L, now)
        )
    }
}
