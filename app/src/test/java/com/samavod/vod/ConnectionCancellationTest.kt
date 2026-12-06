package com.samavod.vod

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ConnectionCancellationTest {
    @Test fun cancellingActiveDownloadClosesTheHttpRequest() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val started = CountDownLatch(1)
        server.createContext("/media") { exchange ->
            exchange.sendResponseHeaders(200, 0)
            started.countDown()
            try {
                val chunk = ByteArray(8 * 1024)
                repeat(512) {
                    exchange.responseBody.write(chunk)
                    exchange.responseBody.flush()
                    Thread.sleep(15)
                }
            } catch (_: Exception) {
                // The client is expected to disconnect after cancellation.
            } finally {
                try { exchange.close() } catch (_: Exception) {}
            }
        }
        server.start()
        val cancellation = RequestCancellation()
        val failure = AtomicReference<Throwable?>()
        val worker = Thread {
            try {
                Connection.download(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                    "http://127.0.0.1:${server.address.port}/media",
                    ByteArrayOutputStream(),
                    cancellation
                )
            } catch (error: Throwable) {
                failure.set(error)
            }
        }
        try {
            worker.start()
            assertTrue("HTTP download should start", started.await(3, TimeUnit.SECONDS))
            Thread.sleep(100)
            cancellation.cancel()
            worker.join(3000)
            assertTrue("Cancellation must release the transfer worker", !worker.isAlive)
            assertTrue("Cancelled request must not report success", failure.get() != null)
            assertTrue(cancellation.isCancelled)
        } finally {
            cancellation.cancel()
            server.stop(0)
        }
    }

    @Test fun cancellingBeforeDownloadPreventsOpeningTheRequest() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.start()
        val cancellation = RequestCancellation()
        cancellation.cancel()
        try {
            Connection.download(
                ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                "http://127.0.0.1:${server.address.port}/media",
                ByteArrayOutputStream(),
                cancellation
            )
            fail("A cancelled request must not start")
        } catch (expected: InterruptedException) {
            assertTrue(expected.message.orEmpty().contains("cancel"))
        } finally {
            server.stop(0)
        }
    }
}
