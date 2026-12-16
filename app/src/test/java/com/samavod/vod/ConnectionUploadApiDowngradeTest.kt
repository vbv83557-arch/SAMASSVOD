package com.samavod.vod

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.sun.net.httpserver.HttpsConfigurator
import com.sun.net.httpserver.HttpsServer
import java.io.ByteArrayInputStream
import java.net.InetSocketAddress
import java.security.KeyStore
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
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
 * Batch 6 task 5: HTTPS -> HTTP downgrade rejection in the API request and
 * upload paths (the download path is covered by
 * ConnectionDownloadRedirectDowngradeTest, #273).
 *
 * - Connection.request follows redirects manually and only to the exact
 *   same origin (scheme + host + port), so an HTTPS origin redirecting to
 *   plain HTTP -- same host or not -- is blocked before the Authorization
 *   header or body can be sent in cleartext.
 * - Connection.upload never follows redirects at all: a 3xx from an HTTPS
 *   origin is surfaced as an error and the plaintext destination is never
 *   contacted, so neither credentials nor the uploaded body are replayed.
 * - A remote plain-HTTP base URL is rejected up front for both paths.
 *
 * The HTTPS origin reuses the throwaway self-signed test keystore from the
 * download downgrade test (SAN IP:127.0.0.1 / DNS:localhost, password
 * "changeit"), trusted only inside [withTestTlsTrust]. It protects nothing
 * and must never be used outside these tests.
 */
class ConnectionUploadApiDowngradeTest {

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

    @Test fun httpsApiRedirectToPlainHttpIsBlockedBeforeCredentialsAreSent() {
        val destination = httpServer()
        val destinationHits = AtomicInteger()
        val destinationAuth = AtomicReference<String?>()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            destinationAuth.set(exchange.requestHeaders.getFirst("Authorization"))
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        val origin = httpsServer()
        origin.createContext("/api/fs/list") { exchange ->
            redirect(exchange, "http://127.0.0.1:${destination.address.port}/steal", 307)
        }
        try {
            val error = withTestTlsTrust {
                assertThrows(IllegalStateException::class.java) {
                    Connection.request(
                        ConnectionConfig(
                            "https://127.0.0.1:${origin.address.port}",
                            "Bearer <redacted>"
                        ),
                        "/api/fs/list",
                        method = "POST",
                        body = "{}"
                    )
                }
            }
            assertEquals("Cross-origin API redirect blocked", error.message)
            assertEquals(0, destinationHits.get())
            assertEquals(null, destinationAuth.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun httpsUploadRedirectToPlainHttpIsRejectedAndBodyNotReplayed() {
        val destination = httpServer()
        val destinationHits = AtomicInteger()
        destination.createContext("/steal") { exchange ->
            destinationHits.incrementAndGet()
            exchange.requestBody.readBytes()
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        val origin = httpsServer()
        origin.createContext("/api/fs/put") { exchange ->
            exchange.requestBody.readBytes()
            redirect(exchange, "http://127.0.0.1:${destination.address.port}/steal", 307)
        }
        try {
            val error = withTestTlsTrust {
                assertThrows(IllegalStateException::class.java) {
                    Connection.upload(
                        ConnectionConfig(
                            "https://127.0.0.1:${origin.address.port}",
                            "Bearer <redacted>"
                        ),
                        "/movie.mkv",
                        "secret-bytes".byteInputStream(),
                        12
                    )
                }
            }
            assertTrue(error.message.orEmpty().startsWith("HTTP 307"))
            assertEquals(0, destinationHits.get())
        } finally {
            stop(origin, destination)
        }
    }

    @Test fun remotePlainHttpBaseIsRejectedForApiAndUploadBeforeNetwork() {
        val config = ConnectionConfig("http://files.example.com", "Bearer <redacted>")
        assertThrows(IllegalArgumentException::class.java) {
            Connection.request(config, "/api/fs/list")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Connection.upload(config, "/movie.mkv", "x".byteInputStream(), 1)
        }
    }

    @Test fun sameOriginTreatsSchemeDowngradeAsDifferentOrigin() {
        assertFalse(
            Connection.sameOrigin(
                "https://files.example.com",
                "http://files.example.com/api/fs/list"
            )
        )
        assertFalse(
            Connection.sameOrigin(
                "https://files.example.com:5244",
                "http://files.example.com:5244/api/fs/list"
            )
        )
        assertTrue(
            Connection.sameOrigin(
                "https://files.example.com",
                "https://files.example.com/api/fs/list"
            )
        )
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
        // Throwaway self-signed PKCS12 copied from
        // ConnectionDownloadRedirectDowngradeTest. See class KDoc.
        val TEST_KEYSTORE_PASSWORD: CharArray = "changeit".toCharArray()

        // Throwaway self-signed PKCS12 (CN=127.0.0.1, SAN IP:127.0.0.1 /
        // DNS:localhost) generated only for these tests. See class KDoc.
        const val TEST_KEYSTORE_BASE64: String = """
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
"""
    }
}
