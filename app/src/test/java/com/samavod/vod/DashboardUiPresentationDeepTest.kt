package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15, gap 58: deep edges of [DashboardUiPresentation] beyond the
 * 15 existing tests. The quirks first pinned here were fixed in the
 * gap 57/58 fix task; the tests below pin the corrected behaviour.
 */
class DashboardUiPresentationDeepTest {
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
        operations: DashboardUiOperations = DashboardUiOperations(
            runningCount = 1,
            waitingCount = 0,
            pausedCount = 0
        )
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

    private fun present(
        fixture: DashboardUiFixture,
        language: DashboardUiLanguage = DashboardUiLanguage.ENGLISH
    ) = DashboardUiPresentation.present(fixture, language)

    private fun metric(
        model: DashboardUiModel,
        id: DashboardUiMetricId
    ) = model.metrics.first { it.id == id }

    @Test
    fun metricOrderAndLabelsAreExactInBothLanguages() {
        val en = present(fixture())
        assertEquals(
            listOf(
                DashboardUiMetricId.SAVED_ACCOUNTS,
                DashboardUiMetricId.INDEXED_FILES,
                DashboardUiMetricId.INDEXED_FOLDERS,
                DashboardUiMetricId.INDEXED_FILE_SIZE,
                DashboardUiMetricId.ACTIVE_OPERATIONS,
                DashboardUiMetricId.DUPLICATE_GROUPS
            ),
            en.metrics.map { it.id }
        )
        assertEquals(
            listOf(
                "Saved accounts",
                "Indexed files",
                "Indexed folders",
                "Indexed file size",
                "Active operations",
                "Duplicate groups"
            ),
            en.metrics.map { it.label }
        )
        val ar = present(fixture(), DashboardUiLanguage.ARABIC)
        assertEquals(
            listOf(
                "الحسابات المحفوظة",
                "الملفات المفهرسة",
                "المجلدات المفهرسة",
                "حجم الملفات المفهرسة",
                "العمليات النشطة",
                "مجموعات المكررات"
            ),
            ar.metrics.map { it.label }
        )
    }

    @Test
    fun shortcutLabelsAndSymbolsAreExactInBothLanguages() {
        val en = present(fixture())
        assertEquals(
            listOf(
                "Browse files",
                "Scan library",
                "Compare accounts",
                "Duplicates",
                "Backup",
                "Operations"
            ),
            en.shortcuts.map { it.label }
        )
        assertEquals(
            listOf("▤", "⌕", "⇄", "⧉", "↥", "☰"),
            en.shortcuts.map { it.symbol }
        )
        val ar = present(fixture(), DashboardUiLanguage.ARABIC)
        assertEquals(
            listOf(
                "استعراض الملفات",
                "فحص المكتبة",
                "مقارنة الحسابات",
                "المكررات",
                "النسخ الاحتياطي",
                "العمليات"
            ),
            ar.shortcuts.map { it.label }
        )
        // Backup routes to its own destination, not SCAN, and
        // Operations has its own symbol instead of Compare's.
        assertEquals(
            DashboardUiDestination.BACKUP,
            en.shortcuts.first { it.label == "Backup" }.destination
        )
        assertFalse(
            en.shortcuts.first { it.label == "Compare accounts" }.symbol ==
                en.shortcuts.first { it.label == "Operations" }.symbol
        )
    }

    @Test
    fun indexedBytesFormatBoundariesAcrossUnits() {
        fun size(bytes: Long?) = metric(
            present(fixture(indexedBytes = bytes)),
            DashboardUiMetricId.INDEXED_FILE_SIZE
        ).value
        assertEquals("0 B", size(0L))
        assertEquals("1023 B", size(1023L))
        assertEquals("1.0 KB", size(1024L))
        assertEquals("1.5 KB", size(1536L))
        // Just under 1 MiB promotes to "1.0 MB" instead of rounding
        // to "1024.0 KB"; below the rounding threshold it stays KB.
        assertEquals("1023.9 KB", size(1048473L))
        assertEquals("1.0 MB", size(1048525L))
        assertEquals("1.0 MB", size(1024L * 1024L - 1L))
        assertEquals("1.0 MB", size(1024L * 1024L))
        assertEquals("1.0 GB", size(1024L * 1024L * 1024L))
        assertEquals("1.0 TB", size(1024L * 1024L * 1024L * 1024L))
        assertEquals(
            "1.0 PB",
            size(1024L * 1024L * 1024L * 1024L * 1024L)
        )
        assertEquals(
            "1.0 EB",
            size(1024L * 1024L * 1024L * 1024L * 1024L * 1024L)
        )
        assertEquals("8.0 EB", size(Long.MAX_VALUE))
        assertNull(size(-1L))
        assertNull(size(null))
    }

