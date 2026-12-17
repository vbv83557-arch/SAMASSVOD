package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationRuleRunTextsTest {

    @Test
    fun arabicResultLabelsCoverEveryTaskStatus() {
        assertEquals("اكتملت: 3/5", AutomationRuleRunTexts.resultLabel("Completed", 3, 5, arabic = true))
        assertEquals("فشلت", AutomationRuleRunTexts.resultLabel("Failed", 1, 5, arabic = true))
        assertEquals("أُلغيت", AutomationRuleRunTexts.resultLabel("Cancelled", 1, 5, arabic = true))
        assertEquals("متوقفة مؤقتًا: 2/5", AutomationRuleRunTexts.resultLabel("Paused", 2, 5, arabic = true))
        assertEquals("بانتظار التنفيذ", AutomationRuleRunTexts.resultLabel("Waiting", 0, 5, arabic = true))
        assertEquals("قيد التنفيذ: 2/5", AutomationRuleRunTexts.resultLabel("Running", 2, 5, arabic = true))
    }

    @Test
    fun englishResultLabelsMatchThePreviousWording() {
        assertEquals("Completed: 3/5", AutomationRuleRunTexts.resultLabel("Completed", 3, 5, arabic = false))
        assertEquals("Queued", AutomationRuleRunTexts.resultLabel("Waiting", 0, 5, arabic = false))
        assertEquals("Running: 2/5", AutomationRuleRunTexts.resultLabel("Running", 2, 5, arabic = false))
    }

    @Test
    fun storedLegacyLabelsTranslateForDisplayOnly() {
        assertEquals("اكتملت: 3/5", AutomationRuleRunTexts.storedResultLabel("Completed: 3/5", arabic = true))
        assertEquals("بانتظار التنفيذ", AutomationRuleRunTexts.storedResultLabel("Queued", arabic = true))
        assertEquals("Completed: 3/5", AutomationRuleRunTexts.storedResultLabel("Completed: 3/5", arabic = false))
        assertEquals("شيء آخر", AutomationRuleRunTexts.storedResultLabel("شيء آخر", arabic = true))
        assertEquals("بانتظار التنفيذ: 5 ملفًا", AutomationRuleRunTexts.storedResultLabel("Queued 5 files", arabic = true))
        assertEquals("عُاين 5 ملفًا؛ لم تُنفذ", AutomationRuleRunTexts.storedResultLabel("Previewed 5 files; not executed", arabic = true))
        assertEquals("لا توجد ملفات مطابقة", AutomationRuleRunTexts.storedResultLabel("No matches", arabic = true))
        assertEquals("أُلغيت المعاينة", AutomationRuleRunTexts.storedResultLabel("Preview cancelled", arabic = true))
        assertEquals("فشلت المعاينة", AutomationRuleRunTexts.storedResultLabel("Preview failed", arabic = true))
        assertEquals("Preview failed", AutomationRuleRunTexts.storedResultLabel("Preview failed", arabic = false))
    }

    @Test
    fun lastResultSpellingsCanonicalizeAndDeadOperationPrefixDrops() {
        assertEquals(
            "operation:12|Completed: 1/2",
            AutomationRuleRunTexts.canonicalLastResult(" operation: 12 | Completed: 1/2 "),
        )
        assertEquals(
            "operation:12|Queued",
            AutomationRuleRunTexts.canonicalLastResult("Operation:12|"),
        )
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:0|Failed"))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:abc| Failed "))
        assertEquals("", AutomationRuleRunTexts.canonicalLastResult("operation:-3|  "))
        assertEquals("No matches", AutomationRuleRunTexts.canonicalLastResult("  No matches "))
        assertEquals("", AutomationRuleRunTexts.canonicalLastResult("   "))
    }

    @Test
    fun itemStatusSpellingsCanonicalizeAndBlankIsUnknown() {
        assertEquals("Completed", AutomationRuleRunTexts.canonicalItemStatus(" completed "))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalItemStatus("FAILED"))
        assertEquals("Not attempted", AutomationRuleRunTexts.canonicalItemStatus("not  attempted"))
        assertEquals("Unknown", AutomationRuleRunTexts.canonicalItemStatus("  "))
        assertEquals("Skipped", AutomationRuleRunTexts.canonicalItemStatus(" Skipped "))
        val results = listOf(
            AutomationRuleItemResult(1, 9, "/a.mkv", " completed ", "", 1),
            AutomationRuleItemResult(1, 9, "/b.mkv", "", "", 1)
        )
        assertEquals(
            " • العناصر: 1 اكتملت، 0 فشلت، 0 لم تُحاول، 1 غير معروفة",
            AutomationRuleRunTexts.itemSummary(results, arabic = true)
        )
        assertEquals("غير معروف • /b.mkv", AutomationRuleRunTexts.itemLine(results[1], arabic = true))
        assertEquals("Unknown • /b.mkv", AutomationRuleRunTexts.itemLine(results[1], arabic = false))
    }

    @Test
    fun itemErrorPaddingCanonicalizesAndBlankIsNoError() {
        assertEquals("", AutomationRuleRunTexts.canonicalItemError("   \n  "))
        assertEquals("boom", AutomationRuleRunTexts.canonicalItemError("  boom \n"))
        assertEquals("line1\nline2", AutomationRuleRunTexts.canonicalItemError("\nline1\nline2\n"))
        val blank = AutomationRuleItemResult(1, 9, "/a.mkv", "Failed", "   ", 1)
        assertEquals("فشل • /a.mkv", AutomationRuleRunTexts.itemLine(blank, arabic = true))
        val padded = AutomationRuleItemResult(1, 9, "/b.mkv", "Failed", "  boom  ", 1)
        assertEquals("Failed • /b.mkv\nboom", AutomationRuleRunTexts.itemLine(padded, arabic = false))
    }

    @Test
    fun itemSummaryAndLinesAreBilingual() {
        val results = listOf(
            AutomationRuleItemResult(1, 9, "/Movies/a.mkv", "Completed", "", 1),
            AutomationRuleItemResult(1, 9, "/Movies/b.mkv", "Failed", "boom", 1),
            AutomationRuleItemResult(1, 9, "/Movies/c.mkv", "Not attempted", "", 1)
        )
        assertEquals("", AutomationRuleRunTexts.itemSummary(emptyList(), arabic = true))
        assertEquals(
            " • العناصر: 1 اكتملت، 1 فشلت، 1 لم تُحاول",
            AutomationRuleRunTexts.itemSummary(results, arabic = true)
        )
        assertEquals(
            " • Items: 1 completed, 1 failed, 1 not attempted",
            AutomationRuleRunTexts.itemSummary(results, arabic = false)
        )
        assertEquals("اكتمل • /Movies/a.mkv", AutomationRuleRunTexts.itemLine(results[0], arabic = true))
        assertEquals("فشل • /Movies/b.mkv\nboom", AutomationRuleRunTexts.itemLine(results[1], arabic = true))
        assertEquals("\n… و4 أخرى", AutomationRuleRunTexts.moreLine(4, arabic = true))
        assertEquals("\n… 4 more", AutomationRuleRunTexts.moreLine(4, arabic = false))
    }
}
