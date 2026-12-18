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
            appendGroups(files, used, groups, { canonicalHash(it.hash) }, DuplicateMatchLevel.HASH, isCancelled, identity) { hash -> "hash:$hash" }
            appendGroups(files, used, groups, ::nameAndSizeKey, DuplicateMatchLevel.NAME_AND_SIZE, isCancelled, identity) { "name + size: $it" }
            appendGroups(files, used, groups, ::sizeKey, DuplicateMatchLevel.SIZE_ONLY, isCancelled, identity) { "size: $it bytes" }
        } catch (_: DuplicateScanCancelled) {
            return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.CANCELLED)
        } catch (error: Exception) {
            // A throwing cancellation check during grouping is reported
            // exactly as during reading, never escapes scan().
            return DuplicateScanResult(scanned, emptyList(), DuplicateScanStatus.FAILED, error.message ?: "Could not read files")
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
        // One pass per evidence level. The identity of each file is computed exactly
        // once per pass (a remote identity concatenates account id, base URL and path,
        // so recomputing it in filter/distinct/map multiplied that string work), and
        // grouping keeps first-seen key order and in-group file order exactly as the
        // previous sequence/groupBy pipeline did. Cancellation is still checked only
        // for candidate groups of more than one entry, before de-duplication.
        val grouped = LinkedHashMap<String, MutableList<Pair<String, FileItem>>>()
        for (item in files) {
            val id = identity(item)
            if (id in used) continue
            val key = keyOf(item) ?: continue
            grouped.getOrPut(key) { mutableListOf() } += id to item
        }
        for ((key, entries) in grouped) {
            if (entries.size <= 1) continue
            if (isCancelled()) throw DuplicateScanCancelled()
            val seen = HashSet<String>()
            val distinct = mutableListOf<FileItem>()
            val distinctIds = mutableListOf<String>()
            for ((id, item) in entries) {
                if (seen.add(id)) {
                    distinct += item
                    distinctIds += id
                }
            }
            if (distinct.size > 1) {
                output += DuplicateDetectionGroup(distinct, level, label(key))
                used += distinctIds
            }
        }
    }

    companion object {
        /**
         * One hash identity for grouping and counting (P12): the engine
         * already treats raw, prefixed and JSON spellings of one digest
         * (any case) as one hash group, but the local duplicate groups
         * and the remote duplicate counter grouped the stored text
         * literally, so the badge missed duplicates the scan grouped --
         * and a stored "null"/"{}" hash counted unrelated files as
         * duplicates of each other. Unknown non-digest formats keep a
         * trimmed, case-folded key so their old grouping survives.
         */
        internal fun duplicateHashKey(rawHash: String?): String? {
            canonicalHash(rawHash)?.let { return it }
            val text = rawHash?.trim().orEmpty()
            if (text.isBlank() || isPlaceholder(text)) return null
            return text.lowercase()
        }

        /** Stored placeholders ("null"/"{}" in any case or spacing) are not a hash. */
        private fun isPlaceholder(trimmed: String): Boolean =
            trimmed.lowercase() == "null" ||
                trimmed.filter { !it.isWhitespace() } == "{}"

        internal fun canonicalHash(rawHash: String?): String? {
            val text = rawHash?.trim().orEmpty()
            if (text.isBlank() || isPlaceholder(text)) return null
            val jsonAlgorithmDigest = JSON_ALGORITHM_DIGEST.find(text)
            if (jsonAlgorithmDigest != null) {
                return labelledDigest(jsonAlgorithmDigest.groupValues[1], jsonAlgorithmDigest.groupValues[2])
            }
            val jsonNamedDigest = JSON_NAMED_DIGEST.find(text)
            if (jsonNamedDigest != null) {
                return labelledDigest(jsonNamedDigest.groupValues[1], jsonNamedDigest.groupValues[2])
            }
            val prefixed = PREFIXED_DIGEST.find(text)
            if (prefixed != null) return labelledDigest(prefixed.groupValues[1], prefixed.groupValues[2])
            val rawDigest = text.lowercase().takeIf { it.matches(RAW_DIGEST) }
            return rawDigest?.let { algorithmForDigest(it) + ":" + it }
        }

        /**
         * A named algorithm is trusted only when the digest has that
         * algorithm's standard length: "md5:<64 hex>" or a sha512
         * spelling of a shorter digest is not hash evidence under
         * either label. The generic "hash" label has no standard
         * length and keeps its old grouping.
         */
        private fun labelledDigest(algorithm: String, digest: String): String? {
            val name = algorithm.lowercase()
            val expectedLength = when (name) {
                "md5" -> 32
                "sha1" -> 40
                "sha256" -> 64
                "sha512" -> 128
                else -> null
            }
            if (expectedLength != null && digest.length != expectedLength) return null
            return "$name:${digest.lowercase()}"
        }

        /** A raw digest carries no algorithm; its length is the only available evidence. */
        private fun algorithmForDigest(digest: String): String = when (digest.length) {
            32 -> "md5"
            40 -> "sha1"
            64 -> "sha256"
            128 -> "sha512"
            else -> "digest"
        }

        // Compiled once for the whole scan.
        private const val DIGEST = "([a-fA-F0-9]{32,128})"
        private const val ALGORITHM = "(sha512|sha256|sha1|md5|hash)"
        private val JSON_ALGORITHM_DIGEST = Regex(
            "\\\"algorithm\\\"\\s*:\\s*\\\"$ALGORITHM\\\".*?\\\"(?:digest|value)\\\"\\s*:\\s*\\\"$DIGEST\\\"",
            RegexOption.IGNORE_CASE,
        )
        private val JSON_NAMED_DIGEST = Regex("\\\"$ALGORITHM\\\"\\s*:\\s*\\\"$DIGEST\\\"", RegexOption.IGNORE_CASE)
        private val PREFIXED_DIGEST = Regex("^$ALGORITHM\\s*[:=]\\s*$DIGEST$", RegexOption.IGNORE_CASE)
        private val RAW_DIGEST = Regex("[a-f0-9]{32,128}")
        private val COPY_SUFFIX = Regex("\\s*(?:\\(\\d+\\)|\\[?copy(?:\\s*\\d+)?\\]?|[-_]copy(?:[-_ ]?\\d+)?)\\s*(?=\\.[^.]+$|$)")
        private val WHITESPACE = Regex("\\s+")
    }

    private fun nameAndSizeKey(item: FileItem): String = "${canonicalName(item.name)}|${item.size}"

    private fun sizeKey(item: FileItem): String = item.size.toString()

    private fun canonicalName(name: String): String = name.lowercase()
        .replace(COPY_SUFFIX, "")
        .replace(WHITESPACE, " ")
        .trim()
}
