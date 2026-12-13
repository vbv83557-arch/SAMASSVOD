package com.samavod.vod

/** Evidence strength for a duplicate candidate. A candidate is never proof of equality by name alone. */
enum class DuplicateMatchLevel {
    HASH,
    NAME_AND_SIZE,
    SIZE_ONLY,
}

data class DuplicateDetectionGroup(
    val items: List<FileItem>,
    val level: DuplicateMatchLevel,
    val confidenceLabel: String,
)

enum class DuplicateScanStatus { COMPLETED, CANCELLED, FAILED }

data class DuplicateScanResult(
    val scannedFiles: Int,
    val groups: List<DuplicateDetectionGroup>,
    val status: DuplicateScanStatus,
    val errorMessage: String? = null,
)

/**
 * Pure duplicate-candidate discovery. It groups evidence from strongest to weakest and never
 * treats a name-only match as a duplicate. Deletion and user confirmation are deliberately out
 * of this class and remain owned by the cleanup safety layer.
 */
class DuplicateDetectionEngine {
    /**
     * [identity] is the only definition of "the same entry" used for overlap and de-duplication.
     * Local scans identify an entry by path. Remote scans must pass account + path, otherwise two
     * accounts that hold the same path collapse into one entry and their real duplicate disappears.
     */
    fun scan(
        items: Iterable<FileItem>,
        isCancelled: () -> Boolean = { false },
        identity: (FileItem) -> String = { it.path },
    ): DuplicateScanResult {
        val files = mutableListOf<FileItem>()
        var scanned = 0
        val iterator = try {
            items.iterator()
        } catch (error: Exception) {
            return DuplicateScanResult(0, emptyList(), DuplicateScanStatus.FAILED, error.message ?: "Could not read files")
        }

        try {
            while (iterator.hasNext()) {
                if (isCancelled()) return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.CANCELLED)
                val item = iterator.next()
                if (!item.isDirectory) {
                    scanned++
                    files += item
                }
            }
        } catch (error: DuplicateScanCancelled) {
            return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.CANCELLED)
        } catch (error: Exception) {
            return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.FAILED, error.message ?: "Could not read files")
        }

        val groups = mutableListOf<DuplicateDetectionGroup>()
        val used = mutableSetOf<String>()
        try {
            appendGroups(files, used, groups, ::canonicalHash, DuplicateMatchLevel.HASH, isCancelled, identity) { hash -> "hash:$hash" }
            appendGroups(files, used, groups, ::nameAndSizeKey, DuplicateMatchLevel.NAME_AND_SIZE, isCancelled, identity) { "name + size: $it" }
            appendGroups(files, used, groups, ::sizeKey, DuplicateMatchLevel.SIZE_ONLY, isCancelled, identity) { "size: $it bytes" }
        } catch (_: DuplicateScanCancelled) {
            return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.CANCELLED)
        }
        return DuplicateScanResult(scanned, groups, DuplicateScanStatus.COMPLETED)
    }

    /** Allows a provider to stop a scan without making cancellation an exception. */
    class DuplicateScanCancelled : RuntimeException(null, null, false, false)

    private fun appendGroups(
        files: List<FileItem>,
        used: MutableSet<String>,
        output: MutableList<DuplicateDetectionGroup>,
        keyOf: (FileItem) -> String?,
        level: DuplicateMatchLevel,
        isCancelled: () -> Boolean,
        identity: (FileItem) -> String,
        label: (String) -> String,
    ) {
        files.asSequence()
            .filter { identity(it) !in used }
            .mapNotNull { item -> keyOf(item)?.let { it to item } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }
            .forEach { (key, grouped) ->
                if (isCancelled()) throw DuplicateScanCancelled()
                val distinct = grouped.distinctBy { identity(it) }
                if (distinct.size > 1) {
                    output += DuplicateDetectionGroup(distinct, level, label(key))
                    used += distinct.map { identity(it) }
                }
            }
    }

    private fun canonicalHash(raw: FileItem): String? {
        val text = raw.hash?.trim().orEmpty()
        if (text.isBlank() || text == "null" || text == "{}") return null
        val digest = "([a-fA-F0-9]{32,128})"
        val algorithm = "(sha256|sha1|md5|hash)"
        val jsonAlgorithmDigest = Regex(
            "\\\"algorithm\\\"\\s*:\\s*\\\"$algorithm\\\".*?\\\"(?:digest|value)\\\"\\s*:\\s*\\\"$digest\\\"",
            RegexOption.IGNORE_CASE,
        ).find(text)
        if (jsonAlgorithmDigest != null) {
            return "${jsonAlgorithmDigest.groupValues[1].lowercase()}:${jsonAlgorithmDigest.groupValues[2].lowercase()}"
        }
        val jsonNamedDigest = Regex("\\\"$algorithm\\\"\\s*:\\s*\\\"$digest\\\"", RegexOption.IGNORE_CASE).find(text)
        if (jsonNamedDigest != null) {
            return "${jsonNamedDigest.groupValues[1].lowercase()}:${jsonNamedDigest.groupValues[2].lowercase()}"
        }
        val prefixed = Regex("^$algorithm\\s*[:=]\\s*$digest$", RegexOption.IGNORE_CASE).find(text)
        if (prefixed != null) return "${prefixed.groupValues[1].lowercase()}:${prefixed.groupValues[2].lowercase()}"
        val rawDigest = text.lowercase().takeIf { it.matches(Regex("[a-f0-9]{32,128}")) }
        return rawDigest?.let { algorithmForDigest(it) + ":" + it }
    }

    /** A raw digest carries no algorithm; its length is the only available evidence. */
    private fun algorithmForDigest(digest: String): String = when (digest.length) {
        32 -> "md5"
        40 -> "sha1"
        64 -> "sha256"
        128 -> "sha512"
        else -> "digest"
    }

    private fun nameAndSizeKey(item: FileItem): String = "${canonicalName(item.name)}|${item.size}"

    private fun sizeKey(item: FileItem): String = item.size.toString()

    private fun canonicalName(name: String): String = name.lowercase()
        .replace(Regex("\\s*(?:\\(\\d+\\)|\\[?copy(?:\\s*\\d+)?\\]?|[-_]copy(?:[-_ ]?\\d+)?)\\s*(?=\\.[^.]+$|$)"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}
