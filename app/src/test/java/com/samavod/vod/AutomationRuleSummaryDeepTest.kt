package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationRuleSummaryDeepTest {

    private fun rule(
        extension: String = "",
        containsText: String = "",
        targetPath: String = "/Archive",
        move: Boolean = false,
        minSizeBytes: Long? = null,
        maxSizeBytes: Long? = null,
        modifiedAfterMillis: Long? = null,
        modifiedBeforeMillis: Long? = null,
        pathPrefix: String = ""
    ) = AutomationRule(
        id = 1L,
        name = "قاعدة",
        extension = extension,
        containsText = containsText,
        targetPath = targetPath,
        move = move,
        minSizeBytes = minSizeBytes,
        maxSizeBytes = maxSizeBytes,
        modifiedBeforeMillis = modifiedBeforeMillis,
        modifiedAfterMillis = modifiedAfterMillis,
        pathPrefix = pathPrefix
    )

    private fun conditions(rule: AutomationRule, arabic: Boolean = false) =
        AutomationRuleSummary.conditions(rule, arabic)

    @Test
    fun actionLabelCoversAllFourCombinations() {
        assertEquals("نقل إلى", AutomationRuleSummary.actionLabel(move = true, arabic = true))
        assertEquals("نسخ إلى", AutomationRuleSummary.actionLabel(move = false, arabic = true))
        assertEquals("Move to", AutomationRuleSummary.actionLabel(move = true, arabic = false))
        assertEquals("Copy to", AutomationRuleSummary.actionLabel(move = false, arabic = false))
    }

    @Test
    fun extensionSpellingsCanonicaliseOnlyWhenPlain() {
        assertEquals(listOf("Extension .mkv"), conditions(rule(extension = "*.MKV")))
        assertEquals(listOf("Extension .mkv"), conditions(rule(extension = " mkv ")))
        // Not a plain extension: only trimmed, so the card shows the
        // spelling validate() will reject instead of hiding it.
        assertEquals(listOf("Extension .tar.gz"), conditions(rule(extension = " tar.gz ")))
        assertEquals(listOf("Extension .*"), conditions(rule(extension = "*")))
        assertEquals(emptyList<String>(), conditions(rule(extension = "   ")))
    }

    @Test
    fun containsTextIsTrimmedButInnerSpacingSurvives() {
        assertEquals(
            listOf("الاسم يحتوي «حلقة»"),
            conditions(rule(containsText = "  حلقة  "), arabic = true)
        )
        assertEquals(
            listOf("Name contains \"a  b\""),
            conditions(rule(containsText = " a  b "))
        )
        assertEquals(emptyList<String>(), conditions(rule(containsText = "   ")))
    }

    @Test
    fun sizeBoundariesUnitsAndRounding() {
        fun upTo(bytes: Long) = conditions(rule(maxSizeBytes = bytes)).single()
        assertEquals("Size up to 0 B", upTo(0L))
        assertEquals("Size up to 1023 B", upTo(1023L))
        assertEquals("Size up to 1.0 KB", upTo(1024L))
        // 1023.999... KB rounds to 1024.0 in the format, so it
        // promotes to the next unit instead of printing 1024.0 KB.
        assertEquals("Size up to 1.0 MB", upTo(1024L * 1024 - 1))
        assertEquals("Size up to 1.0 MB", upTo(1024L * 1024))
        assertEquals("Size up to 1.0 PB", upTo(1125899906842624L))
        // PB is the last unit: larger values keep growing in PB.
        assertEquals("Size up to 1024.0 PB", upTo(1152921504606846976L))
        assertEquals("Size up to 8192.0 PB", upTo(Long.MAX_VALUE))
        assertEquals("Size at least 1 B", conditions(rule(minSizeBytes = 1L)).single())
    }

    @Test
    fun negativeAndInvertedSizesAreShownAsIs() {
        // A non-positive minimum narrows nothing and is dropped, even
        // a negative one; beside a maximum it reads as "up to".
        assertEquals(emptyList<String>(), conditions(rule(minSizeBytes = -5L)))
        assertEquals(
            listOf("Size up to 2.0 KB"),
            conditions(rule(minSizeBytes = -5L, maxSizeBytes = 2048L))
        )
        // A negative maximum is not filtered: it prints literally.
        assertEquals(listOf("Size up to -1 B"), conditions(rule(maxSizeBytes = -1L)))
        // An inverted range prints as written; validate() rejects it
        // elsewhere, the summary does not reorder or hide it.
        assertEquals(
            listOf("Size between 2.0 KB and 1.0 KB"),
            conditions(rule(minSizeBytes = 2048L, maxSizeBytes = 1024L))
        )
    }

    @Test
    fun dateBoundariesAroundTheEpoch() {
        // From-epoch and earlier narrow nothing and are hidden.
        assertEquals(emptyList<String>(), conditions(rule(modifiedAfterMillis = 0L)))
        assertEquals(emptyList<String>(), conditions(rule(modifiedAfterMillis = -1L)))
        assertEquals(
            listOf("Modified from 1970-01-01"),
            conditions(rule(modifiedAfterMillis = 1L))
        )
        assertEquals(
            listOf("Modified from 1970-01-02"),
            conditions(rule(modifiedAfterMillis = 86400000L))
        )
        // Until is shown for any non-null value, epoch and before
        // included, in UTC calendar dates.
        assertEquals(
            listOf("Modified until 1970-01-01"),
            conditions(rule(modifiedBeforeMillis = 0L))
        )
        assertEquals(
            listOf("Modified until 1969-12-31"),
            conditions(rule(modifiedBeforeMillis = -1L))
        )
        assertEquals(
            listOf("Modified until 1970-01-01"),
            conditions(rule(modifiedBeforeMillis = 86399999L))
        )
        // Both set: from prints before until even when reversed.
        assertEquals(
            listOf("Modified from 1970-01-02", "Modified until 1970-01-01"),
            conditions(rule(modifiedAfterMillis = 86400000L, modifiedBeforeMillis = 0L))
        )
    }

    @Test
    fun pathScopeSpellingsAndRawInvalidPaths() {
        assertEquals(listOf("In all folders"), conditions(rule(pathPrefix = "///")))
        assertEquals(listOf("In all folders"), conditions(rule(pathPrefix = " / ")))
        assertEquals(emptyList<String>(), conditions(rule(pathPrefix = "   ")))
        assertEquals(
            listOf("Inside /Series/Season"),
            conditions(rule(pathPrefix = "//Series//Season/"))
        )
        // Anything validate() must reject stays byte-for-byte raw on
        // the card: relative, padded, and dot-segment paths.
        assertEquals(listOf("Inside Series"), conditions(rule(pathPrefix = "Series")))
        assertEquals(listOf("Inside /Movies "), conditions(rule(pathPrefix = "/Movies ")))
        assertEquals(listOf("Inside /../etc"), conditions(rule(pathPrefix = "/../etc")))
    }

    @Test
    fun summaryTargetCanonicalisationAndFullConditionOrder() {
        assertEquals(
            "No matching conditions • Copy to /Archive",
            AutomationRuleSummary.summary(rule(targetPath = "//Archive//"), arabic = false)
        )
        // A blank target invents nothing: the line ends after "to ".
        assertEquals(
            "No matching conditions • Copy to ",
            AutomationRuleSummary.summary(rule(targetPath = ""), arabic = false)
        )
        assertEquals(
            "No matching conditions • Move to Archive",
            AutomationRuleSummary.summary(rule(targetPath = "Archive", move = true), arabic = false)
        )
        // Every condition set: fixed order extension, contains, size,
        // from, until, path, then the action and target.
        assertEquals(
            "Extension .mkv • Name contains \"ep\" • Size between 1.0 KB and 2.0 KB • " +
                "Modified from 1970-01-02 • Modified until 1970-01-03 • " +
                "Inside /Series • Move to /Archive",
            AutomationRuleSummary.summary(
                rule(
                    extension = "mkv",
                    containsText = "ep",
                    move = true,
                    minSizeBytes = 1024L,
                    maxSizeBytes = 2048L,
                    modifiedAfterMillis = 86400000L,
                    modifiedBeforeMillis = 172800000L,
                    pathPrefix = "/Series"
                ),
                arabic = false
            )
        )
        // Only no-op conditions: still labelled as having none.
        assertEquals(
            "بدون شروط مطابقة • نسخ إلى /Archive",
            AutomationRuleSummary.summary(
                rule(minSizeBytes = -5L, modifiedAfterMillis = -1L),
                arabic = true
            )
        )
    }
}
