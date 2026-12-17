package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRestoreValuePolicyTest {
    @Test fun booleansRequireRealBoolean() {
        assertEquals(true, SettingsRestoreValuePolicy.booleanValue(true))
        assertEquals(false, SettingsRestoreValuePolicy.booleanValue(false))
        // These coerced to false via optBoolean, silently disabling e.g.
        // confirm_before_delete after a restore.
        assertNull(SettingsRestoreValuePolicy.booleanValue(0))
        assertNull(SettingsRestoreValuePolicy.booleanValue("yes"))
        assertNull(SettingsRestoreValuePolicy.booleanValue("true"))
        assertNull(SettingsRestoreValuePolicy.booleanValue(null))
    }
    @Test fun stringsRequireRealString() {
        assertEquals("en", SettingsRestoreValuePolicy.stringValue("en"))
        assertNull(SettingsRestoreValuePolicy.stringValue(1))
        assertNull(SettingsRestoreValuePolicy.stringValue(true))
        assertNull(SettingsRestoreValuePolicy.stringValue(null))
    }
    @Test fun numbersRequireFiniteIntegralWhereNeeded() {
        assertEquals(100, SettingsRestoreValuePolicy.intValue(100))
        assertEquals(100, SettingsRestoreValuePolicy.intValue(100.0))
        assertNull(SettingsRestoreValuePolicy.intValue(100.5))
        assertNull(SettingsRestoreValuePolicy.intValue("100"))
        assertNull(SettingsRestoreValuePolicy.intValue(Double.NaN))
        assertEquals(1.2, SettingsRestoreValuePolicy.doubleValue(1.2)!!, 0.0)
        assertNull(SettingsRestoreValuePolicy.doubleValue("1.2"))
        assertNull(SettingsRestoreValuePolicy.doubleValue(Double.POSITIVE_INFINITY))
    }
    @Test fun longsRejectFractionalAndWrongTypes() {
        assertEquals(86_400_000L, SettingsRestoreValuePolicy.longValue(86_400_000L))
        assertEquals(86_400_000L, SettingsRestoreValuePolicy.longValue(86_400_000))
        assertNull(SettingsRestoreValuePolicy.longValue(1.5))
        assertNull(SettingsRestoreValuePolicy.longValue("86400000"))
        assertNull(SettingsRestoreValuePolicy.longValue(null))
    }
}
