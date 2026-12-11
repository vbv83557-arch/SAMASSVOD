package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardDataTest {
    private val now = 1_000_000L
    private val staleAfter = 7 * 24 * 60 * 60 * 1000L

    @Test fun separatesNoAccountsFromAccountsWithoutActiveAccount() {
        val noAccounts = build(accounts = emptyList())
        assertEquals(DashboardAccountState.NoAccounts, noAccounts.account)

        val noActive = build(accounts = listOf(account(active = false)))
        assertEquals(DashboardAccountState.NoActiveAccount, noActive.account)
    }

    @Test fun exposesOnlyTheDeclaredActiveAccount() {
        val data = build(accounts = listOf(account(id = 7L, active = true)))
        assertEquals(DashboardAccountState.Active(7L, "https://one", "Account 7"), data.account)
    }

    @Test fun exposesSavedAccountCountAndIdsFromTheSameInputList() {
        val empty = build(accounts = emptyList())
        assertEquals(0, empty.savedAccountCount)
        assertEquals(emptyList<Long>(), empty.savedAccountIds)

        val one = build(accounts = listOf(account(id = 7L, active = true)))
        assertEquals(1, one.savedAccountCount)
        assertEquals(listOf(7L), one.savedAccountIds)
        assertEquals(DashboardAccountState.Active(7L, "https://one", "Account 7"), one.account)

        val many = build(
            accounts = listOf(
                account(id = 7L, active = false),
                account(id = 11L, active = true),
                account(id = 13L, active = false)
            )
        )
        assertEquals(3, many.savedAccountCount)
        assertEquals(listOf(7L, 11L, 13L), many.savedAccountIds)
        assertEquals(DashboardAccountState.Active(11L, "https://one", "Account 11"), many.account)
    }

    @Test fun tempOnlyOrMissingSuccessfulIndexIsEmpty() {
        val data = build(index = DashboardIndexInput(hasSuccessfulIndex = false, lastIndexedAtMillis = now))
        assertEquals(DashboardIndexState.Empty, data.index)
    }

    @Test fun indexStatesRespectOfflineIndexingFailureAndFreshness() {
        assertEquals(
            DashboardIndexState.Offline,
            build(index = DashboardIndexInput(true, now, offline = true)).index
        )
        assertEquals(
            DashboardIndexState.Indexing,
            build(index = DashboardIndexInput(true, now, indexing = true)).index
        )
        assertEquals(
            DashboardIndexState.Failed,
            build(index = DashboardIndexInput(true, now, failed = true)).index
        )
        assertEquals(
            DashboardIndexState.UpToDate,
            build(index = DashboardIndexInput(true, now - staleAfter)).index
        )
        assertEquals(
            DashboardIndexState.Stale,
            build(index = DashboardIndexInput(true, now - staleAfter - 1L)).index
        )
    }

    @Test fun invalidOrMissingFileMetricsAreUnavailableAndNeverInvented() {
        val missing = build(files = DashboardFilesInput(0, 0, null))
        assertEquals(DashboardFilesState.Unavailable, missing.files)
        assertEquals(DashboardStorageState.Unavailable, missing.storage)

        val invalid = build(files = DashboardFilesInput(-1, 2, 3L))
        assertEquals(DashboardFilesState.Unavailable, invalid.files)

        val negativeStorage = build(files = DashboardFilesInput(1, 1, -1L))
        assertEquals(DashboardStorageState.Unavailable, negativeStorage.storage)
    }

    @Test fun zeroMetricsAreEmptyAndPositiveMetricsAreIndexed() {
        val empty = build(files = DashboardFilesInput(0, 0, 0L))
        assertEquals(DashboardFilesState.Empty, empty.files)
        assertEquals(DashboardStorageState.NoIndexedStorage, empty.storage)

        val ready = build(files = DashboardFilesInput(2, 1, 4096L))
        assertEquals(DashboardFilesState.Ready(2, 1, 4096L), ready.files)
        assertEquals(DashboardStorageState.IndexedStorage(4096L), ready.storage)
    }

    @Test fun operationSummaryMapsEachOperationsCenterStatus() {
        assertEquals(
            DashboardOperationsState(1, 0, 0, 0, 0),
            build(operations = listOf(DashboardOperationInput("Running"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 1, 0, 0, 0),
            build(operations = listOf(DashboardOperationInput("Waiting"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 0, 1, 0, 0),
            build(operations = listOf(DashboardOperationInput("Paused"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 0, 0, 0, 1),
            build(operations = listOf(DashboardOperationInput("Retried"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 0, 0, 1, 0),
            build(operations = listOf(DashboardOperationInput("Failed"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 0, 0, 0, 1),
            build(operations = listOf(DashboardOperationInput("Completed"))).operations
        )
        assertEquals(
            DashboardOperationsState(0, 0, 0, 0, 0),
            build(operations = listOf(DashboardOperationInput("Cancelled"))).operations
        )
    }

    @Test fun operationSummaryPreservesMixedCountsWithoutCollapsingStatuses() {
        val data = build(
            operations = listOf(
                DashboardOperationInput("Running"),
                DashboardOperationInput("Waiting"),
                DashboardOperationInput("Paused"),
                DashboardOperationInput("Retried"),
                DashboardOperationInput("Cancelled"),
                DashboardOperationInput("Failed"),
                DashboardOperationInput("Completed")
            )
        )
        assertEquals(DashboardOperationsState(1, 1, 1, 1, 2), data.operations)
    }

    @Test fun allDashboardStatesRemainConstructibleWithoutUiOrNetwork() {
        val data = build(session = DashboardSessionState.OFFLINE)
        assertTrue(data.session == DashboardSessionState.OFFLINE)
    }

    private fun build(
        accounts: List<DashboardAccountInput> = listOf(account(active = true)),
        session: DashboardSessionState = DashboardSessionState.CONNECTED,
        index: DashboardIndexInput = DashboardIndexInput(true, now),
        files: DashboardFilesInput = DashboardFilesInput(1, 1, 1L),
        operations: List<DashboardOperationInput> = emptyList()
    ) = DashboardDataBuilder.build(
        accounts = accounts,
        session = session,
        index = index,
        files = files,
        operations = operations,
        nowMillis = now,
        staleAfterMillis = staleAfter
    )

    private fun account(id: Long = 1L, active: Boolean) = DashboardAccountInput(
        id = id,
        baseUrl = "https://one",
        name = "Account $id",
        active = active
    )
}
