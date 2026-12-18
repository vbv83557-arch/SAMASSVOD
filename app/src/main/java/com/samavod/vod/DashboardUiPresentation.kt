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
    val dataState: DashboardUiDataState,
    val index: DashboardUiIndex,
    val indexedFileCount: Int?,
    val indexedFolderCount: Int?,
    val indexedBytes: Long?,
    /** Host-owned UI metric input; not part of the KH-013 DashboardData contract. */
    val duplicateGroupCount: Int?,
    val operations: DashboardUiOperations
)

internal enum class DashboardUiLanguage { ENGLISH, ARABIC }

internal enum class DashboardUiConnection {
    CONNECTED, CONNECTING, OFFLINE, SESSION_EXPIRED, ERROR
}

internal sealed class DashboardUiDataState {
    object Loading : DashboardUiDataState()
    object Success : DashboardUiDataState()
    object Empty : DashboardUiDataState()
    object Error : DashboardUiDataState()
    object PartialData : DashboardUiDataState()
}

internal enum class DashboardUiIndex {
    EMPTY, INDEXING, UP_TO_DATE, STALE, FAILED, OFFLINE
}

/** Counts remain independent; Active Operations is derived only when all three inputs are valid. */
internal data class DashboardUiOperations(
    val runningCount: Int?,
    val waitingCount: Int? = null,
    val pausedCount: Int? = null,
    val failedCount: Int? = null,
    val completedCount: Int? = null
)

internal enum class DashboardUiDestination {
    SOURCES, FILE_MANAGER, ANALYTICS, DUPLICATES, OPERATIONS, SCAN, COMPARE, BACKUP
}

