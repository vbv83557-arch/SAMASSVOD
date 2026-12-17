package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalScanResultPresenterTest {
    @Test
    fun successRemainsDistinctInArabicAndEnglish() {
        val result = LocalScanResult(count = 12, staleEntriesRemoved = 3)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.SUCCESS, arabic.state)
        assertEquals("اكتمل الفحص بنجاح: 12 ملفًا، وحُذفت 3 سجلات قديمة", arabic.message)
        assertEquals(LocalScanUiState.SUCCESS, english.state)
        assertEquals(
            "Scan completed successfully: 12 files; removed 3 stale entries",
            english.message
        )
    }

    @Test
    fun successWithoutStaleEntriesSaysSoExplicitly() {
        val result = LocalScanResult(count = 5, staleEntriesRemoved = 0)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals("اكتمل الفحص بنجاح: 5 ملفات، ولا سجلات قديمة لحذفها", arabic.message)
        assertEquals(
            "Scan completed successfully: 5 files; no stale entries to remove",
            english.message
        )
    }

    @Test
    fun partialReadFailureIsNotReportedAsFullSuccess() {
        val result = LocalScanResult(count = 12, unreadableCount = 2)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.PARTIAL, arabic.state)
        assertTrue(arabic.message.contains("جزئيًا"))
        assertTrue(arabic.message.contains("ملفان"))
        assertEquals(LocalScanUiState.PARTIAL, english.state)
        assertTrue(english.message.contains("partially complete"))
        assertTrue(english.message.contains("2"))
    }

    @Test
    fun traversalErrorRemainsErrorAndAlsoReportsUnreadableCount() {
        val result = LocalScanResult(count = 4, error = "Provider failed", unreadableCount = 2)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.ERROR, arabic.state)
        assertTrue(arabic.message.contains("فشل الفحص"))
        assertTrue(arabic.message.contains("ملفان"))
        assertEquals(LocalScanUiState.ERROR, english.state)
        assertTrue(english.message.contains("Scan failed"))
        assertTrue(english.message.contains("2 files"))
    }

    @Test
    fun combinedCancellationTraversalErrorAndUnreadableContentRemainsErrorInBothLanguages() {
        val result = LocalScanResult(
            count = 4,
            cancelled = true,
            error = "Provider failed",
            unreadableCount = 2
        )

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.ERROR, arabic.state)
        assertTrue(arabic.message.contains("فشل الفحص"))
        assertTrue(arabic.message.contains("ملفان"))
        assertTrue(!arabic.message.contains("Provider failed"))
        assertTrue(arabic.message.contains("تعذر إكمال عملية الملف"))
        assertEquals(LocalScanUiState.ERROR, english.state)
        assertTrue(english.message.contains("Scan failed"))
        assertTrue(english.message.contains("2 files"))
        assertTrue(!english.message.contains("Provider failed"))
        assertTrue(english.message.contains("file operation failed"))
    }

    @Test
    fun arabicCountedNounFormsFollowTheCount() {
        fun success(count: Int, stale: Int) = LocalScanResultPresenter.present(
            LocalScanResult(count = count, staleEntriesRemoved = stale), arabic = true
        ).message

        assertEquals("اكتمل الفحص بنجاح: ملف واحد، ولا سجلات قديمة لحذفها", success(1, 0))
        assertEquals("اكتمل الفحص بنجاح: ملفان، وحُذف سجل قديم واحد", success(2, 1))
        assertEquals("اكتمل الفحص بنجاح: 5 ملفات، وحُذفت 3 سجلات قديمة", success(5, 3))
        assertEquals("اكتمل الفحص بنجاح: 12 ملفًا، وحُذف 15 سجلًا قديمًا", success(12, 15))
    }

    @Test
    fun cancellationRemainsDistinctFromSuccessAndPartial() {
        val result = LocalScanResult(count = 4, cancelled = true, unreadableCount = 1)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.CANCELLED, arabic.state)
        assertTrue(arabic.message.contains("إلغاء"))
        assertEquals(LocalScanUiState.CANCELLED, english.state)
        assertTrue(english.message.contains("cancelled"))
    }
}
