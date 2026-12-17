package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NotificationTextsTest {
    @Test fun operationTitlesFollowAppLanguage() {
        assertEquals("اكتملت عملية Download بنجاح (3/5)", NotificationTexts.operationTitle(true, "Completed", "Download", 3, 5))
        assertEquals("فشلت العملية", NotificationTexts.operationTitle(true, "Failed", "Download"))
        assertEquals("أُلغيت العملية", NotificationTexts.operationTitle(true, "Cancelled", "Download"))
        assertEquals("العملية متوقفة مؤقتًا", NotificationTexts.operationTitle(true, "Paused", "Download"))
        assertEquals("Download completed successfully (3/5)", NotificationTexts.operationTitle(false, "Completed", "Download", 3, 5))
        assertEquals("اكتملت العملية بنجاح", NotificationTexts.operationTitle(true, "Completed", ""))
        assertEquals("Operation completed successfully", NotificationTexts.operationTitle(false, "Completed", ""))
        assertEquals("Operation failed", NotificationTexts.operationTitle(false, "Failed", "Download"))
        // Running states keep the operation type as the title in both languages.
        assertEquals("Download", NotificationTexts.operationTitle(true, "Running", "Download"))
        assertEquals("Download", NotificationTexts.operationTitle(false, "Waiting", "Download"))
    }

    @Test fun scanTextsFollowAppLanguage() {
        assertEquals("فحص المكتبة", NotificationTexts.scanChannel(true))
        assertEquals("Library scan", NotificationTexts.scanChannel(false))
        assertEquals("جارٍ تجهيز الفحص…", NotificationTexts.scanPreparing(true))
        assertEquals("Preparing scan…", NotificationTexts.scanPreparing(false))
        assertEquals("إلغاء", NotificationTexts.cancel(true))
        assertEquals("Cancel", NotificationTexts.cancel(false))
        assertEquals("عمليات الملفات", NotificationTexts.operationsChannel(true))
        assertEquals("File operations", NotificationTexts.operationsChannel(false))
    }

    @Test fun scanProgressTranslatesModeAndItems() {
        assertEquals("فحص كامل • 12 عنصرًا • /Movies", NotificationTexts.scanProgress(true, "FULL", 12, "/Movies"))
        assertEquals("فحص ذكي • 3 عناصر • /Series", NotificationTexts.scanProgress(true, "SMART", 3, "/Series"))
        assertEquals("Full scan • 12 items • /Movies", NotificationTexts.scanProgress(false, "FULL", 12, "/Movies"))
        assertFalse(NotificationTexts.scanProgress(true, "UPDATE", 1, "/").contains("UPDATE"))
        assertFalse(NotificationTexts.scanProgress(true, "TEMP", 1, "/").contains("items"))
        // Unknown modes pass through unchanged instead of disappearing.
        assertEquals("CUSTOM • 1 item • /", NotificationTexts.scanProgress(false, "CUSTOM", 1, "/"))
    }
}
