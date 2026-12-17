package com.samavod.vod

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA guard: danger text and the danger button stay at >= 4.5:1. */
class DsDangerContrastTest {
    private fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val srgb = ((color shr shift) and 0xFF) / 255.0
            return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = max(luminance(a), luminance(b)) to min(luminance(a), luminance(b))
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun dangerTextOnDarkSurfacesMeetsAa() {
        // Ds dark bg/card/cardAlt/subtle plus high-contrast card shades.
        val surfaces = listOf(Ds.BG, Ds.SURFACE, Ds.SURFACE_2, 0xFF000000.toInt(), 0xFF101010.toInt(), 0xFF161616.toInt())
        surfaces.forEach { assertTrue("RED on %08X".format(it), contrast(Ds.RED, it) >= 4.5) }
    }

    @Test fun dangerTextOnLightSurfacesMeetsAa() {
        // Ds light bg/card/cardAlt/subtle.
        val surfaces = listOf(0xFFF6F3EA.toInt(), 0xFFFFFFFF.toInt(), 0xFFEDF5F1.toInt(), 0xFFEAF3EF.toInt())
        surfaces.forEach { assertTrue("DANGER_BG on %08X".format(it), contrast(Ds.DANGER_BG, it) >= 4.5) }
    }

    @Test fun whiteTextOnDangerButtonMeetsAa() {
        assertTrue(contrast(0xFFFFFFFF.toInt(), Ds.DANGER_BG) >= 4.5)
    }

    @Test fun dangerFollowsTheme() {
        val (dark, contrastMode) = Ds.dark to Ds.contrast
        try {
            Ds.dark = true; Ds.contrast = false; assertEquals(Ds.RED, Ds.danger())
            Ds.dark = false; Ds.contrast = true; assertEquals(Ds.RED, Ds.danger())
            Ds.dark = false; Ds.contrast = false; assertEquals(Ds.RED_LIGHT, Ds.danger())
        } finally {
            Ds.dark = dark; Ds.contrast = contrastMode
        }
    }
}
