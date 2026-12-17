package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AutomationRuleSummaryTest {

    private fun dayStart(date: String): Long =
        LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    // The editor stores "until" as the chosen day's last millisecond.
    private fun dayEnd(date: String): Long = dayStart(date) + 24L * 60 * 60 * 1000 - 1L

    private fun rule(
        extension: String = "",
        containsText: String = "",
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
        targetPath = "/Archive",
        move = move,
        minSizeBytes = minSizeBytes,
        maxSizeBytes = maxSizeBytes,
        modifiedBeforeMillis = modifiedBeforeMillis,
        modifiedAfterMillis = modifiedAfterMillis,
        pathPrefix = pathPrefix
    )

    @Test
    fun arabicSummaryReadsAsSentenceWithReadableSize() {
        val summary = AutomationRuleSummary.summary(
            rule(
                extension = "mkv",
                containsText = "حلقة",
                move = true,
                minSizeBytes = 1024L * 1024 * 1024
            ),
            arabic = true
        )

        // The old card showed: ext=mkv • name~حلقة • min=1073741824B → MOVE
        assertEquals(
            "الامتداد .mkv • الاسم يحتوي «حلقة» • الحجم 1.0 GB فأكثر • نقل إلى /Archive",
            summary
        )
    }

    @Test
    fun englishSummaryCoversSizeRangeDatesAndPath() {
        val summary = AutomationRuleSummary.summary(
            rule(
                minSizeBytes = 512L,
                maxSizeBytes = 2L * 1024 * 1024,
                modifiedAfterMillis = dayStart("2026-01-01"),
                modifiedBeforeMillis = dayEnd("2026-01-31"),
                pathPrefix = "/Series"
            ),
            arabic = false
        )

        assertEquals(
            "Size between 512 B and 2.0 MB • Modified from 2026-01-01 • " +
                "Modified until 2026-01-31 • Inside /Series • Copy to /Archive",
            summary
        )
    }

    @Test
    fun singleSizeBoundsAndDottedExtensionAreNormalised() {
        assertEquals(
            listOf("الحجم حتى 1.5 KB"),
            AutomationRuleSummary.conditions(rule(maxSizeBytes = 1536L), arabic = true)
        )
        assertEquals(
            listOf("Extension .mkv"),
            AutomationRuleSummary.conditions(rule(extension = ".mkv"), arabic = false)
        )
    }

    @Test
    fun ruleWithoutConditionsIsLabelledHonestly() {
        // Restored backups can carry such a rule; matching refuses it,
        // so the card must not imply it matches everything.
        assertTrue(AutomationRuleSummary.conditions(rule(), arabic = true).isEmpty())
        assertEquals(
            "بدون شروط مطابقة • نسخ إلى /Archive",
            AutomationRuleSummary.summary(rule(), arabic = true)
        )
        assertEquals(
            "No matching conditions • Move to /Archive",
            AutomationRuleSummary.summary(rule(move = true), arabic = false)
        )
    }

    @Test
    fun noOpSizeAndDateAreNotDressedUpAsScoping() {
        // Min 0 / from-1970 narrow nothing; beside a real condition the
        // card must not claim they scope the rule, and min 0 + max reads
        // as "up to", not a range starting at zero.
        assertEquals(
            listOf("الامتداد .mkv"),
            AutomationRuleSummary.conditions(
                rule(extension = "mkv", minSizeBytes = 0L, modifiedAfterMillis = 0L),
                arabic = true
            )
        )
        assertEquals(
            listOf("Size up to 2.0 MB"),
            AutomationRuleSummary.conditions(
                rule(minSizeBytes = 0L, maxSizeBytes = 2L * 1024 * 1024),
                arabic = false
            )
        )
    }

    @Test
    fun rootPathScopeReadsAsAllFoldersNotInsideSlash() {
        val scoped = rule(extension = "mkv", pathPrefix = "/")
        assertTrue(AutomationRuleSummary.summary(scoped, arabic = true).contains("في كل المجلدات"))
        assertTrue(AutomationRuleSummary.summary(scoped, arabic = false).contains("In all folders"))
        assertTrue(
            AutomationRuleSummary.summary(rule(extension = "mkv", pathPrefix = "/Series"), arabic = false)
                .contains("Inside /Series")
        )
    }
}
