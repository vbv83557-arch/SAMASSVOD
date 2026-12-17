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
