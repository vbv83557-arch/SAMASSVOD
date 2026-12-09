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
        assertTrue(arabic.message.contains("اكتمل الفحص"))
        assertEquals(LocalScanUiState.SUCCESS, english.state)
        assertTrue(english.message.startsWith("Scan complete"))
    }

    @Test
    fun partialReadFailureIsNotReportedAsFullSuccess() {
        val result = LocalScanResult(count = 12, unreadableCount = 2)

        val arabic = LocalScanResultPresenter.present(result, arabic = true)
        val english = LocalScanResultPresenter.present(result, arabic = false)

        assertEquals(LocalScanUiState.PARTIAL, arabic.state)
        assertTrue(arabic.message.contains("جزئياً"))
        assertTrue(arabic.message.contains("2"))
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
        assertTrue(arabic.message.contains("2"))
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
        assertTrue(arabic.message.contains("2"))
        assertTrue(arabic.message.contains("Provider failed"))
        assertEquals(LocalScanUiState.ERROR, english.state)
        assertTrue(english.message.contains("Scan failed"))
        assertTrue(english.message.contains("2 files"))
        assertTrue(english.message.contains("Provider failed"))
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
