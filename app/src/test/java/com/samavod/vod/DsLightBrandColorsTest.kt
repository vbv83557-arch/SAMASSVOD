package com.samavod.vod

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class DsLightBrandColorsTest {
    private var savedDark = true
    private var savedContrast = false

    @Before
    fun saveTheme() {
        savedDark = Ds.dark
        savedContrast = Ds.contrast
    }

    @After
    fun restoreTheme() {
        Ds.dark = savedDark
        Ds.contrast = savedContrast
    }

    private fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrastRatio(first: Int, second: Int): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    @Test
    fun lightShadesMeetWcagAaOnEveryLightSurface() {
        Ds.dark = false
        Ds.contrast = false
        val surfaces = listOf(Ds.bg(), Ds.card(), Ds.cardAlt(), Ds.subtle())
        for (color in listOf(Ds.brand(), Ds.danger(), Ds.success())) {
            for (surface in surfaces) {
                assertTrue(
                    "contrast ${contrastRatio(color, surface)} below 4.5",
                    contrastRatio(color, surface) >= 4.5
                )
            }
        }
        // White text on the light danger shade (danger button background).
        assertTrue(contrastRatio(0xFFFFFFFF.toInt(), Ds.danger()) >= 4.5)
    }

    @Test
    fun darkAndContrastKeepOriginalBrandColors() {
        Ds.dark = true
        Ds.contrast = false
        assertEquals(Ds.BRAND, Ds.brand())
        assertEquals(Ds.RED, Ds.danger())
        assertEquals(Ds.GREEN, Ds.success())

        Ds.dark = false
        Ds.contrast = true
        assertEquals(Ds.BRAND, Ds.brand())
        assertEquals(Ds.RED, Ds.danger())
        assertEquals(Ds.GREEN, Ds.success())
    }
}