    @Test
    fun negativeMetricsAreUnavailableNotZero() {
        val model = present(
            fixture(
                savedAccountCount = -1,
                indexedFileCount = -2,
                indexedFolderCount = -3,
                duplicateGroupCount = -4
            )
        )
        assertNull(metric(model, DashboardUiMetricId.SAVED_ACCOUNTS).value)
        assertNull(metric(model, DashboardUiMetricId.INDEXED_FILES).value)
        assertNull(metric(model, DashboardUiMetricId.INDEXED_FOLDERS).value)
        assertNull(metric(model, DashboardUiMetricId.DUPLICATE_GROUPS).value)
        assertEquals("Saved accounts: Unavailable", model.accountSummary)
        assertEquals(
            "الحسابات المحفوظة: غير متاحة",
            present(
                fixture(savedAccountCount = -1),
                DashboardUiLanguage.ARABIC
            ).accountSummary
        )
    }

    @Test
    fun accountCountIsReconciledWithIds() {
        // A saved count that disagrees with the id list is reconciled
        // to the enumerated ids beside the active account.
        val inflated = present(
            fixture(savedAccountCount = 5, accountIds = listOf(7L))
        )
        assertEquals("Active account: Primary", inflated.accountSummary)
        assertEquals(
            "1",
            metric(inflated, DashboardUiMetricId.SAVED_ACCOUNTS).value
        )
        // Count 0 beside live ids no longer claims no saved accounts
        // while refresh connects the active one.
        val zeroWithIds = present(fixture(savedAccountCount = 0))
        assertEquals("Active account: Primary", zeroWithIds.accountSummary)
        assertEquals(
            "1",
            metric(zeroWithIds, DashboardUiMetricId.SAVED_ACCOUNTS).value
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(7L),
            zeroWithIds.refreshDecision
        )
        // Count present but no ids: the ids win, so no saved accounts
        // and no refresh target.
        val countOnly = present(
            fixture(
                savedAccountCount = 2,
                accountIds = emptyList(),
                activeAccountId = null,
                activeAccountName = null
            )
        )
        assertEquals(
            "No saved accounts. Add an OpenList account to get started.",
            countOnly.accountSummary
        )
        assertEquals(
            "0",
            metric(countOnly, DashboardUiMetricId.SAVED_ACCOUNTS).value
        )
        assertEquals(
            DashboardUiRefreshDecision.NoSavedAccount,
            countOnly.refreshDecision
        )
    }

