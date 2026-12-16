package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Guards language(): the direct read must agree with read().language. */
@RunWith(RobolectricTestRunner::class)
class SettingsLanguageDirectReadTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun defaultsAndStoredValuesMatchFullRead() {
        val repository = SettingsRepository(context)
        assertEquals("ar", repository.language())
        assertEquals(repository.read().language, repository.language())
        assertTrue(LanguageManager.rtl(context))

        repository.setLanguage("en")
        assertEquals("en", repository.language())
        assertEquals(repository.read().language, repository.language())
        assertEquals("en", LanguageManager.current(context))
        assertFalse(LanguageManager.rtl(context))

        // Direct writes are normalized by the same policy as read().
        prefs.edit().putString(SettingsRepository.KEY_LANGUAGE, " EN ").commit()
        assertEquals("en", repository.language())
        prefs.edit().putString(SettingsRepository.KEY_LANGUAGE, "fr").commit()
        assertEquals("ar", repository.language())
        assertEquals(repository.read().language, repository.language())
    }

    @Test fun wrongTypedStoredValueFallsBackLikeFullRead() {
        val repository = SettingsRepository(context)
        prefs.edit().putInt(SettingsRepository.KEY_LANGUAGE, 7).commit()
        assertEquals("ar", repository.language())
        assertEquals(repository.read().language, repository.language())
        assertEquals("ar", LanguageManager.current(context))
    }
}
