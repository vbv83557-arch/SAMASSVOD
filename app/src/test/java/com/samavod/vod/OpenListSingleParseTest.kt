package com.samavod.vod

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

/**
 * The envelope OpenListApi parses to validate the response code is now
 * handed to callers that map it, instead of every caller parsing the same
 * body again. Behavior (items, details, errors, caching) must not change.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenListSingleParseTest {
    private var server: HttpServer? = null
    private var database: ScanDatabase? = null

    @After
    fun tearDown() {
        server?.stop(0)
        database?.close()
        RuntimeEnvironment.getApplication().deleteDatabase("samavod.db")
    }

    private fun startServer(listCalls: AtomicInteger): String {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/list") { exchange ->
                listCalls.incrementAndGet()
                val body = """{"code":200,"data":{"content":[{"name":"a.mkv","is_dir":false,"size":7},{"name":"dir","is_dir":true,"size":0}],"total":2,"write":true}}"""
                exchange.sendResponseHeaders(200, body.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(body.toByteArray()) }
            }
            http.createContext("/api/fs/get") { exchange ->
                val body = """{"code":200,"data":{"name":"a.mkv","is_dir":false,"size":7,"raw_url":"http://x/a","created":"c","provider":"p"}}"""
                exchange.sendResponseHeaders(200, body.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(body.toByteArray()) }
            }
            http.start()
        }
        return "http://127.0.0.1:${server!!.address.port}"
    }

    @Test
    fun repositoryListAndCacheHitKeepTheirMeaning() {
        val listCalls = AtomicInteger(0)
        val url = startServer(listCalls)
        val context = RuntimeEnvironment.getApplication()
        database = ScanDatabase(context)
        val repo = OpenListRepository(OpenListApi(ConnectionConfig(url)), CacheManager(context, database!!), "acct")

        val first = repo.list("/", refresh = false)
        assertTrue(first is ApiResult.Success)
        val page = (first as ApiResult.Success).value
        // Directories still sort first; totals/write flag unchanged.
        assertEquals(listOf("dir", "a.mkv"), page.items.map { it.name })
        assertEquals(2, page.total)
        assertTrue(page.writable)
        assertEquals(false, page.fromStaleCache)

        // Second list is served from the cached raw body: no new request.
        val second = repo.list("/", refresh = false)
        assertTrue(second is ApiResult.Success)
        assertEquals(listOf("dir", "a.mkv"), (second as ApiResult.Success).value.items.map { it.name })
        assertEquals(1, listCalls.get())
    }

    @Test
    fun detailsAndAccountsKeepTheirMeaning() {
        val url = startServer(AtomicInteger(0))
        val api = OpenListApi(ConnectionConfig(url))

        val details = api.getFileInfo("/a.mkv")
        assertEquals("a.mkv", details.item.name)
        assertEquals("http://x/a", details.item.rawUrl)
        assertEquals("p", details.provider)

        assertEquals(listOf("a.mkv", "dir"), api.listAccountsAndStorages().map { it.name })
    }

    @Test
    fun errorEnvelopeStillThrowsWithServerMessage() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { http ->
            http.createContext("/api/fs/get") { exchange ->
                val body = """{"code":404,"message":"not here"}"""
                exchange.sendResponseHeaders(200, body.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(body.toByteArray()) }
            }
            http.start()
        }
        val api = OpenListApi(ConnectionConfig("http://127.0.0.1:${server!!.address.port}"))
        try {
            api.getFileInfo("/missing")
            fail("expected OpenListApiException")
        } catch (e: OpenListApiException) {
            assertEquals(404, e.apiCode)
            assertEquals("not here", e.message)
        }
    }
}
