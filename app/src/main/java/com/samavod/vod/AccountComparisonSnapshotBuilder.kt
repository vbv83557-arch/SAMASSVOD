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
        inputs.distinctBy { it.accountId }.map { input ->
            val inventory = input.inventory
            AccountComparisonRow(
                accountId = input.accountId,
                accountName = input.accountName,
                baseUrl = input.baseUrl,
                connectionStatus = input.connectionStatus,
                authenticationStatus = input.authenticationStatus,
                fileCount = inventory?.count { !it.isDirectory },
                folderCount = inventory?.count { it.isDirectory },
                totalBytes = inventory?.filterNot { it.isDirectory }?.sumOf { it.size.coerceAtLeast(0L) },
                lastSyncMillis = input.lastSyncMillis?.takeIf { it > 0L },
                indexStatus = input.indexStatus,
                operationCount = input.operationCount?.coerceAtLeast(0)
            )
        }
}
