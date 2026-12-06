package com.samavod.vod

import android.content.Context
import com.sun.net.httpserver.HttpServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CrossAccountTransferTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun recordsPartialResultsAndDoesNotAttemptRemainingItemsAfterNetworkFailure() {
        val source = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val target = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val sourceBase = "http://127.0.0.1:${source.address.port}"
        val targetBase = "http://127.0.0.1:${target.address.port}"
        val payload = byteArrayOf(1, 2, 3)

        source.createContext("/api/fs/get") { exchange ->
            val request = JSONObject(exchange.requestBody.bufferedReader().use { it.readText() })
            val path = request.optString("path")
            val body = if (path == "/fail.mkv") {
                JSONObject().put("code", 500).put("message", "simulated source failure").toString()
            } else {
                JSONObject().put("code", 200).put("data", JSONObject()
                    .put("name", path.substringAfterLast('/'))
                    .put("size", payload.size)
                    .put("is_dir", false)
                    .put("raw_url", "$sourceBase/download/ok")).toString()
            }
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        source.createContext("/download/ok") { exchange ->
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        target.createContext("/api/fs/list") { exchange ->
            exchange.requestBody.close()
            val body = """{"code":200,"data":{"content":[],"total":0,"write":true}}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        target.createContext("/api/fs/put") { exchange ->
            exchange.requestBody.use { input -> while (input.read() != -1) { } }
            val body = """{"code":200,"message":"ok"}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        target.createContext("/api/fs/get") { exchange ->
            val request = JSONObject(exchange.requestBody.bufferedReader().use { it.readText() })
            val path = request.optString("path")
            val body = JSONObject().put("code", 200).put("data", JSONObject()
                .put("name", path.substringAfterLast('/'))
                .put("size", payload.size)
                .put("is_dir", false)).toString().toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        source.start()
        target.start()
        val db = ScanDatabase(context)
        try {
            val cache = CacheManager(context, db)
            val sourceApi = OpenListApi(ConnectionConfig(sourceBase))
            val targetApi = OpenListApi(ConnectionConfig(targetBase))
            val sourceRepo = OpenListRepository(sourceApi, cache, sourceBase)
            val targetRepo = OpenListRepository(targetApi, cache, targetBase)
            val transfer = CrossAccountTransfer(sourceRepo, sourceApi, targetRepo, targetApi)
            val items = listOf(
                FileItem("ok.mkv", "/ok.mkv", false, payload.size.toLong(), ""),
                FileItem("fail.mkv", "/fail.mkv", false, payload.size.toLong(), ""),
                FileItem("later.mkv", "/later.mkv", false, payload.size.toLong(), "")
            )
            val results = mutableListOf<Triple<String, Boolean, String?>>()

            try {
                transfer.transferPaths(
                    items.map { CrossAccountTransfer.PathEntry(it, "/", "/target") },
                    move = false,
                    isCancelled = { false },
                    progress = {},
                    onItemResult = { item, success, error -> results += Triple(item.path, success, error) }
                )
                throw AssertionError("Expected the simulated source failure")
            } catch (expected: IllegalStateException) {
                assertTrue(expected.message.orEmpty().contains("Download failed") ||
                    expected.message.orEmpty().contains("simulated source failure") ||
                    expected.message.orEmpty().contains("HTTP"))
            }

            assertEquals(listOf("/ok.mkv", "/fail.mkv", "/later.mkv"), results.map { it.first })
            assertTrue(results.first().second)
            assertFalse(results[1].second)
            assertTrue(results[2].error.orEmpty().startsWith("Not attempted"))
        } finally {
            db.close()
            source.stop(0)
            target.stop(0)
        }
    }
}
