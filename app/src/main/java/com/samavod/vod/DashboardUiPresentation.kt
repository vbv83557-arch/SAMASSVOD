package com.samavod.vod

/**
 * Temporary UI-facing input used while the data contract is developed on its own branch.
 *
 * Production values must be supplied by the KH-013 adapter; this type deliberately has no
 * database, repository, network, or Android dependencies.
 */
internal data class DashboardUiFixture(
    val connection: DashboardUiConnection,
    val savedAccountCount: Int?,
    val accountIds: List<Long>,
    val activeAccountId: Long?,
    val activeAccountName: String?,
    val index: DashboardUiIndex,
    val indexedFileCount: Int?,
    val indexedFolderCount: Int?,
    val indexedBytes: Long?,
    val duplicateGroupCount: Int?,
    val operations: DashboardUiOperations
)

internal enum class DashboardUiLanguage { ENGLISH, ARABIC }

internal enum class DashboardUiConnection {
    CONNECTED, CONNECTING, OFFLINE, SESSION_EXPIRED, ERROR
}

internal enum class DashboardUiIndex {
    EMPTY, INDEXING, UP_TO_DATE, STALE, FAILED, OFFLINE
}

internal sealed class DashboardUiOperations {
    object None : DashboardUiOperations()
    data class Active(val count: Int) : DashboardUiOperations()
    data class Failed(val count: Int) : DashboardUiOperations()
    data class Completed(val count: Int) : DashboardUiOperations()
}

internal enum class DashboardUiDestination {
    SOURCES, FILE_MANAGER, ANALYTICS, DUPLICATES, OPERATIONS, SCAN, COMPARE
}

internal enum class DashboardUiMetricId {
    SAVED_ACCOUNTS, INDEXED_FILES, INDEXED_FOLDERS, INDEXED_FILE_SIZE, DUPLICATE_GROUPS, ACTIVE_OPERATIONS
}

internal data class DashboardUiMetric(
    val id: DashboardUiMetricId,
    val label: String,
    /** Null means unavailable; the string "0" is a real, known zero. */
    val value: String?,
    val destination: DashboardUiDestination
)

internal data class DashboardUiShortcut(
    val label: String,
    val symbol: String,
    val destination: DashboardUiDestination
)

internal sealed class DashboardUiRefreshDecision {
    object DisabledWhileConnecting : DashboardUiRefreshDecision()
    object NoSavedAccount : DashboardUiRefreshDecision()
    data class ConnectAccount(val accountId: Long) : DashboardUiRefreshDecision()
}

internal data class DashboardUiModel(
    val connectionLabel: String,
    val accountSummary: String,
    val indexSummary: String,
    val operationsSummary: String,
    val metrics: List<DashboardUiMetric>,
    val shortcuts: List<DashboardUiShortcut>,
    val refreshEnabled: Boolean,
    val refreshDecision: DashboardUiRefreshDecision
)

internal object DashboardUiPresentation {
    fun present(input: DashboardUiFixture, language: DashboardUiLanguage): DashboardUiModel {
        val ar = language == DashboardUiLanguage.ARABIC
        val refreshDecision = when {
            input.connection == DashboardUiConnection.CONNECTING ->
                DashboardUiRefreshDecision.DisabledWhileConnecting
            input.activeAccountId != null && input.activeAccountId in input.accountIds ->
                DashboardUiRefreshDecision.ConnectAccount(input.activeAccountId)
            input.accountIds.firstOrNull() != null ->
                DashboardUiRefreshDecision.ConnectAccount(input.accountIds.first())
            else -> DashboardUiRefreshDecision.NoSavedAccount
        }

        return DashboardUiModel(
            connectionLabel = connectionLabel(input.connection, ar),
            accountSummary = accountSummary(input, ar),
            indexSummary = indexSummary(input.index, ar),
            operationsSummary = operationsSummary(input.operations, ar),
            metrics = metrics(input, ar),
            shortcuts = shortcuts(ar),
            refreshEnabled = input.connection != DashboardUiConnection.CONNECTING,
            refreshDecision = refreshDecision
        )
    }

    private fun connectionLabel(state: DashboardUiConnection, ar: Boolean): String = when (state) {
        DashboardUiConnection.CONNECTED -> if (ar) "متصل" else "CONNECTED"
        DashboardUiConnection.CONNECTING -> if (ar) "جارٍ الاتصال" else "CONNECTING"
        DashboardUiConnection.OFFLINE -> if (ar) "غير متصل" else "OFFLINE"
        DashboardUiConnection.SESSION_EXPIRED -> if (ar) "انتهت الجلسة" else "SESSION EXPIRED"
        DashboardUiConnection.ERROR -> if (ar) "تعذر الاتصال" else "CONNECTION ERROR"
    }

    private fun accountSummary(input: DashboardUiFixture, ar: Boolean): String {
        val count = input.savedAccountCount
            ?: return if (ar) "الحسابات المحفوظة: غير متاح" else "Saved accounts: Unavailable"
        val active = input.activeAccountName
        val activeAccountIsSaved = input.activeAccountId != null &&
            input.activeAccountId in input.accountIds
        return when {
            count < 0 -> if (ar) "الحسابات المحفوظة: غير متاح" else "Saved accounts: Unavailable"
            count == 0 -> if (ar) "لا توجد حسابات محفوظة" else "No saved accounts"
            !activeAccountIsSaved || active.isNullOrBlank() ->
                if (ar) "لا يوجد حساب نشط" else "No active account"
            else -> if (ar) "الحساب النشط: $active" else "Active account: $active"
        }
    }