internal enum class DashboardUiMetricId {
    SAVED_ACCOUNTS, INDEXED_FILES, INDEXED_FOLDERS, INDEXED_FILE_SIZE, ACTIVE_OPERATIONS, DUPLICATE_GROUPS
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
    val dataStateLabel: String,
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
            dataStateLabel = dataStateLabel(input.dataState, ar),
            accountSummary = accountSummary(input, ar),
            indexSummary = indexSummary(input.index, ar),
            operationsSummary = operationsSummary(activeOperationsCount(input.operations), ar),
            metrics = metrics(input, ar),
            shortcuts = shortcuts(ar),
            refreshEnabled = input.connection != DashboardUiConnection.CONNECTING,
            refreshDecision = refreshDecision
        )
    }

    private fun connectionLabel(state: DashboardUiConnection, ar: Boolean): String = when (state) {
        DashboardUiConnection.CONNECTED -> if (ar) "متصل" else "CONNECTED"
        DashboardUiConnection.CONNECTING -> if (ar) "جارٍ الاتصال…" else "CONNECTING…"
        DashboardUiConnection.OFFLINE -> if (ar) "غير متصل" else "OFFLINE"
        DashboardUiConnection.SESSION_EXPIRED -> if (ar) "انتهت الجلسة" else "SESSION EXPIRED"
        DashboardUiConnection.ERROR -> if (ar) "تعذر الاتصال" else "CONNECTION ERROR"
    }

    private fun dataStateLabel(state: DashboardUiDataState, ar: Boolean): String = when (state) {
        DashboardUiDataState.Loading -> if (ar) "جارٍ تحميل بيانات اللوحة…" else "Loading dashboard data…"
        DashboardUiDataState.Success -> if (ar) "تم تحميل بيانات اللوحة" else "Dashboard data loaded"
        DashboardUiDataState.Empty -> if (ar) "لا توجد بيانات للوحة" else "No dashboard data"
        DashboardUiDataState.Error -> if (ar) "تعذر تحميل بيانات اللوحة" else "Dashboard data unavailable"
        DashboardUiDataState.PartialData -> if (ar) "بعض بيانات اللوحة غير متاحة" else "Some dashboard data is unavailable"
    }

    /**
     * The enumerated account ids are ground truth for how many accounts
     * are saved: a host count that disagrees with the id list (including
     * zero beside live ids) is reconciled to the distinct ids, so the
     * summary and metric never contradict the refresh target. A null or
     * negative count stays unavailable rather than being invented.
     */
    private fun reconciledAccountCount(input: DashboardUiFixture): Int? =
        input.savedAccountCount?.takeIf { it >= 0 }?.let { input.accountIds.distinct().size }

    private fun accountSummary(input: DashboardUiFixture, ar: Boolean): String {
        val count = reconciledAccountCount(input)
            ?: return if (ar) "الحسابات المحفوظة: غير متاحة" else "Saved accounts: Unavailable"
        val active = input.activeAccountName
        val activeAccountIsSaved = input.activeAccountId != null &&
            input.activeAccountId in input.accountIds
        return when {
            count < 0 -> if (ar) "الحسابات المحفوظة: غير متاحة" else "Saved accounts: Unavailable"
            count == 0 -> if (ar) "لا توجد حسابات محفوظة. أضف حساب OpenList للبدء." else "No saved accounts. Add an OpenList account to get started."
            !activeAccountIsSaved || active.isNullOrBlank() ->
                if (ar) "لا يوجد حساب نشط" else "No active account"
            else -> if (ar) "الحساب النشط: $active" else "Active account: $active"
        }
    }

    private fun indexSummary(state: DashboardUiIndex, ar: Boolean): String = when (state) {
        DashboardUiIndex.EMPTY -> if (ar) "لم تتم فهرسة بيانات بعد. افحص مكتبتك لعرض بياناتها هنا." else "No indexed data yet. Scan your library to see its data here."
        DashboardUiIndex.INDEXING -> if (ar) "جارٍ فهرسة البيانات…" else "Indexing…"
        DashboardUiIndex.UP_TO_DATE -> if (ar) "الفهرس محدث" else "Index up to date"
        DashboardUiIndex.STALE -> if (ar) "الفهرس قديم — شغّل فحصًا لتحديثه" else "Index is stale — run a scan to refresh it"
        DashboardUiIndex.FAILED -> if (ar) "فشلت آخر فهرسة — حاول الفحص مجددًا" else "Last indexing failed — try scanning again"
        DashboardUiIndex.OFFLINE -> if (ar) "غير متصل — يعرض الفهرس المحفوظ" else "Offline — showing the saved index"
    }

    private fun activeOperationsCount(operations: DashboardUiOperations): Long? {
        val counts = listOf(operations.runningCount, operations.waitingCount, operations.pausedCount)
        if (counts.any { it == null || it < 0 }) return null
        return counts.sumOf { it!!.toLong() }
    }

    private fun operationsSummary(activeCount: Long?, ar: Boolean): String {
        val count = activeCount
            ?: return if (ar) "العمليات النشطة: غير متاحة" else "Active operations: Unavailable"
        return if (ar) "العمليات النشطة: $count" else "Active operations: $count"
    }

    private fun metrics(input: DashboardUiFixture, ar: Boolean): List<DashboardUiMetric> {
        val accountValue = reconciledAccountCount(input)?.toString()
        val fileValue = input.indexedFileCount?.takeIf { it >= 0 }?.toString()
        val folderValue = input.indexedFolderCount?.takeIf { it >= 0 }?.toString()
        val sizeValue = input.indexedBytes?.takeIf { it >= 0L }?.let(::formatIndexedBytes)
        val activeValue = activeOperationsCount(input.operations)?.toString()
        val duplicateValue = input.duplicateGroupCount?.takeIf { it >= 0 }?.toString()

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
                DashboardUiMetricId.ACTIVE_OPERATIONS,
                if (ar) "العمليات النشطة" else "Active operations",
                activeValue,
                DashboardUiDestination.OPERATIONS
            ),
            DashboardUiMetric(
                DashboardUiMetricId.DUPLICATE_GROUPS,
                if (ar) "مجموعات المكررات" else "Duplicate groups",
                duplicateValue,
                DashboardUiDestination.DUPLICATES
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
            if (ar) "المكررات" else "Duplicates",
            "⧉",
            DashboardUiDestination.DUPLICATES
        ),
        DashboardUiShortcut(
            if (ar) "النسخ الاحتياطي" else "Backup",
            "↥",
            DashboardUiDestination.BACKUP
        ),
        DashboardUiShortcut(
            if (ar) "العمليات" else "Operations",
            "☰",
            DashboardUiDestination.OPERATIONS
        )
    )

    // Shared once instead of allocating a fresh units array per render;
    // the format call is untouched, so the output is exactly as before.
    private val indexedByteUnits = arrayOf("KB", "MB", "GB", "TB", "PB", "EB")

    private fun formatIndexedBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        var value = bytes.toDouble()
        var unit = -1
        do {
            value /= 1024.0
            unit++
        } while (value >= 1024.0 && unit < indexedByteUnits.lastIndex)
        // A value that would round to "1024.0" of its unit promotes to
        // "1.0" of the next instead (just under 1 MiB is "1.0 MB").
        if (value >= 1023.95 && unit < indexedByteUnits.lastIndex) {
            value /= 1024.0
            unit++
        }
        return String.format(java.util.Locale.ROOT, "%.1f %s", value, indexedByteUnits[unit])
    }
}
