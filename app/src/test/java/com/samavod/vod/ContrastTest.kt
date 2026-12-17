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

@RunWith(RobolectricTestRunner::class)
class ContrastTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() =
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun reset() { prefs.edit().clear().commit(); Ds.contrast = false }
    @After fun clear() { prefs.edit().clear().commit(); Ds.contrast = false }

    @Test fun defaultsOffAndSetPersistsAndSyncsDs() {
        assertFalse(Contrast.enabled(context))
        Contrast.set(context, true)
        assertTrue(Contrast.enabled(context))
        assertTrue(Ds.contrast)
        assertTrue(SettingsRepository(context).read().highContrast)
        Contrast.set(context, false)
        assertFalse(Contrast.enabled(context))
        assertFalse(Ds.contrast)
    }

    @Test fun loadReflectsExternallyRestoredValue() {
        // e.g. a backup restore writes the key behind the running process.
        prefs.edit().putBoolean(SettingsRepository.KEY_HIGH_CONTRAST, true).commit()
        Contrast.load(context)
        assertTrue(Ds.contrast)
    }

    @Test fun corruptedTypeFallsBackInsteadOfThrowing() {
        // Raw getBoolean threw ClassCastException here, on the startup theme path.
        prefs.edit().putInt(SettingsRepository.KEY_HIGH_CONTRAST, 1).commit()
        assertFalse(Contrast.enabled(context))
        Contrast.load(context)
        assertFalse(Ds.contrast)
        assertEquals(false, SettingsRepository(context).highContrast())
    }
}
