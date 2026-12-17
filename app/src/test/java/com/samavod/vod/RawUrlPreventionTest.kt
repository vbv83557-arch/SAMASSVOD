package com.samavod.vod

import android.content.Context
import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RawUrlPreventionTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private var server: HttpServer? = null
    private var database: ScanDatabase? = null

    @After
    fun tearDown() {
        server?.stop(0)
        database?.close()
        context.deleteDatabase("samavod.db")
        context.getSharedPreferences("samavod_cache", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun clipboardNeverPersistsSignedUrl() {
        database = ScanDatabase(context)
        val item = RemoteEntry(
            "movie.mp4", "/movie.mp4", false, 42L, "2026-12-16",
            "https://cdn.example/movie.mp4?sign=secret-signature", 2, "hash-1"
        )
        database!!.saveClipboard("account", "/", "COPY", listOf(item))

        val restored = database!!.clipboard()
        assertNotNull(restored)
        val restoredItem = restored!!.items.single()
        assertEquals("", restoredItem.url)
        assertEquals("movie.mp4", restoredItem.name)
        assertEquals("/movie.mp4", restoredItem.path)
        assertEquals(42L, restoredItem.size)
        assertEquals("hash-1", restoredItem.hash)
    }

    @Test
    fun legacyClipboardUrlIsCleanedOnOpen() {
        val first = ScanDatabase(context)
        first.writableDatabase.execSQL(
            "INSERT INTO app_clipboard(item_order,source_account,source_path,operation,created,name,path,is_dir,size,modified,url,type,hash) " +
                "VALUES(0,'account','/','COPY',1,'old.mp4','/old.mp4',0,7,'2026-12-15','https://cdn.example/old.mp4?sign=legacy',2,NULL)"
        )
        first.close()

        database = ScanDatabase(context)
        val restored = database!!.clipboard()
        assertNotNull(restored)
        assertEquals("", restored!!.items.single().url)
        assertEquals("old.mp4", restored.items.single().name)
    }

    @Test
    fun sanitizeRemovesNestedFieldsAndRejectsInvalidJson() {
        val raw = """{"code":200,"data":{"content":[{"name":"a.mp4","raw_url":"https://x/a?sign=1","thumb":"https://x/t","nested":{"raw_url":"https://x/deep?sign=3"}}],"total":1},"raw_url":"https://x/top?sign=2"}"""
        val stripped = ListingCacheSanitizer.sanitize(raw)
        assertNotNull(stripped)
        assertFalse(stripped!!.contains("raw_url"))
        assertFalse(stripped.contains("sign="))
        assertTrue(stripped.contains("a.mp4"))
        assertFalse(stripped.contains("thumb"))
        assertNull(ListingCacheSanitizer.sanitize("not json"))
    }

    @Test
    fun legacyCacheIsClearedOnceOnFirstUse() {
        val prefs = context.getSharedPreferences("samavod_cache", Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putString("account|/|1|100", """{"value":"{\"raw_url\":\"https://x/a?sign=legacy\"}","expires":9999999999999}""")
            .commit()
        database = ScanDatabase(context)

        val manager = CacheManager(context, database!!)
        assertNull(manager.get("account|/|1|100"))
        assertNull(manager.getStale("account|/|1|100"))
        assertTrue(prefs.contains(CacheManager.RAW_URL_CLEANUP_KEY))

        // New sanitized entries survive later constructions.
        manager.put("account|/|1|100", "clean listing")
        val second = CacheManager(context, database!!)
        assertEquals("clean listing", second.get("account|/|1|100"))
    }

    @Test
    fun cachedListingContainsNoRawUrlAndStillServesItems() {
        val body = """{"code":200,"data":{"content":[{"name":"movie.mp4","is_dir":false,"size":12,"raw_url":"https://cdn.example/movie.mp4?sign=secret-signature"}],"total":1,"write":false}}"""
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/list") { exchange ->
                val bytes = body.toByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            http.start()
        }
        database = ScanDatabase(context)
        val cache = CacheManager(context, database!!)
        val url = "http://127.0.0.1:${server!!.address.port}"
        val repo = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "account-raw")

        val fresh = repo.list("/", refresh = false)
        assertTrue(fresh is ApiResult.Success)
        assertEquals(
            "https://cdn.example/movie.mp4?sign=secret-signature",
            (fresh as ApiResult.Success).value.items.single().rawUrl
        )

        val prefs = context.getSharedPreferences("samavod_cache", Context.MODE_PRIVATE)
        val stored = prefs.all.values.joinToString("\n") { it.toString() }
        assertFalse(stored.contains("raw_url"))
        assertFalse(stored.contains("secret-signature"))

        server?.stop(0); server = null
        val cached = repo.list("/", refresh = false)
        assertTrue(cached is ApiResult.Success)
        val cachedItem = (cached as ApiResult.Success).value.items.single()
        assertEquals("movie.mp4", cachedItem.name)
        assertNull(cachedItem.rawUrl)
    }
}
