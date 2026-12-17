package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsNumericValuePolicyTest {
    @Test fun exactIntegralValuesStayAcceptedAcrossTypes() {
        assertEquals(150, SettingsNumericValuePolicy.intValue(150))
        assertEquals(150, SettingsNumericValuePolicy.intValue(150L))
        assertEquals(150, SettingsNumericValuePolicy.intValue(150f))
        assertEquals(-5, SettingsNumericValuePolicy.intValue(-5L))
        assertEquals(86_400_000L, SettingsNumericValuePolicy.longValue(86_400_000))
        assertEquals(86_400_000L, SettingsNumericValuePolicy.longValue(86_400_000f))
    }

    @Test fun overflowDoesNotWrapOntoPlausibleValues() {
        // 2^32+150 would wrap to 150 and 2^32+60 to 60 via Number.toInt().
        assertNull(SettingsNumericValuePolicy.intValue(4_294_967_446L))
        assertNull(SettingsNumericValuePolicy.intValue(4_294_967_356L))
        assertNull(SettingsNumericValuePolicy.intValue(Int.MAX_VALUE.toLong() + 1))
        assertNull(SettingsNumericValuePolicy.intValue(Int.MIN_VALUE.toLong() - 1))
    }

    @Test fun fractionsDoNotTruncateOntoSupportedValues() {
        assertNull(SettingsNumericValuePolicy.intValue(150.9f))
        // Would truncate onto the daily scheduled-backup interval.
        assertNull(SettingsNumericValuePolicy.longValue(86_400_000.5))
        assertNull(SettingsNumericValuePolicy.longValue(Float.NaN))
        assertNull(SettingsNumericValuePolicy.intValue(Double.POSITIVE_INFINITY))
    }

    @Test fun wrongTypesAndAbsenceFallBack() {
        assertNull(SettingsNumericValuePolicy.intValue("150"))
        assertNull(SettingsNumericValuePolicy.longValue("daily"))
        assertNull(SettingsNumericValuePolicy.intValue(true))
        assertNull(SettingsNumericValuePolicy.intValue(null))
        assertNull(SettingsNumericValuePolicy.longValue(null))
    }
}
