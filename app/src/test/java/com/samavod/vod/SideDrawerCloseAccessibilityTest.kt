package com.samavod.vod

import android.view.View
import android.view.ViewGroup
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en")
class SideDrawerCloseAccessibilityTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun closeButtonHasArabicContentDescription() {
        LanguageManager.set(context, "ar")
        assertTrue(descriptions(createDrawer()).contains("إغلاق القائمة الجانبية"))
    }

    @Test
    fun closeButtonHasEnglishContentDescription() {
        LanguageManager.set(context, "en")
        assertTrue(descriptions(createDrawer()).contains("Close side menu"))
    }

    private fun createDrawer(): View =
        SideDrawer(
            context = context,
            active = Sections.HOME,
            counts = { 0 },
            close = {},
            navigate = {}
        ).view()

    private fun descriptions(view: View): List<CharSequence> {
        val found = mutableListOf<CharSequence>()
        view.contentDescription?.let { found.add(it) }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) found.addAll(descriptions(view.getChildAt(i)))
        }
        return found
    }
}