    private fun indexSummary(state: DashboardUiIndex, ar: Boolean): String = when (state) {
        DashboardUiIndex.EMPTY -> if (ar) "لم تتم فهرسة بيانات بعد" else "No indexed data"
        DashboardUiIndex.INDEXING -> if (ar) "جارٍ فهرسة البيانات" else "Indexing"
        DashboardUiIndex.UP_TO_DATE -> if (ar) "الفهرس محدث" else "Index up to date"
        DashboardUiIndex.STALE -> if (ar) "الفهرس قديم" else "Index is stale"
        DashboardUiIndex.FAILED -> if (ar) "فشلت آخر فهرسة" else "Last indexing failed"
        DashboardUiIndex.OFFLINE -> if (ar) "الفهرس غير متاح دون اتصال" else "Index unavailable offline"
    }

    private fun operationsSummary(state: DashboardUiOperations, ar: Boolean): String = when (state) {
        DashboardUiOperations.None -> if (ar) "لا توجد عمليات حديثة" else "No recent operations"
        is DashboardUiOperations.Active -> if (state.count < 0) unavailable(ar)
            else if (ar) "عمليات نشطة: ${state.count}" else "Active operations: ${state.count}"
        is DashboardUiOperations.Failed -> if (state.count < 0) unavailable(ar)
            else if (ar) "عمليات فاشلة: ${state.count}" else "Failed operations: ${state.count}"
        is DashboardUiOperations.Completed -> if (state.count < 0) unavailable(ar)
            else if (ar) "عمليات مكتملة: ${state.count}" else "Completed operations: ${state.count}"
    }

    private fun metrics(input: DashboardUiFixture, ar: Boolean): List<DashboardUiMetric> {
        val accountValue = input.savedAccountCount?.takeIf { it >= 0 }?.toString()
        val fileValue = input.indexedFileCount?.takeIf { it >= 0 }?.toString()
        val folderValue = input.indexedFolderCount?.takeIf { it >= 0 }?.toString()
        val sizeValue = input.indexedBytes?.takeIf { it >= 0L }?.let(::formatIndexedBytes)
        val duplicateValue = input.duplicateGroupCount?.takeIf { it >= 0 }?.toString()
        val activeValue = when (val state = input.operations) {
            DashboardUiOperations.None -> "0"
            is DashboardUiOperations.Active -> state.count.takeIf { it >= 0 }?.toString()
            is DashboardUiOperations.Failed, is DashboardUiOperations.Completed -> "0"
        }

        return listOf(
            DashboardUiMetric(
                DashboardUiMetricId.SAVED_ACCOUNTS,
                if (ar) "الحسابات المحفوظة" else "Saved accounts",
                accountValue,
                DashboardUiDestination.SOURCES
            ),
            DashboardUiMetric(
                DashboardUiMetricId.INDEXED_FILES,
                if (ar) "الملفات المفهرسة" else "Indexed files",
                fileValue,
                DashboardUiDestination.FILE_MANAGER
            ),
            DashboardUiMetric(
                DashboardUiMetricId.INDEXED_FOLDERS,
                if (ar) "المجلدات المفهرسة" else "Indexed folders",
                folderValue,
                DashboardUiDestination.FILE_MANAGER
            ),
            DashboardUiMetric(
                DashboardUiMetricId.INDEXED_FILE_SIZE,
                if (ar) "حجم الملفات المفهرسة" else "Indexed file size",
                sizeValue,
                DashboardUiDestination.ANALYTICS
            ),
            DashboardUiMetric(
                DashboardUiMetricId.DUPLICATE_GROUPS,
                if (ar) "مجموعات المكررات" else "Duplicate groups",
                duplicateValue,
                DashboardUiDestination.DUPLICATES
            ),
            DashboardUiMetric(
                DashboardUiMetricId.ACTIVE_OPERATIONS,
                if (ar) "العمليات النشطة" else "Active operations",
                activeValue,
                DashboardUiDestination.OPERATIONS
            )
        )
    }

    private fun shortcuts(ar: Boolean): List<DashboardUiShortcut> = listOf(
        DashboardUiShortcut(
            if (ar) "استعراض الملفات" else "Browse files",
            "▤",
            DashboardUiDestination.FILE_MANAGER
        ),
        DashboardUiShortcut(
            if (ar) "فحص المكتبة" else "Scan library",
            "⌕",
            DashboardUiDestination.SCAN
        ),
        DashboardUiShortcut(
            if (ar) "مقارنة الحسابات" else "Compare accounts",
            "⇄",
            DashboardUiDestination.COMPARE
        ),
        DashboardUiShortcut(
            if (ar) "التكرارات" else "Duplicates",
            "⧉",
            DashboardUiDestination.DUPLICATES
        ),
        DashboardUiShortcut(
            if (ar) "النسخ الاحتياطي" else "Backup",
            "↥",
            DashboardUiDestination.SCAN
        ),
        DashboardUiShortcut(
            if (ar) "العمليات" else "Operations",
            "⇄",
            DashboardUiDestination.OPERATIONS
        )
    )

    private fun unavailable(ar: Boolean): String = if (ar) "غير متاح" else "Unavailable"

    private fun formatIndexedBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB", "PB", "EB")
        var value = bytes.toDouble()
        var unit = -1
        do {
            value /= 1024.0
            unit++
        } while (value >= 1024.0 && unit < units.lastIndex)
        return String.format(java.util.Locale.ROOT, "%.1f %s", value, units[unit])
    }
}
