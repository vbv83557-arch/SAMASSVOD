package com.samavod.vod

import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Final contrast guard: every Ds text color must keep WCAG AA contrast
 * (>= 4.5:1) on every surface (bg/card/cardAlt/subtle) in dark, light
 * and high-contrast modes, and filled buttons must keep AA for their
 * label color.
 */
class DsContrastFinalTest {
    private var savedDark = true
    private var savedContrast = false

    @Before
    fun saveMode() {
        savedDark = Ds.dark
        savedContrast = Ds.contrast
    }

    @After
    fun restoreMode() {
        Ds.dark = savedDark
        Ds.contrast = savedContrast
    }

    private fun luminance(color: Int): Double {
        fun channel(value: Int): Double {
            val c = value / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        val r = channel((color shr 16) and 0xFF)
        val g = channel((color shr 8) and 0xFF)
        val b = channel(color and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun ratio(foreground: Int, background: Int): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun assertMode(name: String, dark: Boolean, contrast: Boolean) {
        Ds.dark = dark
        Ds.contrast = contrast
        val surfaces = listOf(
            "bg" to Ds.bg(),
            "card" to Ds.card(),
            "cardAlt" to Ds.cardAlt(),
            "subtle" to Ds.subtle()
        )
        val texts = listOf(
            "ink" to Ds.ink(),
            "muted" to Ds.muted(),
            "teal" to Ds.teal(),
            "brand" to Ds.brand(),
            "danger" to Ds.danger(),
            "success" to Ds.success()
        )
        for ((textName, text) in texts) {
            for ((surfaceName, surface) in surfaces) {
                val value = ratio(text, surface)
                assertTrue(
                    "$name: $textName on $surfaceName is $value, below AA 4.5",
                    value >= 4.5
                )
            }
        }
    }

    @Test
    fun darkModeTextColorsMeetAaOnEverySurface() = assertMode("dark", dark = true, contrast = false)

    @Test
    fun lightModeTextColorsMeetAaOnEverySurface() = assertMode("light", dark = false, contrast = false)

    @Test
    fun contrastModeTextColorsMeetAaOnEverySurface() = assertMode("contrast", dark = false, contrast = true)

    @Test
    fun filledButtonLabelsMeetAa() {
        // White label on the danger fill.
        assertTrue(ratio(0xFFFFFFFF.toInt(), Ds.dangerBg()) >= 4.5)
        // Dark label on the brand primary fill.
        assertTrue(ratio(0xFF102A24.toInt(), Ds.BRAND) >= 4.5)
        // Active chip label: dark on teal in dark/contrast, white in light.
        Ds.dark = true; Ds.contrast = false
        assertTrue(ratio(0xFF102A24.toInt(), Ds.teal()) >= 4.5)
        Ds.dark = false; Ds.contrast = true
        assertTrue(ratio(0xFF102A24.toInt(), Ds.teal()) >= 4.5)
        Ds.dark = false; Ds.contrast = false
        assertTrue(ratio(0xFFFFFFFF.toInt(), Ds.teal()) >= 4.5)
    }
}
