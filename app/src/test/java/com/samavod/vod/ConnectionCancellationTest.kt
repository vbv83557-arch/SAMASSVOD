package com.samavod.vod

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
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

    @Test fun cancellingActiveOpenListSearchDisconnectsTheRequest() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val started = CountDownLatch(1)
        val requestPath = AtomicReference<String>()
        server.createContext("/") { exchange ->
            requestPath.set(exchange.requestURI.path)
            started.countDown()
            try {
                exchange.requestBody.use { input -> while (input.read() != -1) { } }
                Thread.sleep(500)
                val body = """{"code":200,"data":{"content":[],"total":0}}""".toByteArray()
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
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
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                    "/api/fs/search",
                    "POST",
                    """{"parent":"/","keywords":"movie","scope":0,"page":1,"per_page":100,"password":""}""",
                    cancellation
                )
            } catch (error: Throwable) {
                failure.set(error)
            }
        }
        worker.start()
        try {
            assertTrue("The OpenList search request should reach the local server; worker failure: ${failure.get()}", started.await(5, TimeUnit.SECONDS))
            assertEquals("/api/fs/search", requestPath.get())
            cancellation.cancel()
            worker.join(3000)
            assertTrue("The cancelled search should stop its worker", !worker.isAlive)
            assertTrue("The cancelled search should not report success", failure.get() != null)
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
    @Test fun cancellingActiveOpenListMutationDisconnectsTheRequest() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val started = CountDownLatch(1)
        server.createContext("/api/fs/copy") { exchange ->
            exchange.requestBody.use { input -> while (input.read() != -1) { } }
            started.countDown()
            try {
                Thread.sleep(500)
                val body = """{"code":200,"message":"ok"}""".toByteArray()
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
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
                Connection.request(
                    ConnectionConfig("http://127.0.0.1:${server.address.port}"),
                    "/api/fs/copy",
                    "POST",
                    """{"src_dir":"/source","dst_dir":"/target","names":["item.mkv"]}""",
                    cancellation
                )
            } catch (error: Throwable) {
                failure.set(error)
            }
        }
        worker.start()
        try {
            assertTrue("The OpenList mutation request should reach the local server; worker failure: ${failure.get()}", started.await(3, TimeUnit.SECONDS))
            cancellation.cancel()
            worker.join(3000)
            assertTrue("The cancelled request should stop its worker", !worker.isAlive)
            assertTrue("The cancelled request should not report success", failure.get() != null)
        } finally {
            cancellation.cancel()
            server.stop(0)
        }
    }

    @Test fun cancellingActiveOpenListUploadClosesTheSourceStream() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val started = CountDownLatch(1)
        server.createContext("/api/fs/put") { exchange ->
            try {
                exchange.requestBody.use { input ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        started.countDown()
                        Thread.sleep(10)
                    }
                }
                val body = """{"code":200,"message":"ok"}""".toByteArray()
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            } catch (_: Exception) {
                // The client is expected to close the request body and disconnect.
            } finally {
                try { exchange.close() } catch (_: Exception) {}
            }
        }
        server.start()
        val cancellation = RequestCancellation()
        val failure = AtomicReference<Throwable?>()
        val bytes = ByteArray(4 * 1024 * 1024)
        val worker = Thread {
            try {
                OpenListApi(ConnectionConfig("http://127.0.0.1:${server.address.port}"))
                    .upload("/destination.bin", bytes.inputStream(), bytes.size.toLong(), cancellation = cancellation)
            } catch (error: Throwable) {
                failure.set(error)
            }
        }
        worker.start()
        try {
            assertTrue("The upload body should reach the local server", started.await(3, TimeUnit.SECONDS))
            cancellation.cancel()
            worker.join(3000)
            assertTrue("The cancelled upload should stop its worker", !worker.isAlive)
            assertTrue("The cancelled upload should not report success", failure.get() != null)
        } finally {
            cancellation.cancel()
            server.stop(0)
        }
    }

}
