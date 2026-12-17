package com.samavod.vod

/**
 * Which deletions the Prompt 16 "confirm before deleting" setting governs.
 *
 * Turning the setting off must only skip the plain confirmation dialog for
 * an ordinary, user-selected deletion. It must never bypass a safety
 * review: duplicate cleanup revalidates that a verified copy stays behind,
 * a completed (archival) account requires typing the account name, and
 * deleting the local index destroys scan metadata for a whole account.
 * Those three always ask, whatever the setting says, so the setting can
 * never silently weaken them.
 *
 * MainActivity wiring: classify each delete entry point with [DeleteKind],
 * ask [requiresConfirmation] with the stored setting, and only then show
 * or skip its dialog. The duplicate-review and completed-account flows
 * keep their existing dialogs and typed guard unchanged.
 */
internal enum class DeleteKind {
    /** Selected remote files/folders in the file manager. */
    REMOTE_FILES,

    /** Selected local library files. */
    LOCAL_FILES,

    /** A saved rule or saved workflow (small, recreatable). */
    SAVED_ITEM,

    /** Duplicate cleanup: review lists what is kept; always shown. */
    DUPLICATE_REVIEW,

    /** Destructive action on a completed account: typed guard; always shown. */
    COMPLETED_ACCOUNT,

    /** Deleting the whole local index for an account; always shown. */
    LOCAL_INDEX
}

internal object DeleteConfirmationPolicy {

    fun requiresConfirmation(settingEnabled: Boolean, kind: DeleteKind): Boolean =
        when (kind) {
            DeleteKind.DUPLICATE_REVIEW,
            DeleteKind.COMPLETED_ACCOUNT,
            DeleteKind.LOCAL_INDEX -> true
            DeleteKind.REMOTE_FILES,
            DeleteKind.LOCAL_FILES,
            DeleteKind.SAVED_ITEM -> settingEnabled
        }
}
