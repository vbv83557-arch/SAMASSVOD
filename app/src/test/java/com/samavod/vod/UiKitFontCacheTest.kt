package com.samavod.vod

import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UiKitFontCacheTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun fontIsLoadedOnceAndShared() {
        // Whether the Cairo asset loads or the sans-serif fallback is used,
        // every caller must receive the one cached instance instead of a
        // fresh createFromAsset parse per view.
        assertSame(UiKit.font(context), UiKit.font(context))
    }

    @Test fun normalTextSharesTheCachedFont() {
        val first = UiKit.text(context, "أول")
        val second = UiKit.text(context, "ثانٍ")
        assertSame(UiKit.font(context), first.typeface)
        assertSame(first.typeface, second.typeface)
    }

    @Test fun boldViewsShareOneBoldDerivation() {
        val button = UiKit.button(context, "حفظ") {}
        val chip = UiKit.chip(context, "الكل") {}
        val boldText = UiKit.text(context, "عنوان", bold = true)
        assertSame(button.typeface, chip.typeface)
        assertSame(button.typeface, boldText.typeface)
    }
}
