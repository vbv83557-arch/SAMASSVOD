package com.samavod.vod

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 7 task 9: redirect-loop limit gaps.
 *
 * The limit already exists in production code and is not changed here:
 * `Connection.request` (API) and `Connection.download` each follow at most
 * five redirects and throw `IllegalStateException("Too many redirects")`
 * on the sixth redirect response, so a request issues at most six HTTP
 * requests. Self-redirects and cycles get no special case; they are bounded
 * by the same hop counter. `Connection.upload` follows zero redirects: any
 * 3xx is surfaced as an HTTP error after exactly one request.
 *
 * Already covered elsewhere, deliberately not repeated here:
 * - download exactly-five hops and download self-loop rejection
 *   (ConnectionDownloadRedirectDowngradeTest, merged in #273);
 * - HTTPS->HTTP downgrade rejection for API and upload
 *   (ConnectionUploadApiDowngradeTest, merged in #278);
 * - same-origin API follow, cross-origin API rejection, and cross-origin
 *   upload 307 rejection (ConnectionRedirectTest).
 *
 * This file pins the remaining gaps: the API hop limit (boundary, self-loop,
 * two-cycle, and limit-vs-origin check ordering), the download two-cycle,
 * same-origin/self upload redirects for every redirect status, and redirect
 * responses without a Location header on all three paths.
 */
class ConnectionRedirectLoopLimitTest {
    private fun server(): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }

    private fun stop(vararg servers: HttpServer) = servers.forEach { it.stop(0) }

    private fun redirect(exchange: HttpExchange, location: String, code: Int = 302) {
        exchange.responseHeaders.add("Location", location)
        exchange.sendResponseHeaders(code, -1)
        exchange.close()
    }

    private fun ok(exchange: HttpExchange, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun base(server: HttpServer) = "http://127.0.0.1:${server.address.port}"

    // ---- API path (Connection.request) ----

    @Test fun exactlyFiveApiRedirectHopsAreFollowed() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/hop") { exchange ->
            hits.incrementAndGet()
            val step = exchange.requestURI.rawQuery.substringAfter('=').toInt()
            if (step < 5) redirect(exchange, "/hop?i=${step + 1}") else ok(exchange, "ok")
        }
        try {
            val result = Connection.request(ConnectionConfig(base(server)), "/hop?i=0")
            assertEquals("ok", result)
            assertEquals(6, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun apiSelfRedirectLoopIsRejectedAtSixthResponse() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/loop") { exchange ->
            hits.incrementAndGet()
            redirect(exchange, "/loop")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(ConnectionConfig(base(server)), "/loop")
            }
            assertEquals("Too many redirects", error.message)
            assertEquals(6, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun apiTwoCycleRedirectLoopIsRejectedAtSixthResponse() {
        val server = server()
        val hitsA = AtomicInteger()
        val hitsB = AtomicInteger()
        server.createContext("/a") { exchange ->
            hitsA.incrementAndGet()
            redirect(exchange, "/b")
        }
        server.createContext("/b") { exchange ->
            hitsB.incrementAndGet()
            redirect(exchange, "/a")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(ConnectionConfig(base(server)), "/a")
            }
            assertEquals("Too many redirects", error.message)
            assertEquals(3, hitsA.get())
            assertEquals(3, hitsB.get())
        } finally {
            stop(server)
        }
    }

    @Test fun apiSixthHopIsRejectedByLimitBeforeOriginCheck() {
        // The hop counter is checked before the same-origin check, so a
        // cross-origin target on the sixth redirect still reports the limit
        // and is never contacted.
        val origin = server()
        val destination = server()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
        }
        origin.createContext("/hop") { exchange ->
            val step = exchange.requestURI.rawQuery.substringAfter('=').toInt()
            if (step < 5) {
                redirect(exchange, "/hop?i=${step + 1}")
            } else {
                redirect(exchange, "http://127.0.0.1:${destination.address.port}/steal")
            }
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(ConnectionConfig(base(origin)), "/hop?i=0")
            }
            assertEquals("Too many redirects", error.message)
            assertEquals(0, destinationHits.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun apiRedirectWithoutLocationIsRejected() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/nowhere") { exchange ->
            hits.incrementAndGet()
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.request(ConnectionConfig(base(server)), "/nowhere")
            }
            assertEquals("HTTP 302 without Location", error.message)
            assertEquals(1, hits.get())
        } finally {
            stop(server)
        }
    }

    // ---- Download path (Connection.download) ----

    @Test fun downloadTwoCycleRedirectLoopIsRejectedAtSixthResponse() {
        val server = server()
        val hitsA = AtomicInteger()
        val hitsB = AtomicInteger()
        server.createContext("/a") { exchange ->
            hitsA.incrementAndGet()
            redirect(exchange, "/b")
        }
        server.createContext("/b") { exchange ->
            hitsB.incrementAndGet()
            redirect(exchange, "/a")
        }
        val out = ByteArrayOutputStream()
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.download(ConnectionConfig(base(server)), "${base(server)}/a", out)
            }
            assertEquals("Too many redirects", error.message)
            assertEquals(3, hitsA.get())
            assertEquals(3, hitsB.get())
            assertEquals(0, out.size())
        } finally {
            stop(server)
        }
    }

    @Test fun downloadRedirectWithoutLocationIsRejected() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/nowhere") { exchange ->
            hits.incrementAndGet()
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        val out = ByteArrayOutputStream()
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.download(
                    ConnectionConfig(base(server)),
                    "${base(server)}/nowhere",
                    out
                )
            }
            assertEquals("HTTP 302 without Location", error.message)
            assertEquals(1, hits.get())
            assertEquals(0, out.size())
        } finally {
            stop(server)
        }
    }

    // ---- Upload path (Connection.upload): zero redirects followed ----

    @Test fun uploadSameOriginSelfRedirectIsRejectedForEveryRedirectStatus() {
        for (code in listOf(301, 302, 303, 307, 308)) {
            val server = server()
            val hits = AtomicInteger()
            val bodiesRead = AtomicInteger()
            server.createContext("/api/fs/put") { exchange ->
                hits.incrementAndGet()
                bodiesRead.addAndGet(exchange.requestBody.readBytes().size)
                redirect(exchange, "/api/fs/put", code)
            }
            try {
                val error = assertThrows(IllegalStateException::class.java) {
                    Connection.upload(
                        ConnectionConfig(base(server), "Bearer test-secret"),
                        "/movie.mkv",
                        "x".byteInputStream(),
                        1
                    )
                }
                assertTrue(
                    "expected HTTP $code, got: ${error.message}",
                    error.message.orEmpty().startsWith("HTTP $code")
                )
                assertEquals("status $code must not be followed", 1, hits.get())
                assertEquals("status $code body must be sent exactly once", 1, bodiesRead.get())
            } finally {
                stop(server)
            }
        }
    }

    @Test fun uploadRedirectWithoutLocationIsRejected() {
        val server = server()
        val hits = AtomicInteger()
        server.createContext("/api/fs/put") { exchange ->
            hits.incrementAndGet()
            exchange.requestBody.readBytes()
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.upload(
                    ConnectionConfig(base(server)),
                    "/movie.mkv",
                    "x".byteInputStream(),
                    1
                )
            }
            assertTrue(error.message.orEmpty().startsWith("HTTP 302"))
            assertEquals(1, hits.get())
        } finally {
            stop(server)
        }
    }
}
