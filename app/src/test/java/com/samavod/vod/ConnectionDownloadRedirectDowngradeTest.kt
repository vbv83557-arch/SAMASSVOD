package com.samavod.vod

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.security.KeyStore
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 5 task 7: HTTPS -> HTTP downgrade rejection in the download path.
 *
 * Connection.download follows redirects manually (instanceFollowRedirects =
 * false) and re-validates every resolved target with
 * requireSecureDownloadUrl before opening the next connection, so a
 * downgrade target must be rejected before any plaintext request is sent.
 * The policy is keyed on the configured base URL: with a remote HTTPS base
 * every plain-HTTP target (remote or loopback) is rejected, while a
 * loopback-HTTP base keeps its documented local-development exception.
 *
 * The HTTPS origin is a local HttpsServer using the throwaway self-signed
 * test keystore below (SAN IP:127.0.0.1 / DNS:localhost, password
 * "changeit"). It is trusted only inside [withTestTlsTrust], which restores
 * the previous default SSLSocketFactory afterwards; the default hostname
 * verifier is left untouched. The key protects nothing and must never be
 * used outside these tests.
 */
class ConnectionDownloadRedirectDowngradeTest {

    private fun httpServer(): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }

    private fun httpsServer(): HttpsServer =
        HttpsServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            httpsConfigurator = HttpsConfigurator(testSslContext())
            start()
        }

    private fun stop(vararg servers: HttpServer) = servers.forEach { it.stop(0) }

    private fun redirect(exchange: HttpExchange, location: String, code: Int = 302) {
        exchange.responseHeaders.add("Location", location)
        exchange.sendResponseHeaders(code, -1)
        exchange.close()
    }

    private fun ok(exchange: HttpExchange, body: String) {
        val bytes = body.toByteArray()
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    @Test fun httpsDownloadRedirectToPlainHttpIsRejectedBeforeDestinationIsHit() {
        val destination = httpServer()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            ok(exchange, "stolen")
        }
        val origin = httpsServer()
        origin.createContext("/start") { exchange ->
            redirect(exchange, "http://127.0.0.1:${destination.address.port}/steal")
        }
        val out = ByteArrayOutputStream()
        try {
            val error = withTestTlsTrust {
                assertThrows(IllegalArgumentException::class.java) {
                    Connection.download(
                        ConnectionConfig(
                            "https://127.0.0.1:${origin.address.port}",
                            "Bearer test-token"
                        ),
                        "https://127.0.0.1:${origin.address.port}/start",
                        out
                    )
                }
            }
            assertTrue(error.message.orEmpty().contains("Downloads must use HTTPS"))
            assertEquals(0, destinationHits.get())
            assertEquals(0, out.size())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun downgradeAfterAnHttpsHopIsAlsoRejected() {
        val destination = httpServer()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            ok(exchange, "stolen")
        }
        val origin = httpsServer()
        origin.createContext("/start") { exchange -> redirect(exchange, "/mid") }
        origin.createContext("/mid") { exchange ->
            redirect(exchange, "http://127.0.0.1:${destination.address.port}/steal", 307)
        }
        val out = ByteArrayOutputStream()
        try {
            withTestTlsTrust {
                assertThrows(IllegalArgumentException::class.java) {
                    Connection.download(
                        ConnectionConfig("https://127.0.0.1:${origin.address.port}"),
                        "https://127.0.0.1:${origin.address.port}/start",
                        out
                    )
                }
            }
            assertEquals(0, destinationHits.get())
            assertEquals(0, out.size())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun relativeHttpsRedirectStaysOnHttpsAndIsFollowed() {
        val origin = httpsServer()
        origin.createContext("/start") { exchange -> redirect(exchange, "/target") }
        origin.createContext("/target") { exchange -> ok(exchange, "ok") }
        val out = ByteArrayOutputStream()
        try {
            withTestTlsTrust {
                Connection.download(
                    ConnectionConfig("https://127.0.0.1:${origin.address.port}"),
                    "https://127.0.0.1:${origin.address.port}/start",
                    out
                )
            }
            assertEquals("ok", out.toString(Charsets.UTF_8.name()))
        } finally {
            stop(origin)
        }
    }

    @Test fun httpToHttpsUpgradeRedirectIsAllowed() {
        val secure = httpsServer()
        secure.createContext("/target") { exchange -> ok(exchange, "upgraded") }
        val origin = httpServer()
        origin.createContext("/start") { exchange ->
            redirect(exchange, "https://127.0.0.1:${secure.address.port}/target")
        }
        val out = ByteArrayOutputStream()
        try {
            withTestTlsTrust {
                Connection.download(
                    ConnectionConfig("http://127.0.0.1:${origin.address.port}"),
                    "http://127.0.0.1:${origin.address.port}/start",
                    out
                )
            }
            assertEquals("upgraded", out.toString(Charsets.UTF_8.name()))
        } finally {
            stop(origin, secure)
        }
    }

    @Test fun exactlyFiveDownloadRedirectHopsAreFollowed() {
        val server = httpServer()
        val hits = AtomicInteger()
        server.createContext("/hop") { exchange ->
            hits.incrementAndGet()
            val step = exchange.requestURI.rawQuery.substringAfter('=').toInt()
            if (step < 5) redirect(exchange, "/hop?i=${step + 1}") else ok(exchange, "ok")
        }
        val out = ByteArrayOutputStream()
        try {
            Connection.download(
                ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                "http://127.0.0.1:${server.address.port}/hop?i=0",
                out
            )
            assertEquals("ok", out.toString(Charsets.UTF_8.name()))
            assertEquals(6, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun sixthDownloadRedirectHopIsRejected() {
        val server = httpServer()
        val hits = AtomicInteger()
        server.createContext("/loop") { exchange ->
            hits.incrementAndGet()
            redirect(exchange, "/loop")
        }
        try {
            val error = assertThrows(IllegalStateException::class.java) {
                Connection.download(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                    "http://127.0.0.1:${server.address.port}/loop",
                    ByteArrayOutputStream()
                )
            }
            assertEquals("Too many redirects", error.message)
            assertEquals(6, hits.get())
        } finally {
            stop(server)
        }
    }

    @Test fun downgradeTargetsAreRejectedForRemoteHttpsBase() {
        val remoteBase = "https://files.example.com"
        for (target in listOf(
            "http://files.example.com/d/file.mkv",
            "http://localhost:5244/d/file.mkv",
            "http://127.0.0.1:5244/d/file.mkv",
            "http://[::1]:5244/d/file.mkv"
        )) {
            assertFalse(target, Connection.isSecureDownloadUrl(remoteBase, target))
            assertThrows(IllegalArgumentException::class.java) {
                Connection.requireSecureDownloadUrl(remoteBase, target)
            }
        }
        assertTrue(
            Connection.isSecureDownloadUrl(remoteBase, "https://files.example.com/d/file.mkv")
        )
    }

    @Test fun loopbackHttpBaseKeepsItsDocumentedLocalException() {
        // Pin current behaviour: the download policy is keyed on the
        // configured base, not on the previous hop. With a loopback-HTTP
        // base (local development), an HTTPS source redirecting to a
        // plain-HTTP loopback target is still allowed. Tightening this to
        // a previous-hop downgrade ban would be a deliberate policy change
        // and should update this test, not break it silently.
        val local = httpServer()
        local.createContext("/target") { exchange -> ok(exchange, "local") }
        val origin = httpsServer()
        origin.createContext("/start") { exchange ->
            redirect(exchange, "http://127.0.0.1:${local.address.port}/target")
        }
        val out = ByteArrayOutputStream()
        try {
            withTestTlsTrust {
                Connection.download(
                    ConnectionConfig("http://127.0.0.1:${local.address.port}"),
                    "https://127.0.0.1:${origin.address.port}/start",
                    out
                )
            }
            assertEquals("local", out.toString(Charsets.UTF_8.name()))
        } finally {
            stop(origin, local)
        }
    }

    private fun testSslContext(): SSLContext {
        val keyStore = KeyStore.getInstance("PKCS12")
        val bytes = Base64.getDecoder().decode(TEST_KEYSTORE_BASE64.replace(Regex("\\s"), ""))
        keyStore.load(ByteArrayInputStream(bytes), TEST_KEYSTORE_PASSWORD)
        val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        keyManagers.init(keyStore, TEST_KEYSTORE_PASSWORD)
        val trustManagers =
            TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        trustManagers.init(keyStore)
        return SSLContext.getInstance("TLS").apply {
            init(keyManagers.keyManagers, trustManagers.trustManagers, null)
        }
    }

    private fun <T> withTestTlsTrust(block: () -> T): T {
        val previous = HttpsURLConnection.getDefaultSSLSocketFactory()
        HttpsURLConnection.setDefaultSSLSocketFactory(testSslContext().socketFactory)
        try {
            return block()
        } finally {
            HttpsURLConnection.setDefaultSSLSocketFactory(previous)
        }
    }

    private companion object {
        val TEST_KEYSTORE_PASSWORD: CharArray = "changeit".toCharArray()

        // Throwaway self-signed PKCS12 (CN=127.0.0.1, SAN IP:127.0.0.1 /
        // DNS:localhost) generated only for these tests. See class KDoc.
        const val TEST_KEYSTORE_BASE64: String = """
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
"""
    }
}
