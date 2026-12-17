package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TrDeleteConfirmationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun arabicDeleteConfirmationStatesItCannotBeUndone() {
        LanguageManager.set(context, "ar")
        val message = Tr.text(context, "confirmDelete")
        assertTrue(message.contains("حذف الملفات المحددة نهائيًا"))
        assertTrue(message.contains("لا يمكن التراجع"))
    }

    @Test fun englishDeleteConfirmationStatesItCannotBeUndone() {
        LanguageManager.set(context, "en")
        val message = Tr.text(context, "confirmDelete")
        assertTrue(message.contains("Permanently delete the selected files"))
        assertTrue(message.contains("cannot be undone"))
    }
}
