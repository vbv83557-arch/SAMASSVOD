package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUiPresentationTest {
    private fun fixture(
        connection: DashboardUiConnection = DashboardUiConnection.CONNECTED,
        savedAccountCount: Int? = 1,
        accountIds: List<Long> = listOf(7L),
        activeAccountId: Long? = 7L,
        activeAccountName: String? = "Primary",
        index: DashboardUiIndex = DashboardUiIndex.UP_TO_DATE,
        indexedFileCount: Int? = 12,
        indexedFolderCount: Int? = 3,
        indexedBytes: Long? = 1536L,
        duplicateGroupCount: Int? = 2,
        operations: DashboardUiOperations = DashboardUiOperations.Active(1)
    ) = DashboardUiFixture(
        connection = connection,
        savedAccountCount = savedAccountCount,
        accountIds = accountIds,
        activeAccountId = activeAccountId,
        activeAccountName = activeAccountName,
        index = index,
        indexedFileCount = indexedFileCount,
        indexedFolderCount = indexedFolderCount,
        indexedBytes = indexedBytes,
        duplicateGroupCount = duplicateGroupCount,
        operations = operations
    )

    @Test
    fun connectionStatesRemainDistinctInEnglishAndArabic() {
        val expectedEnglish = mapOf(
            DashboardUiConnection.CONNECTED to "CONNECTED",
            DashboardUiConnection.CONNECTING to "CONNECTING",
            DashboardUiConnection.OFFLINE to "OFFLINE",
            DashboardUiConnection.SESSION_EXPIRED to "SESSION EXPIRED",
            DashboardUiConnection.ERROR to "CONNECTION ERROR"
        )
        val expectedArabic = mapOf(
            DashboardUiConnection.CONNECTED to "متصل",
            DashboardUiConnection.CONNECTING to "جارٍ الاتصال",
            DashboardUiConnection.OFFLINE to "غير متصل",
            DashboardUiConnection.SESSION_EXPIRED to "انتهت الجلسة",
            DashboardUiConnection.ERROR to "تعذر الاتصال"
        )

        expectedEnglish.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(connection = state), DashboardUiLanguage.ENGLISH
            ).connectionLabel)
        }
        expectedArabic.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(connection = state), DashboardUiLanguage.ARABIC
            ).connectionLabel)
        }
    }

    @Test
    fun unavailableAccountCountIsNotPresentedAsZero() {
        val unavailable = DashboardUiPresentation.present(
            fixture(savedAccountCount = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        val zero = DashboardUiPresentation.present(
            fixture(savedAccountCount = 0, accountIds = emptyList(), activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )

        assertEquals("Saved accounts: Unavailable", unavailable.accountSummary)
        assertNull(unavailable.metrics.first { it.id == DashboardUiMetricId.SAVED_ACCOUNTS }.value)
        assertEquals("No saved accounts", zero.accountSummary)
        assertEquals("0", zero.metrics.first { it.id == DashboardUiMetricId.SAVED_ACCOUNTS }.value)
    }

    @Test
    fun activeAccountAndNoActiveAccountRemainDistinct() {
        val active = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val noActive = DashboardUiPresentation.present(
            fixture(activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        val staleActiveIdWithOldName = DashboardUiPresentation.present(
            fixture(
                accountIds = listOf(3L),
                activeAccountId = 99L,
                activeAccountName = "Removed account"
            ),
            DashboardUiLanguage.ENGLISH
        )

        assertEquals("Active account: Primary", active.accountSummary)
        assertEquals("No active account", noActive.accountSummary)
        assertEquals("No active account", staleActiveIdWithOldName.accountSummary)
    }

    @Test
    fun indexStatesArePresentedWithoutCollapsingFailuresIntoEmptyOrOffline() {
        val expected = mapOf(
            DashboardUiIndex.EMPTY to "No indexed data",
            DashboardUiIndex.INDEXING to "Indexing",
            DashboardUiIndex.UP_TO_DATE to "Index up to date",
            DashboardUiIndex.STALE to "Index is stale",
            DashboardUiIndex.FAILED to "Last indexing failed",
            DashboardUiIndex.OFFLINE to "Index unavailable offline"
        )
        expected.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(index = state), DashboardUiLanguage.ENGLISH
            ).indexSummary)
        }
    }

    @Test
    fun metricCardsExposeStableDestinationsAndSixShortcuts() {
        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val destinations = model.metrics.associate { it.id to it.destination }

        assertEquals(6, model.metrics.size)
        assertEquals(DashboardUiDestination.SOURCES, destinations[DashboardUiMetricId.SAVED_ACCOUNTS])
        assertEquals(DashboardUiDestination.FILE_MANAGER, destinations[DashboardUiMetricId.INDEXED_FILES])
        assertEquals(DashboardUiDestination.FILE_MANAGER, destinations[DashboardUiMetricId.INDEXED_FOLDERS])
        assertEquals(DashboardUiDestination.ANALYTICS, destinations[DashboardUiMetricId.INDEXED_FILE_SIZE])
        assertEquals(DashboardUiDestination.DUPLICATES, destinations[DashboardUiMetricId.DUPLICATE_GROUPS])
        assertEquals(DashboardUiDestination.OPERATIONS, destinations[DashboardUiMetricId.ACTIVE_OPERATIONS])
        assertEquals(6, model.shortcuts.size)
        assertEquals(
            listOf(
                DashboardUiDestination.FILE_MANAGER,
                DashboardUiDestination.SCAN,
                DashboardUiDestination.COMPARE,
                DashboardUiDestination.DUPLICATES,
                DashboardUiDestination.SCAN,
                DashboardUiDestination.OPERATIONS
            ),
            model.shortcuts.map { it.destination }
        )
    }

    @Test
    fun unavailableAndZeroMetricsStayDistinctAndStorageMeansIndexedBytes() {
        val model = DashboardUiPresentation.present(
            fixture(
                indexedFileCount = null,
                indexedFolderCount = 0,
                indexedBytes = 0L,
                duplicateGroupCount = -1,
                operations = DashboardUiOperations.None
            ),
            DashboardUiLanguage.ENGLISH
        )
        val values = model.metrics.associate { it.id to it.value }

        assertNull(values[DashboardUiMetricId.INDEXED_FILES])
        assertEquals("0", values[DashboardUiMetricId.INDEXED_FOLDERS])
        assertEquals("0 B", values[DashboardUiMetricId.INDEXED_FILE_SIZE])
        assertNull(values[DashboardUiMetricId.DUPLICATE_GROUPS])
        assertEquals("0", values[DashboardUiMetricId.ACTIVE_OPERATIONS])
        assertTrue(model.metrics.first { it.id == DashboardUiMetricId.INDEXED_FILE_SIZE }.label.contains("Indexed"))
        assertFalse(model.metrics.first { it.id == DashboardUiMetricId.INDEXED_FILE_SIZE }.label.contains("capacity", true))
    }

    @Test
    fun refreshIsDisabledWhileConnectingAndUsesActiveThenFirstSavedAccount() {
        val connecting = DashboardUiPresentation.present(
            fixture(connection = DashboardUiConnection.CONNECTING),
            DashboardUiLanguage.ENGLISH
        )
        assertFalse(connecting.refreshEnabled)
        assertTrue(connecting.refreshDecision is DashboardUiRefreshDecision.DisabledWhileConnecting)

        val active = DashboardUiPresentation.present(
            fixture(accountIds = listOf(3L, 7L), activeAccountId = 7L),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(7L),
            active.refreshDecision
        )

        val fallback = DashboardUiPresentation.present(
            fixture(accountIds = listOf(3L, 7L), activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(3L),
            fallback.refreshDecision
        )

        val staleActive = DashboardUiPresentation.present(
            fixture(accountIds = listOf(3L), activeAccountId = 99L, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(3L),
            staleActive.refreshDecision
        )

        val none = DashboardUiPresentation.present(
            fixture(accountIds = emptyList(), activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertTrue(none.refreshEnabled)
        assertTrue(none.refreshDecision is DashboardUiRefreshDecision.NoSavedAccount)
    }

    @Test
    fun operationSummaryPreservesActiveFailedCompletedAndEmptyStates() {
        val cases = listOf(
            DashboardUiOperations.None to "No recent operations",
            DashboardUiOperations.Active(2) to "Active operations: 2",
            DashboardUiOperations.Failed(1) to "Failed operations: 1",
            DashboardUiOperations.Completed(4) to "Completed operations: 4",
            DashboardUiOperations.Active(-1) to "Unavailable"
        )
        cases.forEach { (state, label) ->
            val model = DashboardUiPresentation.present(fixture(operations = state), DashboardUiLanguage.ENGLISH)
            assertEquals(label, model.operationsSummary)
            if (state !is DashboardUiOperations.Active) {
                assertEquals("0", model.metrics.first { it.id == DashboardUiMetricId.ACTIVE_OPERATIONS }.value)
            }
        }
    }

    @Test
    fun indexedBytesUseBinaryUnitsAndDoNotRepresentServerQuota() {
        val model = DashboardUiPresentation.present(
            fixture(indexedBytes = 1024L * 1024L),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(
            "1.0 MB",
            model.metrics.first { it.id == DashboardUiMetricId.INDEXED_FILE_SIZE }.value
        )
    }
}
