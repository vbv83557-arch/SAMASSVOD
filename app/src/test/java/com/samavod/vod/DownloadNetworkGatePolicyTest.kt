package com.samavod.vod

import android.content.Context
import com.samavod.vod.DownloadNetworkGatePolicy.Decision
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DownloadNetworkGatePolicyTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() =
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    @Before fun reset() { prefs.edit().clear().commit() }
    @After fun clear() { prefs.edit().clear().commit() }

    @Test fun anyPolicyAlwaysAllows() {
        assertEquals(Decision.ALLOW,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.ANY, true))
        assertEquals(Decision.ALLOW,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.ANY, false))
        assertEquals(Decision.ALLOW,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.ANY, null))
    }

    @Test fun unmeteredOnlyAllowsOnlyKnownUnmetered() {
        assertEquals(Decision.ALLOW,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.UNMETERED_ONLY, false))
        assertEquals(Decision.BLOCK_METERED,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.UNMETERED_ONLY, true))
        // Unknown must not silently spend metered data.
        assertEquals(Decision.BLOCK_UNKNOWN_NETWORK,
            DownloadNetworkGatePolicy.decide(DownloadNetworkPolicy.UNMETERED_ONLY, null))
    }

    @Test fun messagesExistOnlyWhenBlockedAndAreBilingual() {
        assertNull(DownloadNetworkGatePolicy.message(Decision.ALLOW, rtl = true))
        assertTrue(DownloadNetworkGatePolicy.message(Decision.BLOCK_METERED, rtl = true)!!
            .contains("محدودة"))
        assertTrue(DownloadNetworkGatePolicy.message(Decision.BLOCK_METERED, rtl = false)!!
            .contains("metered"))
        assertTrue(DownloadNetworkGatePolicy.message(Decision.BLOCK_UNKNOWN_NETWORK, rtl = false)!!
            .contains("could not be verified"))
    }

    @Test fun freshReaderDefaultsToAnyAndSeesTogglesImmediately() {
        val repo = SettingsRepository(context)
        assertEquals(DownloadNetworkPolicy.ANY, repo.downloadNetworkPolicy())
        repo.setDownloadNetworkPolicy(DownloadNetworkPolicy.UNMETERED_ONLY)
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY, repo.downloadNetworkPolicy())
        repo.setDownloadNetworkPolicy(DownloadNetworkPolicy.ANY)
        assertEquals(DownloadNetworkPolicy.ANY, repo.downloadNetworkPolicy())
    }

    @Test fun corruptedStoredValueFailsClosedToUnmetered() {
        prefs.edit().putInt(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY, 7).commit()
        assertEquals(DownloadNetworkPolicy.UNMETERED_ONLY,
            SettingsRepository(context).downloadNetworkPolicy())
    }
}
