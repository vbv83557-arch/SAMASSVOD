package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsActivityLifecycleTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() {
        prefs.edit().clear().commit()
    }

    @After fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    @Test fun persistedAppearanceAndDisplaySettingsAreAppliedAfterActivityRecreation() {
        val repository = SettingsRepository(context)
        repository.setThemeMode(ThemeMode.LIGHT, systemDark = false)
        repository.setTextScale(1.3f)
        repository.setIconScale(0.8f)
        repository.setPageSize(200)
        repository.setAnimationsEnabled(false)
        repository.setHighContrast(true)

        val first = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertFalse(Ds.dark)
        assertTrue(Ds.contrast)
        assertEquals(1.3f, UiKit.textScale, 0f)
        assertEquals(0.8f, UiKit.iconScale, 0f)
        assertEquals(200, UiKit.pageSize)
        assertFalse(UiKit.animationsEnabled)
        first.pause().stop().destroy()

        val recreated = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertFalse(Ds.dark)
        assertTrue(Ds.contrast)
        assertEquals(1.3f, UiKit.textScale, 0f)
        assertEquals(0.8f, UiKit.iconScale, 0f)
        assertEquals(200, UiKit.pageSize)
        assertFalse(UiKit.animationsEnabled)
        recreated.pause().stop().destroy()
    }
}
