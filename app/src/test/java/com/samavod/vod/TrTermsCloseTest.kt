package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TrTermsCloseTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun fileManagerSectionUsesScreenTitleTermInBothLanguages() {
        LanguageManager.set(context, "ar")
        assertEquals("مدير الملفات", Tr.text(context, Sections.FILE_MANAGER.key))

        LanguageManager.set(context, "en")
        assertEquals("File manager", Tr.text(context, Sections.FILE_MANAGER.key))
    }
}
