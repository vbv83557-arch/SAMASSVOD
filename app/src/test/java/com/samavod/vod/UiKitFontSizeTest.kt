package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UiKitFontSizeTest {
    @Test fun smallTextIsRaisedToMinimum() {
        val previousScale = UiKit.textScale
        UiKit.textScale = 1f
        try {
        val context = RuntimeEnvironment.getApplication()
        val scaledDensity = context.resources.displayMetrics.scaledDensity
        val view = UiKit.text(context, "بيانات", 10f)
        assertEquals(UiKit.MIN_TEXT_SIZE_SP * scaledDensity, view.textSize, 0.01f)
        } finally { UiKit.textScale = previousScale }
    }

    @Test fun normalTextKeepsItsSize() {
        val context = RuntimeEnvironment.getApplication()
        val scaledDensity = context.resources.displayMetrics.scaledDensity
        val view = UiKit.text(context, "عنوان", 18f)
        assertTrue(view.textSize >= 18f * scaledDensity - 0.01f)
    }
}
