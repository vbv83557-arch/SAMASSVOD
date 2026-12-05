package com.samavod.vod

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test

class ConnectionRedirectTest {
    private fun server(): HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }

    private fun stop(vararg servers: HttpServer) = servers.forEach { it.stop(0) }

    @Test fun sameOriginApiRedirectIsFollowedWithAuthorization() {
        val server = server()
        val authorization = AtomicReference<String?>()
        server.createContext("/start") { exchange ->
            exchange.responseHeaders.add("Location", "/target")
            exchange.sendResponseHeaders(307, -1)
            exchange.close()
        }
        server.createContext("/target") { exchange ->
            authorization.set(exchange.requestHeaders.getFirst("Authorization"))
            val bytes = "ok".toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        try {
            val result = Connection.request(
                ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-secret"),
                "/start"
            )
            assertEquals("ok", result)
            assertEquals("Bearer test-secret", authorization.get())
        } finally {
            stop(server)
        }
    }

    @Test fun crossOriginApiRedirectIsRejectedBeforeCredentialsAreSent() {
        val origin = server()
        val destination = server()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
        }
        origin.createContext("/api") { exchange ->
            exchange.responseHeaders.add(
                "Location",
                "http://127.0.0.1:${destination.address.port}/steal"
            )
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        try {
            try {
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${origin.address.port}", "Bearer do-not-leak"),
                    "/api"
                )
                fail("Expected a cross-origin redirect to be rejected")
            } catch (expected: IllegalStateException) {
                assertEquals("Cross-origin API redirect blocked", expected.message)
            }
            assertEquals(0, destinationHits.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun uploadRedirectIsRejectedInsteadOfReplayingCredentialsOrBody() {
        val origin = server()
        val destination = server()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
        }
        origin.createContext("/api/fs/put") { exchange ->
            exchange.responseHeaders.add(
                "Location",
                "http://127.0.0.1:${destination.address.port}/steal"
            )
            exchange.sendResponseHeaders(307, -1)
            exchange.close()
        }
        try {
            try {
                Connection.upload(
                    ConnectionConfig("http://127.0.0.1:${origin.address.port}", "Bearer do-not-leak"),
                    "/movie.mkv",
                    "x".byteInputStream(),
                    1
                )
                fail("Expected upload redirect to be rejected")
            } catch (expected: IllegalStateException) {
                assertTrueStatusRedirect(expected.message)
            }
            assertEquals(0, destinationHits.get())
        } finally {
            stop(origin, destination)
        }
    }

    private fun assertTrueStatusRedirect(message: String?) {
        if (message?.startsWith("HTTP 307") != true) fail("Expected HTTP 307, got: $message")
    }
}
