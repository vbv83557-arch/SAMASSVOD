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
        dataState: DashboardUiDataState = DashboardUiDataState.Success,
        index: DashboardUiIndex = DashboardUiIndex.UP_TO_DATE,
        indexedFileCount: Int? = 12,
        indexedFolderCount: Int? = 3,
        indexedBytes: Long? = 1536L,
        duplicateGroupCount: Int? = 4,
        operations: DashboardUiOperations = DashboardUiOperations(runningCount = 1)
    ) = DashboardUiFixture(
        connection = connection,
        savedAccountCount = savedAccountCount,
        accountIds = accountIds,
        activeAccountId = activeAccountId,
        activeAccountName = activeAccountName,
        dataState = dataState,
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
            DashboardUiConnection.CONNECTING to "CONNECTING…",
            DashboardUiConnection.OFFLINE to "OFFLINE",
            DashboardUiConnection.SESSION_EXPIRED to "SESSION EXPIRED",
            DashboardUiConnection.ERROR to "CONNECTION ERROR"
        )
        val expectedArabic = mapOf(
            DashboardUiConnection.CONNECTED to "متصل",
            DashboardUiConnection.CONNECTING to "جارٍ الاتصال…",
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
    fun inProgressLabelsEndWithEllipsisInBothLanguages() {
        // Loading/waiting labels share the ellipsis used by Tr "loading"
        // and the file manager, so an in-progress state reads as ongoing
        // rather than finished in either language.
        listOf(DashboardUiLanguage.ENGLISH, DashboardUiLanguage.ARABIC).forEach { language ->
            val model = DashboardUiPresentation.present(
                fixture(
                    connection = DashboardUiConnection.CONNECTING,
                    dataState = DashboardUiDataState.Loading,
                    index = DashboardUiIndex.INDEXING
                ),
                language
            )
            assertTrue(model.connectionLabel.endsWith("…"))
            assertTrue(model.dataStateLabel.endsWith("…"))
            assertTrue(model.indexSummary.endsWith("…"))
        }
    }

    @Test
    fun dataLoadingSuccessEmptyErrorAndPartialStatesAreExplicit() {
        val expectedEnglish = mapOf(
            DashboardUiDataState.Loading to "Loading dashboard data…",
            DashboardUiDataState.Success to "Dashboard data loaded",
            DashboardUiDataState.Empty to "No dashboard data",
            DashboardUiDataState.Error to "Dashboard data unavailable",
            DashboardUiDataState.PartialData to "Some dashboard data is unavailable"
        )
        val expectedArabic = mapOf(
            DashboardUiDataState.Loading to "جارٍ تحميل بيانات اللوحة…",
            DashboardUiDataState.Success to "تم تحميل بيانات اللوحة",
            DashboardUiDataState.Empty to "لا توجد بيانات للوحة",
            DashboardUiDataState.Error to "تعذر تحميل بيانات اللوحة",
            DashboardUiDataState.PartialData to "بعض بيانات اللوحة غير متاحة"
        )

        expectedEnglish.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(dataState = state), DashboardUiLanguage.ENGLISH
            ).dataStateLabel)
        }
        expectedArabic.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(dataState = state), DashboardUiLanguage.ARABIC
            ).dataStateLabel)
        }
    }

    @Test
    fun offlineAndSessionExpiredRemainConnectionStatesNotDataStateAliases() {
        val offline = DashboardUiPresentation.present(
            fixture(connection = DashboardUiConnection.OFFLINE, dataState = DashboardUiDataState.PartialData),
            DashboardUiLanguage.ENGLISH
        )
        val expired = DashboardUiPresentation.present(
            fixture(connection = DashboardUiConnection.SESSION_EXPIRED, dataState = DashboardUiDataState.Error),
            DashboardUiLanguage.ENGLISH
        )

        assertEquals("OFFLINE", offline.connectionLabel)
        assertEquals("Some dashboard data is unavailable", offline.dataStateLabel)
        assertEquals("SESSION EXPIRED", expired.connectionLabel)
        assertEquals("Dashboard data unavailable", expired.dataStateLabel)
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
        assertEquals(
            "الحسابات المحفوظة: غير متاحة",
            DashboardUiPresentation.present(
                fixture(savedAccountCount = null, activeAccountName = null),
                DashboardUiLanguage.ARABIC
            ).accountSummary
        )
        assertEquals(
            "لم تتم فهرسة بيانات بعد. افحص مكتبتك لعرض بياناتها هنا.",
            DashboardUiPresentation.present(
                fixture(index = DashboardUiIndex.EMPTY), DashboardUiLanguage.ARABIC
            ).indexSummary
        )
        assertNull(unavailable.metrics.first { it.id == DashboardUiMetricId.SAVED_ACCOUNTS }.value)
        assertEquals("No saved accounts. Add an OpenList account to get started.", zero.accountSummary)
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
            DashboardUiIndex.EMPTY to "No indexed data yet. Scan your library to see its data here.",
            DashboardUiIndex.INDEXING to "Indexing…",
            DashboardUiIndex.UP_TO_DATE to "Index up to date",
            DashboardUiIndex.STALE to "Index is stale — run a scan to refresh it",
            DashboardUiIndex.FAILED to "Last indexing failed — try scanning again",
            DashboardUiIndex.OFFLINE to "Offline — showing the saved index"
        )
        expected.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(index = state), DashboardUiLanguage.ENGLISH
            ).indexSummary)
        }
    }

    @Test
    fun arabicIndexStatesNameNextStepAndOfflineShowsSavedIndex() {
        val expected = mapOf(
            DashboardUiIndex.EMPTY to "لم تتم فهرسة بيانات بعد. افحص مكتبتك لعرض بياناتها هنا.",
            DashboardUiIndex.STALE to "الفهرس قديم — شغّل فحصًا لتحديثه",
            DashboardUiIndex.FAILED to "فشلت آخر فهرسة — حاول الفحص مجددًا",
            DashboardUiIndex.OFFLINE to "غير متصل — يعرض الفهرس المحفوظ"
        )
        expected.forEach { (state, label) ->
            assertEquals(label, DashboardUiPresentation.present(
                fixture(index = state), DashboardUiLanguage.ARABIC
            ).indexSummary)
        }
    }

    @Test
    fun metricCardsExposeSixStableDestinationsAndSixShortcuts() {
        val model = DashboardUiPresentation.present(fixture(), DashboardUiLanguage.ENGLISH)
        val destinations = model.metrics.associate { it.id to it.destination }

        assertEquals(6, model.metrics.size)
        assertEquals(DashboardUiDestination.SOURCES, destinations[DashboardUiMetricId.SAVED_ACCOUNTS])
        assertEquals(DashboardUiDestination.FILE_MANAGER, destinations[DashboardUiMetricId.INDEXED_FILES])
        assertEquals(DashboardUiDestination.FILE_MANAGER, destinations[DashboardUiMetricId.INDEXED_FOLDERS])
        assertEquals(DashboardUiDestination.ANALYTICS, destinations[DashboardUiMetricId.INDEXED_FILE_SIZE])
        assertEquals(DashboardUiDestination.OPERATIONS, destinations[DashboardUiMetricId.ACTIVE_OPERATIONS])
        assertEquals(DashboardUiDestination.DUPLICATES, destinations[DashboardUiMetricId.DUPLICATE_GROUPS])
        assertEquals(6, model.shortcuts.size)
        assertEquals(
            listOf(
                DashboardUiDestination.FILE_MANAGER,
                DashboardUiDestination.SCAN,
                DashboardUiDestination.COMPARE,
                DashboardUiDestination.DUPLICATES,
                DashboardUiDestination.BACKUP,
                DashboardUiDestination.OPERATIONS
            ),
            model.shortcuts.map { it.destination }
        )
        assertTrue(model.metrics.any { it.id == DashboardUiMetricId.DUPLICATE_GROUPS })
    }

    @Test
    fun unavailableAndZeroMetricsStayDistinctAndStorageMeansIndexedBytes() {
        val model = DashboardUiPresentation.present(
            fixture(
                indexedFileCount = null,
                indexedFolderCount = 0,
                indexedBytes = 0L,
                operations = DashboardUiOperations(runningCount = 0, waitingCount = 0, pausedCount = 0)
            ),
            DashboardUiLanguage.ENGLISH
        )
        val values = model.metrics.associate { it.id to it.value }

        assertNull(values[DashboardUiMetricId.INDEXED_FILES])
        assertEquals("0", values[DashboardUiMetricId.INDEXED_FOLDERS])
        assertEquals("0 B", values[DashboardUiMetricId.INDEXED_FILE_SIZE])
        assertEquals("0", values[DashboardUiMetricId.ACTIVE_OPERATIONS])
        assertTrue(model.metrics.first { it.id == DashboardUiMetricId.INDEXED_FILE_SIZE }.label.contains("Indexed"))
        assertFalse(model.metrics.first { it.id == DashboardUiMetricId.INDEXED_FILE_SIZE }.label.contains("capacity", true))
    }

    @Test
    fun activeOperationsAggregatesRunningWaitingAndPaused() {
        val model = DashboardUiPresentation.present(
            fixture(
                operations = DashboardUiOperations(
                    runningCount = 2,
                    waitingCount = 5,
                    pausedCount = 3,
                    failedCount = 4,
                    completedCount = 8
                )
            ),
            DashboardUiLanguage.ENGLISH
        )

        assertEquals("Active operations: 10", model.operationsSummary)
        assertEquals("10", model.metrics.first { it.id == DashboardUiMetricId.ACTIVE_OPERATIONS }.value)
        assertEquals(5, fixture(operations = DashboardUiOperations(
            runningCount = 2, waitingCount = 5, pausedCount = 3
        )).operations.waitingCount)
        assertEquals(3, fixture(operations = DashboardUiOperations(
            runningCount = 2, waitingCount = 5, pausedCount = 3
        )).operations.pausedCount)
    }

    @Test
    fun activeOperationsIsUnavailableWhenAnyCountIsUnknownOrNegative() {
        val models = listOf(
            DashboardUiPresentation.present(
                fixture(operations = DashboardUiOperations(runningCount = null, waitingCount = 2, pausedCount = 1)),
                DashboardUiLanguage.ENGLISH
            ),
            DashboardUiPresentation.present(
                fixture(operations = DashboardUiOperations(runningCount = 2, waitingCount = null, pausedCount = 1)),
                DashboardUiLanguage.ENGLISH
            ),
            DashboardUiPresentation.present(
                fixture(operations = DashboardUiOperations(runningCount = 2, waitingCount = 1, pausedCount = -1)),
                DashboardUiLanguage.ENGLISH
            )
        )
        models.forEach { model ->
            assertEquals("Active operations: Unavailable", model.operationsSummary)
            assertNull(model.metrics.first { it.id == DashboardUiMetricId.ACTIVE_OPERATIONS }.value)
        }
        assertEquals(
            "العمليات النشطة: غير متاحة",
            DashboardUiPresentation.present(
                fixture(operations = DashboardUiOperations(runningCount = null)),
                DashboardUiLanguage.ARABIC
            ).operationsSummary
        )
    }

    @Test
    fun duplicateGroupsMetricPreservesKnownZeroAndUnavailable() {
        val known = DashboardUiPresentation.present(fixture(duplicateGroupCount = 6), DashboardUiLanguage.ENGLISH)
        val zero = DashboardUiPresentation.present(fixture(duplicateGroupCount = 0), DashboardUiLanguage.ENGLISH)
        val unavailable = DashboardUiPresentation.present(fixture(duplicateGroupCount = null), DashboardUiLanguage.ENGLISH)

        assertEquals("6", known.metrics.first { it.id == DashboardUiMetricId.DUPLICATE_GROUPS }.value)
        assertEquals("0", zero.metrics.first { it.id == DashboardUiMetricId.DUPLICATE_GROUPS }.value)
        assertNull(unavailable.metrics.first { it.id == DashboardUiMetricId.DUPLICATE_GROUPS }.value)
        assertEquals(DashboardUiDestination.DUPLICATES,
            known.metrics.first { it.id == DashboardUiMetricId.DUPLICATE_GROUPS }.destination)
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
        assertEquals(DashboardUiRefreshDecision.ConnectAccount(7L), active.refreshDecision)

        val fallback = DashboardUiPresentation.present(
            fixture(accountIds = listOf(3L, 7L), activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(DashboardUiRefreshDecision.ConnectAccount(3L), fallback.refreshDecision)

        val staleActive = DashboardUiPresentation.present(
            fixture(accountIds = listOf(3L), activeAccountId = 99L, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertEquals(DashboardUiRefreshDecision.ConnectAccount(3L), staleActive.refreshDecision)

        val none = DashboardUiPresentation.present(
            fixture(accountIds = emptyList(), activeAccountId = null, activeAccountName = null),
            DashboardUiLanguage.ENGLISH
        )
        assertTrue(none.refreshEnabled)
        assertTrue(none.refreshDecision is DashboardUiRefreshDecision.NoSavedAccount)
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
