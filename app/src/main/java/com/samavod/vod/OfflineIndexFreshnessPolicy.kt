package com.samavod.vod

/**
 * Describes the freshness of cached metadata without pretending that a local
 * snapshot is guaranteed to match the remote server.
 *
 * `isConnected` must describe the account being rendered. For accounts that
 * are not the currently connected account, callers should pass the last
 * observed connection state only when it is known; do not infer it globally.
 */
internal enum class OfflineIndexState {
    EMPTY,
    INDEXING,
    UP_TO_DATE,
    OUTDATED,
    SYNC_FAILED,
    OFFLINE
}

internal object OfflineIndexFreshnessPolicy {
    fun resolve(
        inventoryCount: Int,
        latestIndexedScanStatus: String?,
        hasSuccessfulIndexedScan: Boolean,
        isConnected: Boolean?
    ): OfflineIndexState {
        val count = inventoryCount.coerceAtLeast(0)
        val status = latestIndexedScanStatus?.trim().orEmpty()

        if (status.equals("Running", ignoreCase = true)) {
            return OfflineIndexState.INDEXING
        }
        if (isConnected == false && (count > 0 || hasSuccessfulIndexedScan)) {
            return OfflineIndexState.OFFLINE
        }

        return when {
            status.equals("Completed", ignoreCase = true) ->
                OfflineIndexState.UP_TO_DATE
            status.equals("Completed With Errors", ignoreCase = true) ->
                if (hasSuccessfulIndexedScan) OfflineIndexState.OUTDATED else OfflineIndexState.SYNC_FAILED
            status.equals("Failed", ignoreCase = true) ||
                status.equals("Cancelled", ignoreCase = true) ->
                if (hasSuccessfulIndexedScan) OfflineIndexState.OUTDATED else OfflineIndexState.SYNC_FAILED
            count == 0 && !hasSuccessfulIndexedScan ->
                OfflineIndexState.EMPTY
            else ->
                OfflineIndexState.OUTDATED
        }
    }
}
