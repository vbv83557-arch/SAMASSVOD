package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TrTextsCloseTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Suppress("UNCHECKED_CAST")
    private fun map(name: String): Map<String, String> {
        val field = Tr::class.java.getDeclaredField(name)
        field.isAccessible = true
        return field.get(Tr) as Map<String, String>
    }

    @Test fun applyButtonIsLocalizedInBothLanguages() {
        LanguageManager.set(context, "ar")
        assertEquals("تطبيق", Tr.text(context, "apply"))
        LanguageManager.set(context, "en")
        assertEquals("Apply", Tr.text(context, "apply"))
    }

    @Test fun everyKeyResolvesToTextNotTheRawKey() {
        val keys = map("ar").keys + map("moreAr").keys
        LanguageManager.set(context, "ar")
        keys.forEach { key ->
            assertTrue("ar:$key", Tr.text(context, key).isNotBlank())
            assertTrue("ar:$key", Tr.text(context, key) != key)
        }
        LanguageManager.set(context, "en")
        keys.forEach { key ->
            assertTrue("en:$key", Tr.text(context, key).isNotBlank())
            assertTrue("en:$key", Tr.text(context, key) != key)
        }
    }

    @Test fun arabicAndEnglishMapsStayInParityWithoutShadowing() {
        assertEquals(map("ar").keys, map("en").keys)
        assertEquals(map("moreAr").keys, map("moreEn").keys)
        assertTrue(map("ar").keys.intersect(map("moreAr").keys).isEmpty())
        assertTrue(map("en").keys.intersect(map("moreEn").keys).isEmpty())
    }

    @Test fun sectionLabelsResolveInBothLanguages() {
        LanguageManager.set(context, "ar")
        Sections.values().forEach { section ->
            assertTrue(section.key, Tr.text(context, section.key) != section.key)
        }
        LanguageManager.set(context, "en")
        Sections.values().forEach { section ->
            assertTrue(section.key, Tr.text(context, section.key) != section.key)
        }
    }
}
