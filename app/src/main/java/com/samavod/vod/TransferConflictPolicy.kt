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
                    candidate.equals(currentName, ignoreCase = true) ->
                        TransferConflictResolution.Reject("Choose a name different from the conflicting destination")
                    destinationNames.any { it.equals(candidate, ignoreCase = true) } ->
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
        val takenLower = taken.map { it.lowercase() }.toSet()
        if (trimmed.lowercase() !in takenLower) return trimmed
        val dot = trimmed.lastIndexOf('.')
        val base: String
        val ext: String
        if (dot > 0) { base = trimmed.substring(0, dot); ext = trimmed.substring(dot) }
        else { base = trimmed; ext = "" }
        var n = 1
        while (true) {
            val candidate = "$base ($n)$ext"
            if (candidate.lowercase() !in takenLower && RemoteRenamePolicy.isSafeSegment(candidate)) return candidate
            n++
        }
    }

    /** Plan unique target names for a batch, reserving each planned name. */
    fun planBatchNames(names: List<String>, destinationNames: Set<String>): List<String> {
        val taken = destinationNames.toMutableSet()
        return names.map { name ->
            val planned = suggestAvailableName(name, taken)
            taken += planned
            planned
        }
    }
}
