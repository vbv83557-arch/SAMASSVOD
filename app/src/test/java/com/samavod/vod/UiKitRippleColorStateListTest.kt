package com.samavod.vod

import android.graphics.drawable.RippleDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UiKitRippleColorStateListTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun rippleListsAreSharedPerColour() {
        assertSame(UiKit.rippleColorStateList(true), UiKit.rippleColorStateList(true))
        assertSame(UiKit.rippleColorStateList(false), UiKit.rippleColorStateList(false))
        assertNotSame(UiKit.rippleColorStateList(true), UiKit.rippleColorStateList(false))
    }

    @Test fun coloursMatchTheOldConstants() {
        assertEquals(0x44FFFFFF, UiKit.rippleColorStateList(true).defaultColor)
        assertEquals(0x22000000, UiKit.rippleColorStateList(false).defaultColor)
    }

    @Test fun buttonsStillGetTheirOwnRippleDrawable() {
        // Only the immutable colour list is shared; each view keeps its own
        // drawable (bounds/theme), exactly as before.
        val first = UiKit.button(context, "أ", primary = true) {}
        val second = UiKit.button(context, "ب", primary = true) {}
        val chip = UiKit.chip(context, "ج") {}
        assertTrue(first.background is RippleDrawable)
        assertTrue(second.background is RippleDrawable)
        assertTrue(chip.background is RippleDrawable)
        assertNotSame(first.background, second.background)
    }
}
