package com.samavod.vod

/** What kind of entries collide at the destination (Prompt 13, item 113). */
internal enum class TransferConflictKind {
    FILE_OVER_FILE,
    DIR_OVER_DIR,
    FILE_OVER_DIR,
    DIR_OVER_FILE
}

/**
 * Type-aware guard on top of [TransferConflictPolicy]: names alone do not
 * say whether replacing is safe. Replacing a folder with a file (or the
 * reverse) would destroy a whole tree for one entry, and replacing a
 * folder with a folder silently discards the existing contents instead of
 * merging, so REPLACE is only ever offered for file-over-file. Every other
 * kind must skip, rename, or cancel; explicit confirmation cannot widen
 * this, because the confirmation dialog describes one entry, not a tree.
 */
internal object TransferConflictKindPolicy {
    fun classify(sourceIsDir: Boolean, destinationIsDir: Boolean): TransferConflictKind = when {
        sourceIsDir && destinationIsDir -> TransferConflictKind.DIR_OVER_DIR
        sourceIsDir -> TransferConflictKind.DIR_OVER_FILE
        destinationIsDir -> TransferConflictKind.FILE_OVER_DIR
        else -> TransferConflictKind.FILE_OVER_FILE
    }

    fun allowedActions(kind: TransferConflictKind): Set<TransferConflictAction> =
        if (kind == TransferConflictKind.FILE_OVER_FILE) {
            setOf(
                TransferConflictAction.REPLACE,
                TransferConflictAction.SKIP,
                TransferConflictAction.RENAME,
                TransferConflictAction.CANCEL
            )
        } else {
            setOf(
                TransferConflictAction.SKIP,
                TransferConflictAction.RENAME,
                TransferConflictAction.CANCEL
            )
        }

    /** Reject a REPLACE the kind forbids, even when confirmed; pass others through. */
    fun guard(
        kind: TransferConflictKind,
        decision: TransferConflictDecision
    ): TransferConflictResolution? =
        if (decision.action == TransferConflictAction.REPLACE &&
            kind != TransferConflictKind.FILE_OVER_FILE
        ) {
            TransferConflictResolution.Reject(
                "Replacing a folder, or replacing with a folder, is not allowed; rename or skip instead"
            )
        } else {
            null
        }
}
