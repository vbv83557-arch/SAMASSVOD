package com.samavod.vod

import android.content.Context
import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenListRepositoryTest {
    private var server: HttpServer? = null
    private var database: ScanDatabase? = null

    @After
    fun tearDown() {
        server?.stop(0)
        database?.close()
        RuntimeEnvironment.getApplication().deleteDatabase("samavod.db")
    }

    @Test
    fun refreshFailureUsesMatchingStaleCacheWithoutCrossAccountLeakage() {
        val failing = AtomicBoolean(false)
        val body = """{"code":200,"data":{"content":[{"name":"فيلم عربي طويل.mp4","is_dir":false,"size":12}],"total":1,"write":false}}"""
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/list") { exchange ->
                val response = if (failing.get()) "server unavailable" else body
                exchange.sendResponseHeaders(if (failing.get()) 503 else 200, response.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(response.toByteArray()) }
            }
            http.start()
        }
        val context: Context = RuntimeEnvironment.getApplication()
        database = ScanDatabase(context)
        val cache = CacheManager(context, database!!)
        val url = "http://127.0.0.1:${server!!.address.port}"
        val repo = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "account-a")

        assertTrue(repo.list("/", refresh = false) is ApiResult.Success)
        failing.set(true)

        val stale = repo.list("/", refresh = true)
        assertTrue(stale is ApiResult.Success)
        assertTrue((stale as ApiResult.Success).value.fromStaleCache)
        assertEquals("فيلم عربي طويل.mp4", stale.value.items.single().name)

        val otherAccount = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "account-b")
        assertTrue(otherAccount.list("/", refresh = true) is ApiResult.Failure)
    }

    @Test
    fun cancellationDoesNotBecomeStaleSuccess() {
        val context: Context = RuntimeEnvironment.getApplication()
        database = ScanDatabase(context)
        val cache = CacheManager(context, database!!)
        val cancellation = RequestCancellation().also { it.cancel() }
        val result = OpenListRepository(
            OpenListApi(ConnectionConfig("http://127.0.0.1:1")), cache, "account-c"
        ).list("/", refresh = true, cancellation = cancellation)

        assertEquals(ApiResult.Cancelled, result)
    }

    @Test
    fun failedDeleteWithStaleCacheMissingNameRemainsFailure() {
        val listCalls = AtomicBoolean(false)
        val body = """{"code":200,"data":{"content":[],"total":0,"write":false}}"""
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/list") { exchange ->
                val response = if (listCalls.get()) "server unavailable" else body
                exchange.sendResponseHeaders(if (listCalls.get()) 503 else 200, response.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(response.toByteArray()) }
            }
            http.createContext("/api/fs/remove") { exchange ->
                listCalls.set(true)
                val response = "server unavailable".toByteArray()
                exchange.sendResponseHeaders(503, response.size.toLong())
                exchange.responseBody.use { it.write(response) }
            }
            http.start()
        }
        val context: Context = RuntimeEnvironment.getApplication()
        database = ScanDatabase(context)
        val cache = CacheManager(context, database!!)
        val url = "http://127.0.0.1:${server!!.address.port}"
        val repo = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "account-delete")

        assertTrue(repo.list("/", refresh = false) is ApiResult.Success)
        val result = repo.deleteIfPresent("/", "missing.txt")

        assertTrue(result is ApiResult.Failure)
    }

    @Test
    fun cacheIdentityIgnoresAccountAndPathSpellings() {
        val listCalls = AtomicInteger(0)
        val body = """{"code":200,"data":{"content":[],"total":0,"write":false}}"""
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/list") { exchange ->
                listCalls.incrementAndGet()
                val response = body.toByteArray()
                exchange.sendResponseHeaders(200, response.size.toLong())
                exchange.responseBody.use { it.write(response) }
            }
            http.start()
        }
        val context: Context = RuntimeEnvironment.getApplication()
        database = ScanDatabase(context)
        val cache = CacheManager(context, database!!)
        val url = "http://127.0.0.1:${server!!.address.port}"
        val spelled = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "HTTPS://EXAMPLE.COM:443/")
        val canonical = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "https://example.com")

        assertTrue(spelled.list("/Movies/") is ApiResult.Success)
        // Same account and folder under other spellings: cache hit, no new request.
        assertTrue(canonical.list("//Movies") is ApiResult.Success)
        assertEquals(1, listCalls.get())
        // Invalidation under another spelling reaches the cached listing.
        canonical.invalidate("/Movies//")
        assertTrue(spelled.list("/Movies") is ApiResult.Success)
        assertEquals(2, listCalls.get())
        // A non-default port is a different account and must not share the cache.
        val other = OpenListRepository(OpenListApi(ConnectionConfig(url)), cache, "https://example.com:8443")
        assertTrue(other.list("/Movies") is ApiResult.Success)
        assertEquals(3, listCalls.get())
    }
}