    @Test
    fun activeAccountNamePaddingAndBlankHandling() {
        // Quirk pinned as-is: a padded name is shown with its padding.
        assertEquals(
            "Active account:  Primary ",
            present(fixture(activeAccountName = " Primary ")).accountSummary
        )
        // A blank name reads as no active account, but refresh still
        // targets the active id.
        val blank = present(fixture(activeAccountName = "   "))
        assertEquals("No active account", blank.accountSummary)
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(7L),
            blank.refreshDecision
        )
        assertEquals(
            "الحساب النشط: Primary",
            present(fixture(), DashboardUiLanguage.ARABIC).accountSummary
        )
        assertEquals(
            "لا يوجد حساب نشط",
            present(
                fixture(activeAccountId = null, activeAccountName = null),
                DashboardUiLanguage.ARABIC
            ).accountSummary
        )
        assertEquals(
            "لا توجد حسابات محفوظة. أضف حساب OpenList للبدء.",
            present(
                fixture(
                    savedAccountCount = 0,
                    accountIds = emptyList(),
                    activeAccountId = null,
                    activeAccountName = null
                ),
                DashboardUiLanguage.ARABIC
            ).accountSummary
        )
    }

    @Test
    fun duplicateAccountIdsKeepActiveThenFirst() {
        val dup = present(
            fixture(accountIds = listOf(7L, 7L, 3L), activeAccountId = 3L)
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(3L),
            dup.refreshDecision
        )
        val dupFirst = present(
            fixture(
                accountIds = listOf(7L, 7L),
                activeAccountId = null,
                activeAccountName = null
            )
        )
        assertEquals(
            DashboardUiRefreshDecision.ConnectAccount(7L),
            dupFirst.refreshDecision
        )
    }

    @Test
    fun failedAndCompletedCountsDoNotGateActiveOperations() {
        // Only running/waiting/paused gate the active count; unknown
        // or negative failed/completed counts are ignored entirely.
        val model = present(
            fixture(
                operations = DashboardUiOperations(
                    runningCount = 1,
                    waitingCount = 2,
                    pausedCount = 3,
                    failedCount = -9,
                    completedCount = null
                )
            )
        )
        assertEquals("Active operations: 6", model.operationsSummary)
        assertEquals(
            "العمليات النشطة: 6",
            present(
                fixture(
                    operations = DashboardUiOperations(
                        runningCount = 1,
                        waitingCount = 2,
                        pausedCount = 3
                    )
                ),
                DashboardUiLanguage.ARABIC
            ).operationsSummary
        )
    }

    @Test
    fun activeOperationsSumDoesNotOverflowInt() {
        val model = present(
            fixture(
                operations = DashboardUiOperations(
                    runningCount = Int.MAX_VALUE,
                    waitingCount = Int.MAX_VALUE,
                    pausedCount = Int.MAX_VALUE
                )
            )
        )
        assertEquals(
            "Active operations: ${3L * Int.MAX_VALUE}",
            model.operationsSummary
        )
        assertEquals(
            "${3L * Int.MAX_VALUE}",
            metric(model, DashboardUiMetricId.ACTIVE_OPERATIONS).value
        )
    }

    @Test
    fun refreshDecisionForEveryConnectionState() {
        for (connection in DashboardUiConnection.values()) {
            val model = present(fixture(connection = connection))
            if (connection == DashboardUiConnection.CONNECTING) {
                assertFalse(model.refreshEnabled)
                assertEquals(
                    DashboardUiRefreshDecision.DisabledWhileConnecting,
                    model.refreshDecision
                )
            } else {
                assertTrue(connection.name, model.refreshEnabled)
                assertEquals(
                    connection.name,
                    DashboardUiRefreshDecision.ConnectAccount(7L),
                    model.refreshDecision
                )
            }
        }
        // Connecting wins even with no saved account at all.
        val connectingNone = present(
            fixture(
                connection = DashboardUiConnection.CONNECTING,
                savedAccountCount = 0,
                accountIds = emptyList(),
                activeAccountId = null,
                activeAccountName = null
            )
        )
        assertEquals(
            DashboardUiRefreshDecision.DisabledWhileConnecting,
            connectingNone.refreshDecision
        )
    }

    @Test
    fun arabicIndexSummariesAreExact() {
        val expected = mapOf(
            DashboardUiIndex.INDEXING to "جارٍ فهرسة البيانات…",
            DashboardUiIndex.UP_TO_DATE to "الفهرس محدث"
        )
        for ((state, label) in expected) {
            assertEquals(
                label,
                present(
                    fixture(index = state),
                    DashboardUiLanguage.ARABIC
                ).indexSummary
            )
        }
    }

    @Test
    fun extremeMetricValuesAreShownVerbatim() {
        val model = present(
            fixture(
                savedAccountCount = Int.MAX_VALUE,
                indexedFileCount = Int.MAX_VALUE,
                indexedFolderCount = Int.MAX_VALUE,
                duplicateGroupCount = Int.MAX_VALUE
            )
        )
        // The saved-account count reconciles to the single enumerated
        // id; the other extreme metrics are shown verbatim.
        assertEquals(
            "1",
            metric(model, DashboardUiMetricId.SAVED_ACCOUNTS).value
        )
        assertEquals(
            "${Int.MAX_VALUE}",
            metric(model, DashboardUiMetricId.INDEXED_FILES).value
        )
        assertEquals(
            "${Int.MAX_VALUE}",
            metric(model, DashboardUiMetricId.INDEXED_FOLDERS).value
        )
        assertEquals(
            "${Int.MAX_VALUE}",
            metric(model, DashboardUiMetricId.DUPLICATE_GROUPS).value
        )
    }
}
