package com.samavod.vod

import java.math.BigDecimal
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Numeric boundaries of the type-strict restore readers beyond
 * SettingsRestoreValuePolicyTest: a restored backup must never turn an
 * out-of-range or wrong-typed value into a silently different setting
 * (e.g. a disabled delete confirmation or a wrapped limit).
 */
class SettingsRestoreValueBoundaryTest {

    @Test
    fun intAcceptsExactIntRangeFromEveryNumberType() {
        assertEquals(Int.MAX_VALUE, SettingsRestoreValuePolicy.intValue(Int.MAX_VALUE))
        assertEquals(Int.MIN_VALUE, SettingsRestoreValuePolicy.intValue(Int.MIN_VALUE))
        assertEquals(Int.MAX_VALUE, SettingsRestoreValuePolicy.intValue(2147483647.0))
        assertEquals(Int.MIN_VALUE, SettingsRestoreValuePolicy.intValue(-2147483648.0))
        assertEquals(Int.MAX_VALUE, SettingsRestoreValuePolicy.intValue(2147483647L))
        assertEquals(-7, SettingsRestoreValuePolicy.intValue((-7).toByte()))
        assertEquals(300, SettingsRestoreValuePolicy.intValue(300.toShort()))
        assertEquals(2, SettingsRestoreValuePolicy.intValue(2.0f))
        assertEquals(100, SettingsRestoreValuePolicy.intValue(BigInteger("100")))
        assertEquals(2, SettingsRestoreValuePolicy.intValue(BigDecimal("2.0")))
        assertEquals(0, SettingsRestoreValuePolicy.intValue(-0.0))
    }

    @Test
    fun intRejectsJustOutsideRangeInsteadOfWrapping() {
        assertNull(SettingsRestoreValuePolicy.intValue(2147483648.0))
        assertNull(SettingsRestoreValuePolicy.intValue(-2147483649.0))
        assertNull(SettingsRestoreValuePolicy.intValue(2147483648L))
        assertNull(SettingsRestoreValuePolicy.intValue(Long.MAX_VALUE))
        assertNull(SettingsRestoreValuePolicy.intValue(Long.MIN_VALUE))
        assertNull(SettingsRestoreValuePolicy.intValue(Double.MAX_VALUE))
        assertNull(SettingsRestoreValuePolicy.intValue(-Double.MAX_VALUE))
    }

    @Test
    fun intRejectsFractionalAndNonFiniteFromEveryNumberType() {
        assertNull(SettingsRestoreValuePolicy.intValue(100.0000001))
        assertNull(SettingsRestoreValuePolicy.intValue(-0.5))
        assertNull(SettingsRestoreValuePolicy.intValue(1.5f))
        assertNull(SettingsRestoreValuePolicy.intValue(Float.NaN))
        assertNull(SettingsRestoreValuePolicy.intValue(Float.POSITIVE_INFINITY))
        assertNull(SettingsRestoreValuePolicy.intValue(Double.NEGATIVE_INFINITY))
        assertNull(SettingsRestoreValuePolicy.intValue(BigDecimal("1.5")))
        // A magnitude beyond Double range reads as infinity and is rejected,
        // not truncated into a plausible-looking limit.
        assertNull(SettingsRestoreValuePolicy.intValue(BigInteger("1" + "0".repeat(400))))
    }

    @Test
    fun doubleAcceptsFiniteNumbersAndKeepsNegativeZero() {
        assertEquals(3.0, SettingsRestoreValuePolicy.doubleValue(3)!!, 0.0)
        assertEquals(3.0, SettingsRestoreValuePolicy.doubleValue(3L)!!, 0.0)
        assertEquals(1.5, SettingsRestoreValuePolicy.doubleValue(1.5f)!!, 0.0)
        assertEquals(2.5, SettingsRestoreValuePolicy.doubleValue(BigDecimal("2.5"))!!, 0.0)
        assertEquals(
            (-0.0).toRawBits(),
            SettingsRestoreValuePolicy.doubleValue(-0.0)!!.toRawBits()
        )
        assertNull(SettingsRestoreValuePolicy.doubleValue(Float.NaN))
        assertNull(SettingsRestoreValuePolicy.doubleValue(Float.NEGATIVE_INFINITY))
        assertNull(SettingsRestoreValuePolicy.doubleValue(BigInteger("1" + "0".repeat(400))))
    }

