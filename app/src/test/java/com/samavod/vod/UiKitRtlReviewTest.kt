package com.samavod.vod

import android.view.Gravity
import android.view.View
import android.widget.EditText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
class UiKitRtlReviewTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun primitivesResolveParagraphDirectionFromContent() {
        assertEquals(
            View.TEXT_DIRECTION_FIRST_STRONG,
            UiKit.text(context, "عنوان").textDirection
        )
        assertEquals(
            View.TEXT_DIRECTION_FIRST_STRONG,
            UiKit.text(context, "/Movies/Action").textDirection
        )
        assertEquals(
            View.TEXT_DIRECTION_FIRST_STRONG,
            UiKit.button(context, "نسخ") {}.textDirection
        )
        assertEquals(
            View.TEXT_DIRECTION_FIRST_STRONG,
            UiKit.dangerButton(context, "حذف") {}.textDirection
        )
        assertEquals(
            View.TEXT_DIRECTION_FIRST_STRONG,
            UiKit.chip(context, "الكل") {}.textDirection
        )
    }

    @Test
    fun styledInputStartsAtLayoutStartWithContentDirection() {
        val input = EditText(context)
        UiKit.styleInput(input)
        assertEquals(View.TEXT_DIRECTION_FIRST_STRONG, input.textDirection)
        assertEquals(Gravity.START or Gravity.CENTER_VERTICAL, input.gravity)
    }

    @Test
    fun largeArabicTitlesKeepLetterJoining() {
        // Negative letter spacing disconnects Arabic cursive joining, so it
        // must only apply to non-Arabic large text.
        assertEquals(0f, UiKit.text(context, "مدير الملفات", 22f).letterSpacing, 0f)
        assertEquals(0f, UiKit.text(context, "غير متاح", 20f).letterSpacing, 0f)
        assertEquals(-0.015f, UiKit.text(context, "SAMAVOD", 20f).letterSpacing, 0f)
        assertEquals(0f, UiKit.text(context, "SAMAVOD", 15f).letterSpacing, 0f)
    }
}
