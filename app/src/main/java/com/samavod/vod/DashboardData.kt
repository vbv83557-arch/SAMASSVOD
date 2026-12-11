package com.samavod.vod

/** Immutable, UI-neutral dashboard data assembled from already persisted/application-owned values. */
internal data class DashboardData(
    val account: DashboardAccountState,
    val savedAccountCount: Int,
    val savedAccountIds: List<Long>,
    val session: DashboardSessionState,
    val index: DashboardIndexState,
    val files: DashboardFilesState,
    val operations: DashboardOperationsState,
    val storage: DashboardStorageState
)

internal sealed class DashboardAccountState {
    data object NoAccounts : DashboardAccountState()
    data object NoActiveAccount : DashboardAccountState()
    data class Active(val id: Long, val baseUrl: String, val name: String) : DashboardAccountState()
}

internal enum class DashboardSessionState {
    CONNECTED,
    CONNECTING,
    OFFLINE,
    SESSION_EXPIRED,
    ERROR
}

internal sealed class DashboardIndexState {
    data object Empty : DashboardIndexState()
    data object Indexing : DashboardIndexState()
    data object UpToDate : DashboardIndexState()
    data object Stale : DashboardIndexState()
    data object Failed : DashboardIndexState()
    data object Offline : DashboardIndexState()
}

internal sealed class DashboardFilesState {
    data object Empty : DashboardFilesState()
    data object Unavailable : DashboardFilesState()
    data class Ready(val fileCount: Int, val folderCount: Int, val indexedBytes: Long) : DashboardFilesState()
}

/** Counts mirror the OperationsCenter summary and preserve mixed operation statuses. */
internal data class DashboardOperationsState(
    val runningCount: Int,
    val waitingCount: Int,
    val pausedCount: Int,
    val failedCount: Int,
    val completedCount: Int
)

internal sealed class DashboardStorageState {
    data object Unavailable : DashboardStorageState()
    data object NoIndexedStorage : DashboardStorageState()
    data class IndexedStorage(val indexedBytes: Long) : DashboardStorageState()
}

internal data class DashboardAccountInput(
    val id: Long,
    val baseUrl: String,
    val name: String,
    val active: Boolean
)

internal data class DashboardIndexInput(
    val hasSuccessfulIndex: Boolean,
    val lastIndexedAtMillis: Long?,
    val indexing: Boolean = false,
    val failed: Boolean = false,
    val offline: Boolean = false
)

internal data class DashboardFilesInput(
    val fileCount: Int?,
    val folderCount: Int?,
    val indexedBytes: Long?
)

internal data class DashboardOperationInput(val status: String)

internal object DashboardDataBuilder {
    fun build(
        accounts: List<DashboardAccountInput>,
        session: DashboardSessionState,
        index: DashboardIndexInput,
        files: DashboardFilesInput,
        operations: List<DashboardOperationInput>,
        nowMillis: Long,
        staleAfterMillis: Long
    ): DashboardData = DashboardData(
        account = accountState(accounts),
        savedAccountCount = accounts.size,
        savedAccountIds = accounts.map { it.id }.toList(),
        session = session,
        index = indexState(index, nowMillis, staleAfterMillis),
        files = filesState(files),
        operations = operationsState(operations),
        storage = storageState(files)
    )

    private fun accountState(accounts: List<DashboardAccountInput>): DashboardAccountState {
        if (accounts.isEmpty()) return DashboardAccountState.NoAccounts
        val active = accounts.firstOrNull { it.active } ?: return DashboardAccountState.NoActiveAccount
        return DashboardAccountState.Active(active.id, active.baseUrl, active.name)
    }

    private fun indexState(input: DashboardIndexInput, nowMillis: Long, staleAfterMillis: Long): DashboardIndexState = when {
        input.offline -> DashboardIndexState.Offline
        input.indexing -> DashboardIndexState.Indexing
        input.failed -> DashboardIndexState.Failed
        !input.hasSuccessfulIndex || input.lastIndexedAtMillis == null -> DashboardIndexState.Empty
        else -> {
            val age = (nowMillis - input.lastIndexedAtMillis).coerceAtLeast(0L)
            if (age > staleAfterMillis) DashboardIndexState.Stale else DashboardIndexState.UpToDate
        }
    }

    private fun filesState(input: DashboardFilesInput): DashboardFilesState {
        val count = input.fileCount ?: return DashboardFilesState.Unavailable
        val folders = input.folderCount ?: return DashboardFilesState.Unavailable
        val bytes = input.indexedBytes ?: return DashboardFilesState.Unavailable
        if (count < 0 || folders < 0 || bytes < 0) return DashboardFilesState.Unavailable
        if (count == 0 && folders == 0 && bytes == 0L) return DashboardFilesState.Empty
        return DashboardFilesState.Ready(count, folders, bytes)
    }

    private fun storageState(input: DashboardFilesInput): DashboardStorageState {
        val bytes = input.indexedBytes ?: return DashboardStorageState.Unavailable
        if (bytes < 0L) return DashboardStorageState.Unavailable
        return if (bytes > 0L) DashboardStorageState.IndexedStorage(bytes)
        else DashboardStorageState.NoIndexedStorage
    }

    private fun operationsState(operations: List<DashboardOperationInput>): DashboardOperationsState {
        return DashboardOperationsState(
            runningCount = operations.count { it.status == "Running" },
            waitingCount = operations.count { it.status == "Waiting" },
            pausedCount = operations.count { it.status == "Paused" },
            failedCount = operations.count { it.status == "Failed" },
            completedCount = operations.count { it.status == "Completed" || it.status == "Retried" }
        )
    }
}
