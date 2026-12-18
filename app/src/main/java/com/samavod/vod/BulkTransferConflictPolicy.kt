package com.samavod.vod

/** What one bulk conflict choice means for a single preflight conflict. */
internal enum class BulkConflictDisposition {
    /** Transfer under the original name (first duplicate, name still free). */
    PROCEED_ORIGINAL,

    /** Transfer under [BulkConflictPlanEntry.targetName], planned and reserved. */
    PROCEED_RENAMED,

    /** Replace the existing destination item; only after explicit confirmation. */
    REPLACE_EXISTING,

    /** Do not transfer this item; nothing at the destination is touched. */
    SKIP,

    /** Abort the whole batch before anything is enqueued. */
    CANCEL_ALL
}

internal data class BulkConflictPlanEntry(
    val conflict: BulkTransferConflict,
    val disposition: BulkConflictDisposition,
    val targetName: String? = null
) {
    val executable: Boolean
        get() = disposition == BulkConflictDisposition.PROCEED_ORIGINAL ||
            disposition == BulkConflictDisposition.PROCEED_RENAMED ||
            disposition == BulkConflictDisposition.REPLACE_EXISTING
}

internal data class BulkConflictPlan(val entries: List<BulkConflictPlanEntry>) {
    val executable: List<BulkConflictPlanEntry> get() = entries.filter { it.executable }
    val skipped: List<BulkConflictPlanEntry>
        get() = entries.filter { it.disposition == BulkConflictDisposition.SKIP }
    val cancelled: Boolean
        get() = entries.any { it.disposition == BulkConflictDisposition.CANCEL_ALL }
}

/**
 * Prompt 13 (item 113): applies ONE user conflict choice to every preflight
 * conflict in a batch, outside MainActivity so the choice dialog only has to
 * collect the action and hand it here. Pure: plans names, mutates nothing.
 *
 * Safety rules that must not be relaxed by callers:
 * - REPLACE is never inferred. Without [replaceConfirmed] (the second,
 *   explicit confirmation dialog) every conflict degrades to SKIP.
 * - REPLACE never applies to a folder source, nor to a destination known
 *   to be a folder ([destinationIsDirectory]): replacing a tree, or with a
 *   tree, is skip/rename territory (TransferConflictKindPolicy), and the
 *   plan must not offer what the runtime resolver would refuse.
 * - REPLACE never applies to a DUPLICATE_SELECTION conflict: the second item
 *   would replace the first one just transferred. Duplicates are skipped
 *   under REPLACE, and only the first same-name DESTINATION_EXISTS entry may
 *   replace; later same-name entries are skipped for the same reason.
 * - RENAME reserves every planned name (case-insensitive) against the
 *   destination names, the allowed items' names and earlier planned names,
 *   so two planned items can never collide with each other. The first
 *   duplicate keeps its original name when that name is still free.
 * - An item whose name cannot be auto-renamed safely is skipped, never
 *   transferred under an unsafe name and never allowed to fail the batch.
 */
internal object BulkTransferConflictPolicy {

    fun plan(
        conflicts: List<BulkTransferConflict>,
        destinationNames: Set<String>,
        allowedNames: Set<String> = emptySet(),
        action: TransferConflictAction,
        replaceConfirmed: Boolean = false,
        destinationIsDirectory: Map<String, Boolean> = emptyMap()
    ): BulkConflictPlan {
        // Reservation identity is TransferConflictPolicy.nameKey
        // (trim + lowercase): a destination listed padded still
        // reserves its trimmed name, so a conflict cannot proceed
        // under the original name into that collision.
        val destinationKeys = destinationNames
            .mapTo(mutableSetOf()) { TransferConflictPolicy.nameKey(it) }
        val taken = (destinationNames + allowedNames)
            .mapTo(mutableSetOf()) { TransferConflictPolicy.nameKey(it) }
        val replacedNames = mutableSetOf<String>()
        val entries = conflicts.map { conflict ->
            val name = conflict.item.name
            val lower = TransferConflictPolicy.nameKey(name)
            when (action) {
                TransferConflictAction.CANCEL ->
                    BulkConflictPlanEntry(conflict, BulkConflictDisposition.CANCEL_ALL)

                TransferConflictAction.SKIP ->
                    BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)

                TransferConflictAction.REPLACE -> when {
                    !replaceConfirmed ->
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    conflict.reason == BulkTransferConflictReason.DUPLICATE_SELECTION ->
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    conflict.item.isDir ->
                        // Folder source: replace would discard the existing
                        // entry for a whole tree; kind guard says skip.
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    destinationIsDirectory[lower] == true ->
                        // Known folder destination: file-over-folder replace
                        // would destroy the tree for one file; skip.
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    lower !in destinationKeys ->
                        // A confirmed replace is accepted only for a name
                        // that actually exists at the destination.
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    !replacedNames.add(lower) ->
                        BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                    else -> BulkConflictPlanEntry(
                        conflict, BulkConflictDisposition.REPLACE_EXISTING, name
                    )
                }

                TransferConflictAction.RENAME -> {
                    if (lower !in taken) {
                        // First duplicate whose name is still free keeps it;
                        // reserve it so the next duplicate is renamed.
                        taken += lower
                        BulkConflictPlanEntry(
                            conflict, BulkConflictDisposition.PROCEED_ORIGINAL, name
                        )
                    } else {
                        val planned = try {
                            TransferRenamePlanner.suggestAvailableName(name, taken)
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                        if (planned == null) {
                            BulkConflictPlanEntry(conflict, BulkConflictDisposition.SKIP)
                        } else {
                            taken += TransferConflictPolicy.nameKey(planned)
                            BulkConflictPlanEntry(
                                conflict, BulkConflictDisposition.PROCEED_RENAMED, planned
                            )
                        }
                    }
                }
            }
        }
        return BulkConflictPlan(entries)
    }

