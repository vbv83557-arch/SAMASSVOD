package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class DashboardDataSinglePassTest {
    private fun build(
        accounts: List<DashboardAccountInput> = emptyList(),
        operations: List<DashboardOperationInput> = emptyList()
    ): DashboardData = DashboardDataBuilder.build(
        accounts = accounts,
        session = DashboardSessionState.CONNECTED,
        index = DashboardIndexInput(hasSuccessfulIndex = true, lastIndexedAtMillis = 1_000L),
        files = DashboardFilesInput(1, 1, 10L),
        operations = operations,
        nowMillis = 1_000L,
        staleAfterMillis = 1_000L
    )

    @Test
    fun firstActiveAccountWinsAndIdsKeepOrder() {
        val data = build(
            accounts = listOf(
                DashboardAccountInput(7L, "https://one", "One", active = false),
                DashboardAccountInput(11L, "https://two", "Two", active = true),
                DashboardAccountInput(13L, "https://three", "Three", active = true)
            )
        )
        assertEquals(listOf(7L, 11L, 13L), data.savedAccountIds)
        assertEquals(3, data.savedAccountCount)
        assertEquals(DashboardAccountState.Active(11L, "https://two", "Two"), data.account)
        assertEquals(DashboardAccountState.NoAccounts, build().account)
        assertEquals(
            DashboardAccountState.NoActiveAccount,
            build(accounts = listOf(DashboardAccountInput(7L, "https://one", "One", active = false))).account
        )
    }

    @Test
    fun operationCountsMatchFiveScanReference() {
        val statuses = listOf("Running", "Waiting", "Paused", "Failed", "Completed", "Retried", "Cancelled", "running", "")
        val random = Random(24)
        repeat(200) {
            val operations = List(random.nextInt(0, 60)) {
                DashboardOperationInput(statuses[random.nextInt(statuses.size)])
            }
            val expected = DashboardOperationsState(
                runningCount = operations.count { it.status == "Running" },
                waitingCount = operations.count { it.status == "Waiting" },
                pausedCount = operations.count { it.status == "Paused" },
                failedCount = operations.count { it.status == "Failed" },
                completedCount = operations.count { it.status == "Completed" || it.status == "Retried" }
            )
            assertEquals(expected, build(operations = operations).operations)
        }
    }
}
