package com.samavod.vod

enum class TransferConflictAction {
    REPLACE,
    SKIP,
    RENAME,
    CANCEL
}

data class TransferConflictDecision(
    val action: TransferConflictAction,
    val newName: String? = null,
    val confirmed: Boolean = false
)

sealed interface TransferConflictResolution {
    data class Proceed(val targetName: String, val replaceExisting: Boolean) : TransferConflictResolution
    object Skip : TransferConflictResolution
    object Cancel : TransferConflictResolution
    data class Reject(val reason: String) : TransferConflictResolution
}

/**
 * Pure conflict policy shared by preflight and transfer engines.
 * Replacement is never inferred: callers must supply explicit confirmation.
 */
internal object TransferConflictPolicy {
    // Canonical name identity (P12): a destination listed as
    // " movie-copy.mkv " is the same name as the trimmed candidate, so a
    // rename onto it must be rejected, never proceeded into a collision.
    internal fun nameKey(name: String): String = name.trim().lowercase()

    fun resolve(
        currentName: String,
        decision: TransferConflictDecision,
        destinationNames: Set<String>
    ): TransferConflictResolution {
        return when (decision.action) {
            TransferConflictAction.SKIP -> TransferConflictResolution.Skip
            TransferConflictAction.CANCEL -> TransferConflictResolution.Cancel
            TransferConflictAction.REPLACE -> {
                if (!decision.confirmed) {
                    TransferConflictResolution.Reject("Replacing an existing destination requires explicit confirmation")
                } else {
                    TransferConflictResolution.Proceed(currentName, replaceExisting = true)
                }
            }
            TransferConflictAction.RENAME -> {
                val candidate = decision.newName?.trim().orEmpty()
                when {
                    !RemoteRenamePolicy.isSafeSegment(candidate) ->
                        TransferConflictResolution.Reject("The replacement name is invalid")
                    nameKey(candidate) == nameKey(currentName) ->
                        TransferConflictResolution.Reject("Choose a name different from the conflicting destination")
                    destinationNames.any { nameKey(it) == nameKey(candidate) } ->
                        TransferConflictResolution.Reject("The chosen destination name already exists")
                    else -> TransferConflictResolution.Proceed(candidate, replaceExisting = false)
                }
            }
        }
    }
}

/**
 * Sequential auto-rename planning for conflict resolution (Prompt 13, item 113).
 * Pure and deterministic: never mutates destinations, only proposes names.
 */
internal object TransferRenamePlanner {
    /** First free "name (n).ext" variant, case-insensitive against [taken]. */
    fun suggestAvailableName(currentName: String, taken: Set<String>): String {
        val trimmed = currentName.trim()
        require(RemoteRenamePolicy.isSafeSegment(trimmed)) { "Unsafe name" }
        return suggestWithTakenLower(trimmed, taken.mapTo(HashSet()) { TransferConflictPolicy.nameKey(it) })
    }

    // [takenLower] must already hold every taken name by nameKey. Batch
    // planning maintains that set incrementally instead of keying the
    // whole destination folder again for every name in the batch, which
    // made planning quadratic in (batch size x destination size).
    private fun suggestWithTakenLower(trimmed: String, takenLower: Set<String>): String {
        if (TransferConflictPolicy.nameKey(trimmed) !in takenLower) return trimmed
        val dot = trimmed.lastIndexOf('.')
        val base: String
        val ext: String
        if (dot > 0) { base = trimmed.substring(0, dot); ext = trimmed.substring(dot) }
        else { base = trimmed; ext = "" }
        // A taken name at (or near) the 255-byte segment limit must not
        // spin forever generating over-limit candidates: the base is
        // truncated so suffix + extension stay inside the limit, and the
        // search itself is capped. Exhaustion throws, which callers
        // already turn into "no suggestion" / SKIP.
        for (n in 1..MAX_SUGGESTION_ATTEMPTS) {
            val suffix = " ($n)"
            val baseBudget = RemoteRenamePolicy.MAX_SEGMENT_UTF8_BYTES -
                RemoteRenamePolicy.utf8ByteLength(suffix) -
                RemoteRenamePolicy.utf8ByteLength(ext)
            // The suffix only grows, so a non-positive budget never recovers.
            require(baseBudget > 0) { "No safe suggestion fits the segment limit" }
            val truncated = truncateToUtf8Bytes(base, baseBudget)
            // Only a truncated base is tidied; an untruncated base keeps
            // its exact spelling, as before.
            val fittedBase = if (truncated.length < base.length) truncated.trimEnd() else truncated
            require(fittedBase.isNotEmpty()) { "No safe suggestion fits the segment limit" }
            val candidate = "$fittedBase$suffix$ext"
            if (TransferConflictPolicy.nameKey(candidate) !in takenLower && RemoteRenamePolicy.isSafeSegment(candidate)) return candidate
        }
        throw IllegalArgumentException("No available suggestion within $MAX_SUGGESTION_ATTEMPTS attempts")
    }

    // Truncate by whole code points so a multi-byte character (or a
    // surrogate pair) is never split at the byte budget.
    private fun truncateToUtf8Bytes(value: String, maxBytes: Int): String {
        if (RemoteRenamePolicy.utf8ByteLength(value) <= maxBytes) return value
        val out = StringBuilder()
        var bytes = 0
        var index = 0
        while (index < value.length) {
            val codePoint = Character.codePointAt(value, index)
            val charCount = Character.charCount(codePoint)
            val piece = value.substring(index, index + charCount)
            val pieceBytes = RemoteRenamePolicy.utf8ByteLength(piece)
            if (bytes + pieceBytes > maxBytes) break
            out.append(piece)
            bytes += pieceBytes
            index += charCount
        }
        return out.toString()
    }

    private const val MAX_SUGGESTION_ATTEMPTS = 10_000

    /** Plan unique target names for a batch, reserving each planned name. */
    fun planBatchNames(names: List<String>, destinationNames: Set<String>): List<String> {
        // Same taken set the old loop rebuilt (and lowercased) per name:
        // destination names plus each planned name, compared lowercased.
        val takenLower = destinationNames.mapTo(HashSet()) { TransferConflictPolicy.nameKey(it) }
        val plannedNames = ArrayList<String>(names.size)
        for (name in names) {
            val trimmed = name.trim()
            require(RemoteRenamePolicy.isSafeSegment(trimmed)) { "Unsafe name" }
            val planned = suggestWithTakenLower(trimmed, takenLower)
            takenLower += TransferConflictPolicy.nameKey(planned)
            plannedNames += planned
        }
        return plannedNames
    }
}