    /**
     * Restores a stored bulk choice (resume payload). Unknown or missing
     * values, and REPLACE without a stored explicit confirmation, degrade to
     * SKIP: a resumed transfer must never start replacing on its own.
     */
    fun restoredAction(stored: String?, replaceConfirmed: Boolean = false): TransferConflictAction {
        val parsed = TransferConflictAction.values()
            .firstOrNull { it.name.equals(stored?.trim(), ignoreCase = true) }
            ?: return TransferConflictAction.SKIP
        return if (parsed == TransferConflictAction.REPLACE && !replaceConfirmed) {
            TransferConflictAction.SKIP
        } else {
            parsed
        }
    }
}

/**
 * Runtime half of the bulk choice: the pure, thread-safe
 * `conflictResolver` handed to CrossAccountTransfer so a conflict that only
 * appears at execution time (TOCTOU) is settled by the same choice the user
 * already made, instead of failing the rest of the batch. It shows no UI and
 * is safe to call from the transfer worker thread, including recursively for
 * folder children.
 *
 * RENAME reserves each suggested name before returning it, so two items (or
 * two folder children) can never be offered the same target name.
 */
internal class BulkTransferConflictResolver(
    private val action: TransferConflictAction,
    private val replaceConfirmed: Boolean = false,
    initiallyTaken: Set<String> = emptySet()
) {
    private val taken = initiallyTaken
        .mapTo(mutableSetOf()) { TransferConflictPolicy.nameKey(it) }

    /** Names already replaced at runtime: one replace per name, as in plan(). */
    private val replacedNames = mutableSetOf<String>()

    @Synchronized
    fun decide(item: FileItem, existing: FileItem): TransferConflictDecision =
        when (action) {
            TransferConflictAction.SKIP ->
                TransferConflictDecision(TransferConflictAction.SKIP)

            TransferConflictAction.CANCEL ->
                TransferConflictDecision(TransferConflictAction.CANCEL)

            TransferConflictAction.REPLACE ->
                if (TransferConflictKindPolicy.classify(item.isDirectory, existing.isDirectory) !=
                    TransferConflictKind.FILE_OVER_FILE
                ) {
                    // Item 113 kind guard: folder-involved replace degrades
                    // to skip, never to a batch failure, even when confirmed.
                    TransferConflictDecision(TransferConflictAction.SKIP)
                } else if (!replaceConfirmed) {
                    // Confirmation is never inferred at runtime either.
                    TransferConflictDecision(TransferConflictAction.SKIP)
                } else if (!replacedNames.add(TransferConflictPolicy.nameKey(existing.name))) {
                    // Second same-name conflict: replacing again could
                    // replace the item the first decision just transferred.
                    TransferConflictDecision(TransferConflictAction.SKIP)
                } else {
                    TransferConflictDecision(TransferConflictAction.REPLACE, confirmed = true)
                }

            TransferConflictAction.RENAME -> {
                taken += TransferConflictPolicy.nameKey(existing.name)
                val suggested = try {
                    TransferRenamePlanner.suggestAvailableName(item.name, taken)
                } catch (_: IllegalArgumentException) {
                    null
                }
                if (suggested == null || TransferConflictPolicy.nameKey(suggested) == TransferConflictPolicy.nameKey(existing.name)) {
                    TransferConflictDecision(TransferConflictAction.SKIP)
                } else {
                    taken += TransferConflictPolicy.nameKey(suggested)
                    TransferConflictDecision(TransferConflictAction.RENAME, newName = suggested)
                }
            }
        }

    /** Adapter for CrossAccountTransfer's `conflictResolver` parameter. */
    fun asFunction(): (FileItem, FileItem) -> TransferConflictDecision = ::decide
}
