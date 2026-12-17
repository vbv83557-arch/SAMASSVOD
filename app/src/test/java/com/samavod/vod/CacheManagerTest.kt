package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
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

    @Test fun disabledCacheBypassesReadsAndWritesWithoutDeletingEntries() {
        val database=ScanDatabase(context)
        val manager=CacheManager(context,database)
        manager.put("account:test:/","cached listing")
        assertEquals("cached listing",manager.get("account:test:/"))

        SettingsRepository(context).setCacheEnabled(false)
        assertNull(manager.get("account:test:/"))
        assertNull(manager.getStale("account:test:/"))
        manager.put("account:test:/other","must not be stored")

        SettingsRepository(context).setCacheEnabled(true)
        // Disabling is a bypass, not a destructive clear.
        assertEquals("cached listing",manager.get("account:test:/"))
        assertNull(manager.get("account:test:/other"))
        database.close()
    }

    @Test fun explicitTtlIsClampedInsteadOfOverflowingOrExpiringInstantly() {
        val database=ScanDatabase(context)
        val manager=CacheManager(context,database)
        val before=System.currentTimeMillis()
        manager.put("account:test:/huge","value",Long.MAX_VALUE)
        manager.put("account:test:/tiny","value",Long.MIN_VALUE)
        val prefs=context.getSharedPreferences("samavod_cache",Context.MODE_PRIVATE)
        val huge=org.json.JSONObject(prefs.getString("account:test:/huge",null)!!).getLong("expires")
        val tiny=org.json.JSONObject(prefs.getString("account:test:/tiny",null)!!).getLong("expires")
        assertTrue(huge in (before+23L*60*60*1000)..(before+25L*60*60*1000))
        assertTrue(tiny>before)
        assertEquals("value",manager.get("account:test:/tiny"))
        assertFalse(manager.cacheSizeBytes()==0L)
        database.close()
    }

    @Test fun shorteningLifetimeExpiresAlreadyStoredEntries() {
        val database=ScanDatabase(context)
        val manager=CacheManager(context,database)
        val prefs=context.getSharedPreferences("samavod_cache",Context.MODE_PRIVATE)
        val now=System.currentTimeMillis()
        // Stored 10 minutes ago with a long baked-in expiry, as written when
        // the lifetime setting was 60 minutes.
        prefs.edit().putString("account:test:/old",org.json.JSONObject()
            .put("value","cached listing").put("stored",now-10*60_000L)
            .put("expires",now+50*60_000L).toString()).commit()
        SettingsRepository(context).setCacheTtlMinutes(60)
        assertEquals("cached listing",manager.get("account:test:/old"))
        // Shortening the setting takes effect on the stored entry too, and
        // the expired entry is evicted instead of lingering.
        SettingsRepository(context).setCacheTtlMinutes(2)
        assertNull(manager.get("account:test:/old"))
        assertNull(prefs.getString("account:test:/old",null))
        database.close()
    }

    @Test fun lengtheningLifetimeDoesNotResurrectExpiredEntries() {
        val database=ScanDatabase(context)
        val manager=CacheManager(context,database)
        val prefs=context.getSharedPreferences("samavod_cache",Context.MODE_PRIVATE)
        val now=System.currentTimeMillis()
        prefs.edit().putString("account:test:/dead",org.json.JSONObject()
            .put("value","cached listing").put("stored",now-10*60_000L)
            .put("expires",now-8*60_000L).toString()).commit()
        SettingsRepository(context).setCacheTtlMinutes(1440)
        assertNull(manager.get("account:test:/dead"))
        database.close()
    }
}