    @Test
    fun longAcceptsIntegralTypesAtTheirExtremes() {
        assertEquals(Long.MAX_VALUE, SettingsRestoreValuePolicy.longValue(Long.MAX_VALUE))
        assertEquals(Long.MIN_VALUE, SettingsRestoreValuePolicy.longValue(Long.MIN_VALUE))
        assertEquals(-7L, SettingsRestoreValuePolicy.longValue((-7).toByte()))
        assertEquals(300L, SettingsRestoreValuePolicy.longValue(300.toShort()))
        assertEquals(2L, SettingsRestoreValuePolicy.longValue(2.0f))
        assertEquals(2L, SettingsRestoreValuePolicy.longValue(BigDecimal("2.0")))
        assertEquals(0L, SettingsRestoreValuePolicy.longValue(-0.0))
        // -2^63 is exactly representable as a Double and is Long.MIN_VALUE.
        assertEquals(
            Long.MIN_VALUE,
            SettingsRestoreValuePolicy.longValue(-9.223372036854776E18)
        )
    }

    @Test
    fun longRejectsFractionalNonFiniteAndWrongTypes() {
        assertNull(SettingsRestoreValuePolicy.longValue(-1.5))
        assertNull(SettingsRestoreValuePolicy.longValue(0.5f))
        assertNull(SettingsRestoreValuePolicy.longValue(Double.NaN))
        assertNull(SettingsRestoreValuePolicy.longValue(Double.POSITIVE_INFINITY))
        assertNull(SettingsRestoreValuePolicy.longValue(Double.NEGATIVE_INFINITY))
        assertNull(SettingsRestoreValuePolicy.longValue(BigDecimal("1.5")))
        assertNull(SettingsRestoreValuePolicy.longValue(BigInteger("1" + "0".repeat(400))))
        assertNull(SettingsRestoreValuePolicy.longValue(true))
        assertNull(SettingsRestoreValuePolicy.longValue(""))
    }

    @Test
    fun longFromOutOfRangeDoubleIsRejectedInsteadOfSaturating() {
        // A restored value at or beyond 2^63 (or below -2^63) is out of
        // Long range: null lets the caller use its default, where
        // toLong() alone would saturate to Long.MAX_VALUE/MIN_VALUE.
        assertNull(SettingsRestoreValuePolicy.longValue(9.223372036854776E18))
        assertNull(SettingsRestoreValuePolicy.longValue(1.0E19))
        assertNull(SettingsRestoreValuePolicy.longValue(-1.0E19))
        // The exact in-range edges still pass: -2^63 is Long.MIN_VALUE,
        // and the largest Double below 2^63 converts without saturation.
        assertEquals(
            Long.MIN_VALUE,
            SettingsRestoreValuePolicy.longValue(-9223372036854775808.0)
        )
        assertEquals(
            9223372036854774784L,
            SettingsRestoreValuePolicy.longValue(9223372036854774784.0)
        )
    }

    @Test
    fun booleanAndStringStayStrictAtTheEdges() {
        assertNull(SettingsRestoreValuePolicy.booleanValue(1))
        assertNull(SettingsRestoreValuePolicy.booleanValue(1.0))
        assertNull(SettingsRestoreValuePolicy.booleanValue("TRUE"))
        assertNull(SettingsRestoreValuePolicy.booleanValue(""))
        // Empty and blank strings are real strings: they pass through
        // untouched for the caller to judge, never coerced or trimmed here.
        assertEquals("", SettingsRestoreValuePolicy.stringValue(""))
        assertEquals("  en  ", SettingsRestoreValuePolicy.stringValue("  en  "))
        assertNull(SettingsRestoreValuePolicy.stringValue(StringBuilder("en")))
        assertNull(SettingsRestoreValuePolicy.stringValue('e'))
        assertNull(SettingsRestoreValuePolicy.stringValue(1.0))
    }
}
