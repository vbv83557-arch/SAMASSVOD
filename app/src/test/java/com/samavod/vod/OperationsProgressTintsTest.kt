package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OperationsProgressTintsTest {
    @Test fun sameColorSharesOneTintList() {
        // Every render of every card with this status color must reuse the
        // one shared instance instead of allocating a fresh list per card.
        assertSame(
            OperationsProgressTints.of(Ds.BRAND),
            OperationsProgressTints.of(Ds.BRAND)
        )
    }

    @Test fun differentColorsGetDifferentTintListsWithExactValues() {
        val brand = OperationsProgressTints.of(Ds.BRAND)
        val red = OperationsProgressTints.of(Ds.RED)
        assertNotSame(brand, red)
        assertEquals(Ds.BRAND, brand.defaultColor)
        assertEquals(Ds.RED, red.defaultColor)
    }

    @Test fun themeVariantColorsAreKeyedByValue() {
        // cardOutline() varies with dark/contrast; keying by the color
        // value means each variant keeps its own exact list and returning
        // to a previous theme reuses its entry.
        val dark = Ds.dark
        val contrast = Ds.contrast
        try {
            Ds.dark = true; Ds.contrast = false
            val darkOutline = OperationsProgressTints.of(Ds.cardOutline())
            Ds.dark = false
            val lightOutline = OperationsProgressTints.of(Ds.cardOutline())
            assertNotSame(darkOutline, lightOutline)
            Ds.dark = true
            assertSame(darkOutline, OperationsProgressTints.of(Ds.cardOutline()))
        } finally {
            Ds.dark = dark
            Ds.contrast = contrast
        }
    }
}
