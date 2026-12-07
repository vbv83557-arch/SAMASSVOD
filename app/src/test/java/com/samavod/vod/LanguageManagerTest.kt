package com.samavod.vod

import android.content.Context
import android.view.View
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LanguageManagerTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun arabicAndEnglishLocalesApplyMatchingLayoutDirection() {
        LanguageManager.set(context,"ar")
        assertTrue(LanguageManager.rtl(context))
        assertEquals(View.LAYOUT_DIRECTION_RTL,LanguageManager.localized(context).resources.configuration.layoutDirection)

        LanguageManager.set(context,"en")
        assertFalse(LanguageManager.rtl(context))
        assertEquals(View.LAYOUT_DIRECTION_LTR,LanguageManager.localized(context).resources.configuration.layoutDirection)
    }
}
