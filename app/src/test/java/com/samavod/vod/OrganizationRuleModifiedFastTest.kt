package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * Guards the StrictIsoModified fast path in OrganizationRuleEngine:
 * common ISO shapes, epoch scaling and the date-only UTC fallback must
 * keep matching exactly at the rule boundaries.
 */
class OrganizationRuleModifiedFastTest {
    private fun file(path: String, modified: String) =
        FileItem(path.substringAfterLast('/'), path, false, 100L, modified)

    private fun rule(before: Long? = null, after: Long? = null) = AutomationRule(
        id = 1,
        name = "Organize",
        extension = "",
        containsText = "",
        targetPath = "/Archive",
        move = false,
        modifiedBeforeMillis = before,
        modifiedAfterMillis = after
    )

    @Test
    fun commonIsoShapesMatchAtExactBoundaries() {
        val instant = Instant.parse("2026-12-01T10:00:00.500Z").toEpochMilli()
        val items = listOf(
            file("/z.bin", "2026-12-01T10:00:00.500Z"),
            file("/offset.bin", "2026-12-01T13:00:00.500+03:00"),
            file("/fraction.bin", "2026-12-01T10:00:00.500123456Z"),
            file("/late.bin", "2026-12-01T10:00:00.501Z")
        )
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(before = instant, after = instant), "https://a.example", items
        )
        assertEquals(listOf("/z.bin", "/offset.bin", "/fraction.bin"), matches.map { it.path })
    }

    @Test
    fun epochScalingAndDateOnlyFallbackAreUnchanged() {
        val instant = Instant.parse("2026-12-01T00:00:00Z").toEpochMilli()
        val items = listOf(
            // Seconds-scale epoch is multiplied by 1000, as before.
            file("/epoch-seconds.bin", (instant / 1000).toString()),
            // Millis-scale epoch is used as-is, as before.
            file("/epoch-millis.bin", instant.toString()),
            // Date-only falls back to start of day UTC, as before.
            file("/date-only.bin", "2026-12-01"),
            file("/unknown.bin", "unknown"),
            file("/empty.bin", "  ")
        )
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(before = instant, after = instant), "https://a.example", items
        )
        assertEquals(
            listOf("/epoch-seconds.bin", "/epoch-millis.bin", "/date-only.bin"),
            matches.map { it.path }
        )
    }

    @Test
    fun unusualValidShapesStillUseTheOriginalFallback() {
        // Offset with seconds is outside the strict subset and must keep
        // working through OffsetDateTime.parse.
        val instant = Instant.parse("2026-12-01T06:59:30Z").toEpochMilli()
        val items = listOf(file("/offset-seconds.bin", "2026-12-01T10:00:00+03:00:30"))
        val matches = OrganizationRuleEngine.matchingFiles(
            rule(before = instant, after = instant), "https://a.example", items
        )
        assertEquals(listOf("/offset-seconds.bin"), matches.map { it.path })
    }
}
