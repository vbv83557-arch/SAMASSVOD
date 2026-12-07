package com.samavod.vod

internal enum class TransferConflictAction {
    REPLACE,
    SKIP,
    RENAME,
    CANCEL
}

internal data class TransferConflictDecision(
    val action: TransferConflictAction,
    val newName: String? = null,
    val confirmed: Boolean = false
)

internal sealed interface TransferConflictResolution {
    data class Proceed(val targetName: String, val replaceExisting: Boolean) : TransferConflictResolution
    data object Skip : TransferConflictResolution
    data object Cancel : TransferConflictResolution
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
