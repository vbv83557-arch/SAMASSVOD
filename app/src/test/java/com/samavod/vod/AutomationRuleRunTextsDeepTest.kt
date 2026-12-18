package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationRuleRunTextsDeepTest {

    private fun item(status: String, path: String = "/a.mkv", error: String = "") =
        AutomationRuleItemResult(1, 9, path, status, error, 1)

    @Test fun resultLabelCoversEveryKnownStatusInBothLanguages() {
        assertEquals("اكتملت: 3/5", AutomationRuleRunTexts.resultLabel("Completed", 3, 5, true))
        assertEquals("Completed: 3/5", AutomationRuleRunTexts.resultLabel("Completed", 3, 5, false))
        assertEquals("فشلت", AutomationRuleRunTexts.resultLabel("Failed", 3, 5, true))
        assertEquals("Failed", AutomationRuleRunTexts.resultLabel("Failed", 3, 5, false))
        assertEquals("أُلغيت", AutomationRuleRunTexts.resultLabel("Cancelled", 3, 5, true))
        assertEquals("Cancelled", AutomationRuleRunTexts.resultLabel("Cancelled", 3, 5, false))
        assertEquals("متوقفة مؤقتًا: 3/5", AutomationRuleRunTexts.resultLabel("Paused", 3, 5, true))
        assertEquals("Paused: 3/5", AutomationRuleRunTexts.resultLabel("Paused", 3, 5, false))
        assertEquals("بانتظار التنفيذ", AutomationRuleRunTexts.resultLabel("Waiting", 3, 5, true))
        // English renames Waiting to Queued; counts are dropped either way.
        assertEquals("Queued", AutomationRuleRunTexts.resultLabel("Waiting", 3, 5, false))
    }

    @Test fun resultLabelMatchesKnownStatusesRegardlessOfCaseAndPadding() {
        assertEquals("قيد التنفيذ: 2/5", AutomationRuleRunTexts.resultLabel("Running", 2, 5, true))
        assertEquals("Running: 2/5", AutomationRuleRunTexts.resultLabel("RUNNING", 2, 5, false))
        assertEquals("اكتملت: 2/5", AutomationRuleRunTexts.resultLabel("completed", 2, 5, true))
        assertEquals("Completed: 2/5", AutomationRuleRunTexts.resultLabel(" Completed ", 2, 5, false))
        assertEquals("فشلت", AutomationRuleRunTexts.resultLabel("FAILED", 2, 5, true))
        assertEquals("بانتظار التنفيذ", AutomationRuleRunTexts.resultLabel("queued", 2, 5, true))
        assertEquals("Queued", AutomationRuleRunTexts.resultLabel("Waiting", 2, 5, false))
    }

    @Test fun resultLabelShowsUnknownStatusAsRecordedNotRunning() {
        // Truly unknown statuses pass through as recorded; blank is an
        // explicit unknown. Neither claims to be Running.
        assertEquals("Skipped: 2/5", AutomationRuleRunTexts.resultLabel("Skipped", 2, 5, true))
        assertEquals("Skipped: 2/5", AutomationRuleRunTexts.resultLabel(" Skipped ", 2, 5, false))
        assertEquals("غير معروفة: 2/5", AutomationRuleRunTexts.resultLabel("", 2, 5, true))
        assertEquals("Unknown: 2/5", AutomationRuleRunTexts.resultLabel("   ", 2, 5, false))
    }

    @Test fun resultLabelShowsCountsVerbatimEvenWhenInconsistent() {
        assertEquals("Completed: 7/5", AutomationRuleRunTexts.resultLabel("Completed", 7, 5, false))
        assertEquals("اكتملت: -1/0", AutomationRuleRunTexts.resultLabel("Completed", -1, 0, true))
        assertEquals("Paused: 0/0", AutomationRuleRunTexts.resultLabel("Paused", 0, 0, false))
    }

    @Test fun storedProgressLabelsTranslateAndNormalizeLeadingZeros() {
        assertEquals("اكتملت: 3/5", AutomationRuleRunTexts.storedResultLabel("Completed: 3/5", true))
        assertEquals("متوقفة مؤقتًا: 2/5", AutomationRuleRunTexts.storedResultLabel("Paused: 2/5", true))
        assertEquals("قيد التنفيذ: 2/5", AutomationRuleRunTexts.storedResultLabel("Running: 2/5", true))
        assertEquals("اكتملت: 7/9", AutomationRuleRunTexts.storedResultLabel("Completed: 007/009", true))
        assertEquals("اكتملت: 0/0", AutomationRuleRunTexts.storedResultLabel("  Completed: 0/0  ", true))
    }

    @Test fun storedQueuedAndPreviewCountsKeepDigitsVerbatim() {
        assertEquals("بانتظار التنفيذ: 5 ملفًا", AutomationRuleRunTexts.storedResultLabel("Queued 5 files", true))
        // Unlike progress, the count is copied as text: leading zeros and
        // singular grammar are preserved exactly.
        assertEquals("بانتظار التنفيذ: 007 ملفًا", AutomationRuleRunTexts.storedResultLabel("Queued 007 files", true))
        assertEquals("بانتظار التنفيذ: 1 ملفًا", AutomationRuleRunTexts.storedResultLabel("Queued 1 files", true))
        assertEquals("عُاين 1 ملفًا؛ لم تُنفذ", AutomationRuleRunTexts.storedResultLabel("Previewed 1 files; not executed", true))
        assertEquals(
            "عُاين 999999999999 ملفًا؛ لم تُنفذ",
            AutomationRuleRunTexts.storedResultLabel("Previewed 999999999999 files; not executed", true)
        )
    }

    @Test fun storedBareLabelsTranslateExactly() {
        assertEquals("فشلت", AutomationRuleRunTexts.storedResultLabel("Failed", true))
        assertEquals("أُلغيت", AutomationRuleRunTexts.storedResultLabel("Cancelled", true))
        assertEquals("بانتظار التنفيذ", AutomationRuleRunTexts.storedResultLabel("Queued", true))
        assertEquals("لا توجد ملفات مطابقة", AutomationRuleRunTexts.storedResultLabel("No matches", true))
        assertEquals("أُلغيت المعاينة", AutomationRuleRunTexts.storedResultLabel("Preview cancelled", true))
        assertEquals("فشلت المعاينة", AutomationRuleRunTexts.storedResultLabel("Preview failed", true))
        assertEquals("فشلت", AutomationRuleRunTexts.storedResultLabel("  Failed  ", true))
    }

    @Test fun storedUnknownLabelsPassThroughTrimmed() {
        // Unknown text returns trimmed, like known labels are matched
        // after trimming; differently-cased known forms still translate.
        assertEquals("شيء آخر", AutomationRuleRunTexts.storedResultLabel("  شيء آخر  ", true))
        assertEquals("اكتملت: 3/5", AutomationRuleRunTexts.storedResultLabel("completed: 3/5", true))
        assertEquals("فشلت", AutomationRuleRunTexts.storedResultLabel("  FAILED  ", true))
        assertEquals("Completed:3/5", AutomationRuleRunTexts.storedResultLabel("  Completed:3/5  ", true))
        assertEquals("Completed: 3 / 5", AutomationRuleRunTexts.storedResultLabel("Completed: 3 / 5", true))
        assertEquals("Queued 5 file", AutomationRuleRunTexts.storedResultLabel("Queued 5 file", true))
        assertEquals("", AutomationRuleRunTexts.storedResultLabel("", true))
        assertEquals("", AutomationRuleRunTexts.storedResultLabel("   ", true))
    }

    @Test fun storedLabelsAreVerbatimInEnglish() {
        for (stored in listOf("Completed: 3/5", "Queued 5 files", "  Failed  ", "")) {
            assertEquals(stored, AutomationRuleRunTexts.storedResultLabel(stored, false))
        }
    }

    @Test fun storedProgressWithHugeCountsDisplaysSafelyAsText() {
        // Counts beyond Int range are copied as text (leading zeros
        // dropped), like queued/preview counts, instead of throwing.
        assertEquals(
            "اكتملت: 9999999999/5",
            AutomationRuleRunTexts.storedResultLabel("Completed: 9999999999/5", true)
        )
        assertEquals(
            "قيد التنفيذ: 1/9999999999",
            AutomationRuleRunTexts.storedResultLabel("Running: 1/9999999999", true)
        )
        assertEquals(
            "متوقفة مؤقتًا: 99999999999999999999/5",
            AutomationRuleRunTexts.storedResultLabel("Paused: 99999999999999999999/0005", true)
        )
    }

    @Test fun canonicalLastResultKeepsPositiveIdsInLiveSpelling() {
        assertEquals("operation:12|Completed: 1/2", AutomationRuleRunTexts.canonicalLastResult("operation:12|Completed: 1/2"))
        assertEquals("operation:12|Queued", AutomationRuleRunTexts.canonicalLastResult("operation:12"))
        assertEquals("operation:12|Queued", AutomationRuleRunTexts.canonicalLastResult("OPERATION:12|   "))
        assertEquals("operation:12|Failed", AutomationRuleRunTexts.canonicalLastResult("operation:012|Failed"))
        assertEquals("operation:12|Failed", AutomationRuleRunTexts.canonicalLastResult("operation:+12|Failed"))
        // Only the first pipe separates; later pipes stay in the label.
        assertEquals("operation:12|a|b", AutomationRuleRunTexts.canonicalLastResult("operation:12|a|b"))
        assertEquals(
            "operation:${Long.MAX_VALUE}|Failed",
            AutomationRuleRunTexts.canonicalLastResult("operation:${Long.MAX_VALUE}|Failed")
        )
    }

    @Test fun canonicalLastResultDropsDeadPrefixesKeepingLabel() {
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:0|Failed"))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:-3|Failed"))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:abc|Failed"))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalLastResult("operation:|Failed"))
        assertEquals("", AutomationRuleRunTexts.canonicalLastResult("operation:"))
        assertEquals("", AutomationRuleRunTexts.canonicalLastResult("operation:0"))
        // An id beyond Long range is unparseable, so the prefix drops.
        assertEquals(
            "Failed",
            AutomationRuleRunTexts.canonicalLastResult("operation:99999999999999999999|Failed")
        )
    }

    @Test fun canonicalLastResultLeavesNonOperationTextTrimmedOnly() {
        assertEquals("No matches", AutomationRuleRunTexts.canonicalLastResult("  No matches "))
        assertEquals("", AutomationRuleRunTexts.canonicalLastResult("   "))
        assertEquals("operations:12|Failed", AutomationRuleRunTexts.canonicalLastResult("operations:12|Failed"))
        assertEquals("x operation:12|Failed", AutomationRuleRunTexts.canonicalLastResult("x operation:12|Failed"))
    }

    @Test fun canonicalItemStatusNormalizesKnownSpellings() {
        assertEquals("Completed", AutomationRuleRunTexts.canonicalItemStatus(" completed "))
        assertEquals("Failed", AutomationRuleRunTexts.canonicalItemStatus("FAILED"))
        assertEquals("Not attempted", AutomationRuleRunTexts.canonicalItemStatus("not\t attempted"))
        assertEquals("Not attempted", AutomationRuleRunTexts.canonicalItemStatus("NOT\nATTEMPTED"))
        assertEquals("Unknown", AutomationRuleRunTexts.canonicalItemStatus(" unknown "))
        assertEquals("Unknown", AutomationRuleRunTexts.canonicalItemStatus(""))
        assertEquals("Unknown", AutomationRuleRunTexts.canonicalItemStatus("  \n\t "))
    }

    @Test fun canonicalItemStatusPassesUnknownThroughCollapsed() {
        assertEquals("Skipped", AutomationRuleRunTexts.canonicalItemStatus(" Skipped "))
        assertEquals("Not-attempted", AutomationRuleRunTexts.canonicalItemStatus("Not-attempted"))
        assertEquals("Half done", AutomationRuleRunTexts.canonicalItemStatus("Half   done"))
        // Non-breaking space is not Java \s, so it neither trims nor collapses.
        assertEquals("Not\u00A0attempted", AutomationRuleRunTexts.canonicalItemStatus("Not\u00A0attempted"))
    }

    @Test fun itemSummaryCountsCanonicalStatusesAndUnknowns() {
        val results = listOf(
            item("Completed"), item(" completed "), item("FAILED"),
            item("Not attempted"), item("Skipped"), item("")
        )
        assertEquals(
            " • العناصر: 2 اكتملت، 1 فشلت، 1 لم تُحاول، 2 غير معروفة",
            AutomationRuleRunTexts.itemSummary(results, true)
        )
        assertEquals(
            " • Items: 2 completed, 1 failed, 1 not attempted, 2 unknown",
            AutomationRuleRunTexts.itemSummary(results, false)
        )
        assertEquals("", AutomationRuleRunTexts.itemSummary(emptyList(), false))
        assertEquals(
            " • Items: 0 completed, 0 failed, 0 not attempted, 1 unknown",
            AutomationRuleRunTexts.itemSummary(listOf(item("Skipped")), false)
        )
    }

    @Test fun itemStatusLabelsAreExactAndUnknownPassesThrough() {
        assertEquals("اكتمل", AutomationRuleRunTexts.itemStatusLabel("Completed", true))
        assertEquals("فشل", AutomationRuleRunTexts.itemStatusLabel("Failed", true))
        assertEquals("لم يُحاول", AutomationRuleRunTexts.itemStatusLabel("Not attempted", true))
        assertEquals("غير معروف", AutomationRuleRunTexts.itemStatusLabel("", true))
        assertEquals("Skipped", AutomationRuleRunTexts.itemStatusLabel(" Skipped ", true))
        assertEquals("Completed", AutomationRuleRunTexts.itemStatusLabel(" completed ", false))
        assertEquals("Unknown", AutomationRuleRunTexts.itemStatusLabel(" ", false))
    }

    @Test fun itemLineJoinsLabelPathAndTrimmedError() {
        assertEquals("اكتمل • /a.mkv", AutomationRuleRunTexts.itemLine(item("Completed"), true))
        assertEquals(
            "Failed • /b.mkv\nboom",
            AutomationRuleRunTexts.itemLine(item("Failed", "/b.mkv", "  boom  "), false)
        )
        assertEquals(
            "فشل • /b.mkv\nline1\nline2",
            AutomationRuleRunTexts.itemLine(item("Failed", "/b.mkv", "\nline1\nline2\n"), true)
        )
        // Blank error adds no line; blank path is shown verbatim.
        assertEquals("Failed • /a.mkv", AutomationRuleRunTexts.itemLine(item("Failed", error = "   "), false))
        assertEquals("Completed • ", AutomationRuleRunTexts.itemLine(item("Completed", path = ""), false))
        assertEquals("", AutomationRuleRunTexts.canonicalItemError("  \n "))
        assertEquals("a  b", AutomationRuleRunTexts.canonicalItemError(" a  b "))
    }

    @Test fun moreLineClampsHiddenCountToAtLeastOne() {
        assertEquals("\n… و4 أخرى", AutomationRuleRunTexts.moreLine(4, true))
        assertEquals("\n… 4 more", AutomationRuleRunTexts.moreLine(4, false))
        // Zero/negative counts clamp to the logical minimum of 1.
        assertEquals("\n… 1 more", AutomationRuleRunTexts.moreLine(0, false))
        assertEquals("\n… و1 أخرى", AutomationRuleRunTexts.moreLine(-2, true))
    }
}
