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
class CacheInvalidatePrefixesTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @After fun cleanup() {
        context.getSharedPreferences("samavod_cache", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun prefixesCoverExactAndDescendantListingsOnce() {
        assertEquals(
            listOf("acc|/a|", "acc|/a/", "acc|/a/b|", "acc|/a/b/", "acc|/|"),
            cacheInvalidationPrefixes("acc", listOf("/a", "/a/b", "/a/", "/"))
        )
        assertEquals(emptyList<String>(), cacheInvalidationPrefixes("acc", emptyList()))
        // Current main canonicalises paths before caching/invalidating
        // (RemoteInventoryPolicy.canonicalPath, blank as root), so twin
        // spellings collapse to one prefix pair instead of missing the
        // listing stored under the canonical spelling.
        assertEquals(
            listOf("acc|/a/b|", "acc|/a/b/", "acc|/|"),
            cacheInvalidationPrefixes("acc", listOf("//a//b/", "/a/b/", ""))
        )
    }

    @Test fun batchInvalidationRemovesExactlyTheSequentialUnion() {
        val database = ScanDatabase(context)
        val manager = CacheManager(context, database)
        val keys = listOf(
            "acc|/dir|1|100", "acc|/dir/a|1|100", "acc|/dir/b|1|100",
            "acc|/other|1|100", "acc2|/dir|1|100"
        )
        keys.forEach { manager.put(it, "listing") }

        assertTrue(manager.invalidatePrefixes(cacheInvalidationPrefixes("acc", listOf("/dir"))))

        assertNull(manager.get("acc|/dir|1|100"))
        assertNull(manager.get("acc|/dir/a|1|100"))
        assertNull(manager.get("acc|/dir/b|1|100"))
        assertEquals("listing", manager.get("acc|/other|1|100"))
        assertEquals("listing", manager.get("acc2|/dir|1|100"))
        database.close()
    }

    @Test fun batchNeverRemovesRawUrlCleanupMarker() {
        // #244: the one-time raw_url cleanup marker must survive
        // invalidation, exactly as invalidatePrefix already excluded it,
        // even for a batch whose prefixes match the marker itself.
        val database = ScanDatabase(context)
        val manager = CacheManager(context, database)
        manager.put("acc|/dir|1|100", "listing")
        assertTrue(manager.invalidatePrefixes(listOf("raw_url_cleanup", "")))
        assertNull(manager.get("acc|/dir|1|100"))
        assertTrue(
            context.getSharedPreferences("samavod_cache", Context.MODE_PRIVATE)
                .contains(CacheManager.RAW_URL_CLEANUP_KEY)
        )
        database.close()
    }

    @Test fun emptyBatchIsANoOpSuccess() {
        val database = ScanDatabase(context)
        val manager = CacheManager(context, database)
        manager.put("acc|/dir|1|100", "listing")
        assertTrue(manager.invalidatePrefixes(emptyList()))
        assertEquals("listing", manager.get("acc|/dir|1|100"))
        database.close()
    }
}
