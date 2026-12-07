package com.samavod.vod

import com.sun.net.httpserver.HttpServer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenListFileOperationsApiTest {
    @Test
    fun renameCopyAndMoveUseTheirOwnOpenListEndpointsAndPayloads() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val requests = mutableListOf<Pair<String, JSONObject>>()
        server.createContext("/api/fs") { exchange ->
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            requests.add(exchange.requestURI.path to JSONObject(body))
            val response = """{"code":200,"message":"success","data":null}""".toByteArray()
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.start()
        try {
            val api = OpenListApi(ConnectionConfig("http://127.0.0.1:${server.address.port}", "test-token"))
            api.rename("/Movies/old.mkv", "new.mkv")
            api.copy("/Movies", "/Archive", listOf("movie.mkv", "Series"))
            api.move("/Archive", "/Done", listOf("movie.mkv"))

            assertEquals(
                listOf("/api/fs/rename", "/api/fs/copy", "/api/fs/move"),
                requests.map { it.first }
            )
            assertEquals("/Movies/old.mkv", requests[0].second.getString("path"))
            assertEquals("new.mkv", requests[0].second.getString("name"))
            assertEquals("/Movies", requests[1].second.getString("src_dir"))
            assertEquals("/Archive", requests[1].second.getString("dst_dir"))
            assertEquals(listOf("movie.mkv", "Series"), (0 until requests[1].second.getJSONArray("names").length()).map { requests[1].second.getJSONArray("names").getString(it) })
            assertEquals("/Archive", requests[2].second.getString("src_dir"))
            assertEquals("/Done", requests[2].second.getString("dst_dir"))
            assertEquals("movie.mkv", requests[2].second.getJSONArray("names").getString(0))
        } finally {
            server.stop(0)
        }
    }
}
