package com.samavod.vod

/** Which stored privacy data a toggle controls. */
internal enum class PrivacyDataKind {
    RECENT_HISTORY,
    DIAGNOSTIC_LOG
}

/** Existing stored data to erase when a privacy toggle is turned off. */
internal data class PrivacyClearPlan(
    val clearRecentHistory: Boolean = false,
    val clearDiagnosticLog: Boolean = false
) {
    val isEmpty: Boolean get() = !clearRecentHistory && !clearDiagnosticLog
}

/**
 * Prompt 16 (item 138): what turning a privacy toggle OFF does to data that
 * was already stored while it was on. The write gates in
 * ScanDatabase.addRecent/addRecentFile and AppLog.info only stop future
 * writes; this policy covers the existing rows.
 *
 * Rules:
 * - Only an actual on -> off transition plans a clear. Turning a toggle on,
 *   or setting it to the value it already has, clears nothing.
 * - The two toggles are independent: disabling recent history never touches
 *   the diagnostic log and vice versa.
 * - This policy is invoked only from the explicit settings toggle. The
 *   SettingsRepository setters deliberately do NOT clear, so restoring a
 *   backup that carries `false` (BackupManager writes the keys directly)
 *   can never erase stored data as a side effect.
 * - Clearing is irreversible, so the settings UI must confirm with the user
 *   before applying a non-empty plan, then close the write gate first
 *   (setter) and only then erase, so no new row can land after the clear.
 */
internal object PrivacyDisableClearPolicy {

    fun planForToggle(kind: PrivacyDataKind, wasEnabled: Boolean, isEnabled: Boolean): PrivacyClearPlan {
        if (!wasEnabled || isEnabled) return PrivacyClearPlan()
        return when (kind) {
            PrivacyDataKind.RECENT_HISTORY -> PrivacyClearPlan(clearRecentHistory = true)
            PrivacyDataKind.DIAGNOSTIC_LOG -> PrivacyClearPlan(clearDiagnosticLog = true)
        }
    }

    fun plan(
        recentWasEnabled: Boolean,
        recentIsEnabled: Boolean,
        diagnosticWasEnabled: Boolean,
        diagnosticIsEnabled: Boolean
    ): PrivacyClearPlan {
        val recent = planForToggle(
            PrivacyDataKind.RECENT_HISTORY, recentWasEnabled, recentIsEnabled
        )
        val diagnostic = planForToggle(
            PrivacyDataKind.DIAGNOSTIC_LOG, diagnosticWasEnabled, diagnosticIsEnabled
        )
        return PrivacyClearPlan(
            clearRecentHistory = recent.clearRecentHistory,
            clearDiagnosticLog = diagnostic.clearDiagnosticLog
        )
    }
}

/**
 * Applies a [PrivacyClearPlan] to the stored data, outside MainActivity.
 * Erases only what the plan names: recent files/locations and/or the
 * diagnostic `operations` log. Favorites, files, accounts and every other
 * table are untouched.
 *
 * Both planned clears are attempted even if the first fails; the first
 * failure is then rethrown so the caller can report it. By then the write
 * gate is already off (see policy docs), so nothing new is recorded while
 * the user retries through the explicit clear actions.
 */
internal class PrivacyExistingDataClearer(
    private val clearRecentHistory: () -> Unit,
    private val clearDiagnosticLog: () -> Unit
) {
    constructor(database: ScanDatabase) : this(
        clearRecentHistory = { database.clearRecentHistory() },
        clearDiagnosticLog = { database.clearLogs() }
    )

    fun apply(plan: PrivacyClearPlan): PrivacyClearPlan {
        var failure: Throwable? = null
        if (plan.clearRecentHistory) {
            try {
                clearRecentHistory()
            } catch (error: Throwable) {
                failure = error
            }
        }
        if (plan.clearDiagnosticLog) {
            try {
                clearDiagnosticLog()
            } catch (error: Throwable) {
                if (failure == null) failure = error
            }
        }
        failure?.let { throw it }
        return plan
    }
}
