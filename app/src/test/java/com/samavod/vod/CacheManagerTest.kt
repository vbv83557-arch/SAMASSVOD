package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CacheManagerTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @After fun cleanup() {
        context.getSharedPreferences("samavod_cache",Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun cacheSizeAndClearAreScopedAwayFromAccountsAndSettings() {
        val cachePrefs=context.getSharedPreferences("samavod_cache",Context.MODE_PRIVATE)
        val settingsPrefs=context.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE)
        cachePrefs.edit().clear().commit()
        settingsPrefs.edit().putString(SettingsRepository.KEY_LANGUAGE,"en").commit()
        val database=ScanDatabase(context)
        database.saveSource("https://cache-test.example","")
        val accountCount=database.accounts().size
        val manager=CacheManager(context,database)
        manager.put("account:test:/","cached listing")
        assertTrue(manager.cacheSizeBytes()>0L)
        assertEquals("cached listing",manager.get("account:test:/"))

        manager.clear()

        assertNull(manager.get("account:test:/"))
        assertEquals(0L,manager.cacheSizeBytes())
        assertEquals("en",settingsPrefs.getString(SettingsRepository.KEY_LANGUAGE,null))
        assertEquals(accountCount,database.accounts().size)
        database.close()
    }
}
