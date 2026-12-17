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
class SettingsCacheDirectReadTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun resetPreferences() { prefs.edit().clear().commit() }
    @After fun clearPreferences() { prefs.edit().clear().commit() }

    @Test fun defaultsMatchFullRead() {
        val repository = SettingsRepository(context)
        assertTrue(repository.cacheEnabled())
        assertEquals(
            SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES * 60_000L,
            repository.cacheTtlMillis()
        )
    }

    @Test fun storedValuesAndDirectWritesAreReflected() {
        val repository = SettingsRepository(context)
        repository.setCacheEnabled(false)
        repository.setCacheTtlMinutes(30)
        assertFalse(repository.cacheEnabled())
        assertEquals(30 * 60_000L, repository.cacheTtlMillis())
        prefs.edit().putBoolean(SettingsRepository.KEY_CACHE_ENABLED, true).commit()
        assertTrue(repository.cacheEnabled())
    }

    @Test fun wrongTypedValuesKeepReadFallbacksAndNumericCoercion() {
        prefs.edit()
            .putString(SettingsRepository.KEY_CACHE_ENABLED, "no")
            .putLong(SettingsRepository.KEY_CACHE_TTL_MINUTES, 45L)
            .commit()
        val repository = SettingsRepository(context)
        assertFalse(repository.cacheEnabled())
        assertEquals(45 * 60_000L, repository.cacheTtlMillis())
        prefs.edit().putString(SettingsRepository.KEY_CACHE_TTL_MINUTES, "soon").commit()
        assertEquals(
            SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES * 60_000L,
            repository.cacheTtlMillis()
        )
    }
}
