package com.samavod.vod

import java.util.Locale

/** Why one user-typed conflict name cannot be used as-is. */
internal enum class ManualRenameRejection {
    BLANK,
    UNSAFE_NAME,
    SAME_AS_EXISTING_DESTINATION,
    NAME_ALREADY_EXISTS,
    DUPLICATE_PROPOSED_NAME
}

internal data class ManualRenameRequest(
    val conflict: BulkTransferConflict,
    val proposedName: String?
)

internal data class ManualRenamePlanEntry(
    val conflict: BulkTransferConflict,
    val acceptedName: String? = null,
    val rejection: ManualRenameRejection? = null,
    /** Safe auto-renamed fallback the dialog may offer; never applied silently. */
    val suggestedName: String? = null
) {
    val accepted: Boolean get() = acceptedName != null
}

internal data class ManualRenamePlan(val entries: List<ManualRenamePlanEntry>) {
    val allAccepted: Boolean get() = entries.all { it.accepted }
    val rejected: List<ManualRenamePlanEntry> get() = entries.filterNot { it.accepted }
}

/**
 * Prompt 13 (item 113): validates names the user typed manually for individual
 * transfer conflicts, outside MainActivity so the dialog only collects text.
 * The bulk policy covers one choice for all conflicts (skip / auto-rename /
 * confirmed replace / cancel); this covers the per-item manual rename.
 *
 * Safety rules that must not be relaxed by callers:
 * - A proposed name is accepted only if it is a safe single segment and is
 *   free (case-insensitive) against destination names, allowed items' names
 *   and every earlier accepted manual name, so two items can never be planned
 *   onto the same target.
 * - Keeping the original name is accepted only when that name is actually
 *   free (first duplicate); for a DESTINATION_EXISTS conflict it is rejected,
 *   never silently turned into a replace.
 * - A rejected name reserves nothing and is never "fixed" silently: the entry
 *   carries a reason plus an optional auto-rename suggestion for the dialog
 *   to offer, and the caller must not enqueue rejected entries.
 */
internal object ManualTransferRenamePolicy {

    fun plan(
        requests: List<ManualRenameRequest>,
        destinationNames: Set<String>,
        allowedNames: Set<String> = emptySet()
    ): ManualRenamePlan {
        val taken = (destinationNames + allowedNames)
            .mapTo(mutableSetOf()) { it.lowercase(Locale.ROOT) }
        val acceptedLower = mutableSetOf<String>()
        val entries = requests.map { request ->
            val original = request.conflict.item.name
            val candidate = request.proposedName?.trim().orEmpty()
            val lower = candidate.lowercase(Locale.ROOT)
            val rejection = when {
                candidate.isEmpty() -> ManualRenameRejection.BLANK
                !RemoteRenamePolicy.isSafeSegment(candidate) ->
                    ManualRenameRejection.UNSAFE_NAME
                lower in acceptedLower -> ManualRenameRejection.DUPLICATE_PROPOSED_NAME
                lower in taken && candidate.equals(original, ignoreCase = true) &&
                    request.conflict.reason ==
                    BulkTransferConflictReason.DESTINATION_EXISTS ->
                    ManualRenameRejection.SAME_AS_EXISTING_DESTINATION
                lower in taken -> ManualRenameRejection.NAME_ALREADY_EXISTS
                else -> null
            }
            if (rejection == null) {
                taken += lower
                acceptedLower += lower
                ManualRenamePlanEntry(request.conflict, acceptedName = candidate)
            } else {
                val suggestion = try {
                    TransferRenamePlanner.suggestAvailableName(original, taken)
                } catch (_: IllegalArgumentException) {
                    null
                }
                ManualRenamePlanEntry(
                    request.conflict,
                    rejection = rejection,
                    suggestedName = suggestion
                )
            }
        }
        return ManualRenamePlan(entries)
    }
}
