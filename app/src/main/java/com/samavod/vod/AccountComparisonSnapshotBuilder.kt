package com.samavod.vod

/**
 * Immutable, account-scoped values for the Prompt 11 comparison screen.
 * Null means the value is not known; it must never be rendered as zero.
 */
data class AccountComparisonInput(
    val accountId: String,
    val accountName: String,
    val baseUrl: String,
    val connectionStatus: String = "unknown",
    val authenticationStatus: String = "unknown",
    val inventory: List<FileItem>? = null,
    val lastSyncMillis: Long? = null,
    val indexStatus: String = "unknown",
    val operationCount: Int? = null
)

data class AccountComparisonRow(
    val accountId: String,
    val accountName: String,
    val baseUrl: String,
    val connectionStatus: String,
    val authenticationStatus: String,
    val fileCount: Int?,
    val folderCount: Int?,
    val totalBytes: Long?,
    val lastSyncMillis: Long?,
    val indexStatus: String,
    val operationCount: Int?
)

object AccountComparisonSnapshotBuilder {
    fun build(inputs: List<AccountComparisonInput>): List<AccountComparisonRow> =
        // accountId carries the account baseUrl, so spelling twins of one
        // account (case/default port/trailing slash) are one row, not two.
        inputs.distinctBy { AccountTokenKey.normalize(it.accountId) }.map { input ->
            // One pass over the inventory. Previously it was scanned three
            // times (file count, folder count, and a filtered copy summed
            // for bytes), which matters for accounts with large indexes.
            // A null inventory stays unknown (null), never zero.
            var fileCount: Int? = null
            var folderCount: Int? = null
            var totalBytes: Long? = null
            input.inventory?.let { inventory ->
                var files = 0
                var folders = 0
                var bytes = 0L
                for (item in inventory) {
                    if (item.isDirectory) {
                        folders++
                    } else {
                        files++
                        bytes += item.size.coerceAtLeast(0L)
                    }
                }
                fileCount = files
                folderCount = folders
                totalBytes = bytes
            }
            AccountComparisonRow(
                accountId = input.accountId,
                accountName = input.accountName,
                baseUrl = input.baseUrl,
                connectionStatus = input.connectionStatus,
                authenticationStatus = input.authenticationStatus,
                fileCount = fileCount,
                folderCount = folderCount,
                totalBytes = totalBytes,
                lastSyncMillis = input.lastSyncMillis?.takeIf { it > 0L },
                indexStatus = input.indexStatus,
                operationCount = input.operationCount?.coerceAtLeast(0)
            )
        }
}
