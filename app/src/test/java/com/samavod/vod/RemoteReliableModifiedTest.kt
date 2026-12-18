package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ported from the blocked reliable-modified-fastpath patch. Adaptation,
 * documented in NOTES.md: the patch's private isStrictIsoModified duplicate
 * is not re-added; the fast path reuses the already-merged
 * [StrictIsoModified.parseMillisOrNull], so the strict-shape assertions
 * below target that helper (non-null = proven, null = not proven) with
 * exactly the patch's cases. Every reliable/unreliable expectation from
 * the patch is kept verbatim.
 */
class RemoteReliableModifiedTest {
    @Test fun commonOpenListShapesAreReliable() {
        assertTrue(reliableModifiedValue("2026-12-01T00:00:00Z"))
        assertTrue(reliableModifiedValue("2026-12-01T10:20:30+03:00"))
        assertTrue(reliableModifiedValue("2026-12-01T10:20:30.123456789-05:30"))
        assertTrue(reliableModifiedValue("2024-02-29T23:59:59Z"))
        assertTrue(reliableModifiedValue("2026-12-01T00:00:00+18:00"))
        assertTrue(reliableModifiedValue(" 2026-12-01T00:00:00Z "))
        assertTrue(reliableModifiedValue("1735689600"))
    }

    @Test fun strictFastCheckOnlyProvesTheCommonShape() {
        assertNotNull(StrictIsoModified.parseMillisOrNull("2026-12-01T00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01T00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01 00:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01T00:00:00"))
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01T00:00:00.1234567890Z"))
    }

    @Test fun unreliableValuesStayUnreliable() {
        assertFalse(reliableModifiedValue(""))
        assertFalse(reliableModifiedValue("0"))
        assertFalse(reliableModifiedValue("null"))
        assertFalse(reliableModifiedValue("-5"))
        assertFalse(reliableModifiedValue("unknown"))
        assertFalse(reliableModifiedValue("2026-12-01"))
        assertFalse(reliableModifiedValue("2023-02-29T00:00:00Z"))
        assertFalse(reliableModifiedValue("2026-13-01T00:00:00Z"))
        // 24:00 and a leap-second :60 are NOT here: the original
        // Instant/OffsetDateTime fallback (SMART resolver) has always
        // accepted both by rolling over, and this port must keep the
        // result identical for every input; see the test below.
        assertFalse(reliableModifiedValue("2026-12-01T00:00:00+18:01"))
        assertFalse(reliableModifiedValue("2026-12-01T00:00:00+19:00"))
    }

    @Test fun smartResolverRolloversKeepTheOldSemantics() {
        // StrictIsoModified proves neither shape (hour > 23 / second > 59
        // return null), so both reach the original fallback parse, whose
        // SMART resolver rolls 24:00 to the next midnight and adjusts a
        // leap second -- exactly what main did before this port.
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01T24:00:00Z"))
        assertNull(StrictIsoModified.parseMillisOrNull("2026-12-01T00:00:60Z"))
        assertTrue(reliableModifiedValue("2026-12-01T24:00:00Z"))
        assertTrue(reliableModifiedValue("2026-12-01T00:00:60Z"))
    }

    @Test fun epochSpellingsKeepTheOldSemantics() {
        // Trim + toLongOrNull ran before any ISO attempt in the old code too.
        assertTrue(reliableModifiedValue(" 1735689600 "))
        assertTrue(reliableModifiedValue("+1735689600"))
        assertFalse(reliableModifiedValue("-0"))
        assertFalse(reliableModifiedValue("0.5"))
    }
}
