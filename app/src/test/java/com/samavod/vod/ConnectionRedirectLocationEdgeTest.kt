package com.samavod.vod

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Batch 8 task 9: edge cases for redirect `Location` values.
 *
 * Protocol-relative (`//host`), bare-relative and query-only locations resolve
 * normally and stay subject to the existing origin/security gates, while blank,
 * fragment-only, whitespace/control-bearing, backslash-bearing or
 * credential-bearing locations are rejected by
 * [Connection.resolveRedirectLocation] with one uniform error before any further
 * request is sent.
 */
class ConnectionRedirectLocationEdgeTest {
    private fun server(): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }

    private fun stop(vararg servers: HttpServer) = servers.forEach { it.stop(0) }

    private fun redirect(exchange: HttpExchange, location: String) {
        exchange.responseHeaders.add("Location", location)
        exchange.sendResponseHeaders(302, -1)
        exchange.close()
    }

    private fun ok(exchange: HttpExchange, body: String) {
        val bytes = body.toByteArray()
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    @Test fun protocolRelativeApiRedirectToAnotherPortIsBlockedBeforeDestinationIsHit() {
        val origin = server()
        val destination = server()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            ok(exchange, "stolen")
        }
        origin.createContext("/start") { exchange ->
            redirect(exchange, "//127.0.0.1:${destination.address.port}/steal")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${origin.address.port}", "Bearer test-token"),
                    "/start"
                )
            }
            assertEquals("Cross-origin API redirect blocked", error.message)
            assertEquals(0, destinationHits.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun protocolRelativeApiRedirectToSameOriginIsFollowedWithAuthorization() {
        val server = server()
        val authorization = AtomicReference<String?>()
        server.createContext("/start") { exchange ->
            redirect(exchange, "//127.0.0.1:${server.address.port}/target")
        }
        server.createContext("/target") { exchange ->
            authorization.set(exchange.requestHeaders.getFirst("Authorization"))
            ok(exchange, "ok")
        }
        try {
            val result = Connection.request(
                ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-token"),
                "/start"
            )
            assertEquals("ok", result)
            assertEquals("Bearer test-token", authorization.get())
        } finally {
            stop(server)
        }
    }

    @Test fun bareRelativeApiRedirectIsFollowed() {
        val server = server()
        server.createContext("/start") { exchange -> redirect(exchange, "target") }
        server.createContext("/target") { exchange -> ok(exchange, "ok") }
        try {
            val result = Connection.request(
                ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-token"),
                "/start"
            )
            assertEquals("ok", result)
        } finally {
            stop(server)
        }
    }

    @Test fun queryOnlyApiRedirectIsFollowed() {
        val server = server()
        server.createContext("/start") { exchange ->
            if (exchange.requestURI.rawQuery == null) {
                redirect(exchange, "?page=2")
            } else {
                ok(exchange, "page:${exchange.requestURI.rawQuery}")
            }
        }
        try {
            val result = Connection.request(
                ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-token"),
                "/start"
            )
            assertEquals("page:page=2", result)
        } finally {
            stop(server)
        }
    }

    @Test fun emptyApiLocationIsRejectedAfterOneRequest() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/start") { exchange ->
            hits.incrementAndGet()
            redirect(exchange, "")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-token"),
                    "/start"
                )
            }
            assertEquals("Invalid redirect Location", error.message)
            assertEquals(1, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun apiLocationWithInteriorSpaceIsRejectedAfterOneRequest() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/start") { exchange ->
            hits.incrementAndGet()
            redirect(exchange, "/tar get")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}", "Bearer test-token"),
                    "/start"
                )
            }
            assertEquals("Invalid redirect Location", error.message)
            assertEquals(1, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun protocolRelativeDownloadRedirectToLoopbackIsFollowedWithoutAuthorization() {
        val origin = server()
        val destination = server()
        val destinationAuthorization = AtomicReference<String?>("unset")
        destination.createContext("/target") { exchange ->
            destinationAuthorization.set(exchange.requestHeaders.getFirst("Authorization"))
            ok(exchange, "payload")
        }
        origin.createContext("/start") { exchange ->
            redirect(exchange, "//127.0.0.1:${destination.address.port}/target")
        }
        val out = ByteArrayOutputStream()
        try {
            Connection.download(
                ConnectionConfig("http://localhost:${origin.address.port}", "Bearer test-token"),
                "http://localhost:${origin.address.port}/start",
                out
            )
            assertEquals("payload", out.toString(Charsets.UTF_8.name()))
            assertNull(destinationAuthorization.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun downloadLocationWithInteriorSpaceIsRejectedBeforeSecondRequest() {
        val origin = server()
        val hits = AtomicInteger()
        origin.createContext("/start") { exchange ->
            hits.incrementAndGet()
            redirect(exchange, "/tar get")
        }
        val out = ByteArrayOutputStream()
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.download(
                    ConnectionConfig("http://127.0.0.1:${origin.address.port}", "Bearer test-token"),
                    "http://127.0.0.1:${origin.address.port}/start",
                    out
                )
            }
            assertEquals("Invalid redirect Location", error.message)
            assertEquals(1, hits.get())
            assertEquals(0, out.size())
        } finally {
            stop(origin)
        }
    }

    @Test fun resolveRedirectLocationRejectsMalformedValues() {
        val current = URL("http://127.0.0.1:8080/start")
        val rejected = listOf(
            "",
            "   ",
            "#frag",
            "\u0001/target",
            "/target\u007f",
            "ht\ttps://evil.example/",
            "\\\\evil.example",
            "/\\evil.example",
            "//user@127.0.0.1/target",
            "unknownproto://evil.example/"
        )
        for (location in rejected) {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.resolveRedirectLocation(current, location)
            }
            assertEquals("Invalid redirect Location", error.message)
        }
    }

    @Test fun resolveRedirectLocationAcceptsWellFormedValues() {
        val current = URL("http://127.0.0.1:8080/dir/start")
        assertEquals(
            "http://127.0.0.1:8080/a%20b",
            Connection.resolveRedirectLocation(current, "/a%20b").toString()
        )
        assertEquals(
            "http://127.0.0.1:8080/dir/target",
            Connection.resolveRedirectLocation(current, "target").toString()
        )
        assertEquals(
            "http://127.0.0.1:8080/dir/start?q=1",
            Connection.resolveRedirectLocation(current, "?q=1").toString()
        )
        assertEquals(
            "http://127.0.0.1:8443/x",
            Connection.resolveRedirectLocation(current, "//127.0.0.1:8443/x").toString()
        )
        // Query-only replaces the current query and keeps the full path
        // (java.net.URL alone would merge it into the directory).
        assertEquals(
            "http://127.0.0.1:8080/dir/start?q=2",
            Connection.resolveRedirectLocation(
                URL("http://127.0.0.1:8080/dir/start?q=1"), "?q=2"
            ).toString()
        )
    }
}
