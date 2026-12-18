package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Gap 28 (named extension after map 262's six): the persisted
 * safe-retry flag behind [OperationQueue.canRetry] after a restart.
 * Existing tests only ever store the exact happy-path payload
 * {"safeRetryAfterProgress":true}; the private parser that decides
 * whether a partially-progressed operation may run again was never
 * pinned for the other spellings a stored/restored resume payload can
 * carry. Reading a non-safe payload as safe re-runs work that may
 * already have mutated the remote; reading a safe one as unsafe only
 * loses the retry. [OperationQueue.retry] itself re-checks the same
 * flag, so a direct caller cannot bypass the [OperationQueue.canRetry]
 * gate.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OperationQueuePersistedRetrySafetyTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null
    private var queue: OperationQueue? = null
    private var sequence = 0

    @After
    fun cleanUp() {
        queue?.close()
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    private fun newQueue(): OperationQueue {
        val db = ScanDatabase(context)
        database = db
        return OperationQueue(db).also {
            queue = it
            it.setRecoveryResolver { OperationWork { work -> work.progress(1) } }
        }
    }

    private fun storedTask(
        payload: String,
        status: String = "Failed"
    ): Long {
        val db = database!!
        val id = db.newTask(
            "Download",
            "/remote/item-${sequence++}.mkv",
            "content://downloads/item.mkv",
            1,
            payload
        )
        db.updateTask(id, status)
        return id
    }

    @Test
    fun exactAndStringTruePayloadsAreSafeAfterRestart() {
        val dbQueue = newQueue()

        assertTrue(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":true}""")))
        // Extra recovery fields beside the flag do not hide it.
        assertTrue(
            dbQueue.canRetry(
                storedTask("""{"account":"https://list.example","safeRetryAfterProgress":true}""")
            )
        )
        // org.json optBoolean also accepts the string spellings.
        assertTrue(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":"true"}""")))
        assertTrue(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":"TRUE"}""")))
        // A cancelled safe operation is retryable, not only a failed one.
        assertTrue(
            dbQueue.canRetry(
                storedTask("""{"safeRetryAfterProgress":true}""", status = "Cancelled")
            )
        )
    }

    @Test
    fun absentFalseAndNonBooleanPayloadsAreNotSafe() {
        val dbQueue = newQueue()

        assertFalse(dbQueue.canRetry(storedTask("")))
        assertFalse(dbQueue.canRetry(storedTask("{}")))
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":false}""")))
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":"false"}""")))
        // Only a JSON boolean (or its string spelling) counts: a truthy
        // number, a "yes", JSON null and a differently-cased key do not.
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":1}""")))
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":"yes"}""")))
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":null}""")))
        assertFalse(dbQueue.canRetry(storedTask("""{"SafeRetryAfterProgress":true}""")))
        // The flag nested one level down is not the operation's flag.
        assertFalse(
            dbQueue.canRetry(storedTask("""{"resume":{"safeRetryAfterProgress":true}}"""))
        )
    }

    @Test
    fun malformedPayloadsFailClosed() {
        val dbQueue = newQueue()

        assertFalse(dbQueue.canRetry(storedTask("{")))
        assertFalse(dbQueue.canRetry(storedTask("""{"safeRetryAfterProgress":}""")))
        assertFalse(dbQueue.canRetry(storedTask("[true]")))
        assertFalse(dbQueue.canRetry(storedTask("safeRetryAfterProgress=true")))
        // Duplicate keys: the last spelling wins, in both directions.
        assertTrue(
            dbQueue.canRetry(
                storedTask("""{"safeRetryAfterProgress":false,"safeRetryAfterProgress":true}""")
            )
        )
        assertFalse(
            dbQueue.canRetry(
                storedTask("""{"safeRetryAfterProgress":true,"safeRetryAfterProgress":false}""")
            )
        )
    }

    @Test
    fun safePayloadAloneDoesNotRetryNonTerminalOrUnknownTasks() {
        val dbQueue = newQueue()
        val safe = """{"safeRetryAfterProgress":true}"""

        for (status in listOf("Waiting", "Running", "Paused", "Completed", "Retried")) {
            assertFalse(
                "status $status must not be retryable",
                dbQueue.canRetry(storedTask(safe, status = status))
            )
        }
        assertFalse(dbQueue.canRetry(999_999L))
        assertNull(dbQueue.retry(999_999L))
        assertNull(dbQueue.retry(storedTask(safe, status = "Completed")))
    }

    @Test
    fun safePayloadWithoutRecoveryWorkIsNotRetryable() {
        val dbQueue = newQueue()
        val id = storedTask("""{"safeRetryAfterProgress":true}""")

        dbQueue.setRecoveryResolver { null }

        assertFalse(dbQueue.canRetry(id))
        assertNull(dbQueue.retry(id))
    }

    @Test
    fun retryItselfRechecksThePersistedSafetyFlag() {
        // canRetry (the UI gate) refuses an operation never declared
        // safe, and a direct retry() call now refuses it too: null, no
        // retry task created, the origin keeps its status and the
        // recovery work never runs.
        val dbQueue = newQueue()
        val invocations = AtomicInteger()
        dbQueue.setRecoveryResolver {
            OperationWork { work ->
                invocations.incrementAndGet()
                work.progress(1)
            }
        }
        val id = storedTask("""{"safeRetryAfterProgress":false}""")
        val taskCountBefore = database!!.tasks().size

        assertFalse(dbQueue.canRetry(id))
        assertNull(dbQueue.retry(id))

        assertEquals("Failed", database!!.taskById(id)?.status)
        assertEquals(taskCountBefore, database!!.tasks().size)
        assertEquals(0, invocations.get())
    }

    @Test
    fun retryRefusesEveryUnsafePersistedFlagSpelling() {
        val dbQueue = newQueue()
        val invocations = AtomicInteger()
        dbQueue.setRecoveryResolver {
            OperationWork { work ->
                invocations.incrementAndGet()
                work.progress(1)
            }
        }
        val unsafePayloads = listOf(
            "",
            "{}",
            """{"safeRetryAfterProgress":false}""",
            """{"safeRetryAfterProgress":"false"}""",
            """{"safeRetryAfterProgress":1}""",
            """{"safeRetryAfterProgress":"yes"}""",
            """{"safeRetryAfterProgress":null}""",
            """{"SafeRetryAfterProgress":true}""",
            """{"resume":{"safeRetryAfterProgress":true}}""",
            "{",
            """{"safeRetryAfterProgress":true,"safeRetryAfterProgress":false}"""
        )

        for (payload in unsafePayloads) {
            val id = storedTask(payload)
            val taskCountBefore = database!!.tasks().size

            assertNull("payload $payload must not retry", dbQueue.retry(id))
            assertEquals("Failed", database!!.taskById(id)?.status)
            assertEquals(taskCountBefore, database!!.tasks().size)
        }
        // A cancelled unsafe operation is refused the same way.
        val cancelledId = storedTask(
            """{"safeRetryAfterProgress":false}""",
            status = "Cancelled"
        )
        val taskCountBefore = database!!.tasks().size
        assertNull(dbQueue.retry(cancelledId))
        assertEquals("Cancelled", database!!.taskById(cancelledId)?.status)
        assertEquals(taskCountBefore, database!!.tasks().size)
        assertEquals(0, invocations.get())
    }

    @Test
    fun retryStillRunsSafePersistedFlagSpellings() {
        // The same parser decides: the string spelling canRetry accepts
        // also retries, completing and marking the origin Retried.
        val dbQueue = newQueue()
        val done = CountDownLatch(1)
        dbQueue.setRecoveryResolver {
            OperationWork { work ->
                work.progress(1)
                done.countDown()
            }
        }
        val id = storedTask("""{"safeRetryAfterProgress":"true"}""")

        assertTrue(dbQueue.canRetry(id))
        val retryId = dbQueue.retry(id)

        assertNotNull(retryId)
        assertTrue(done.await(5, TimeUnit.SECONDS))
        val deadline = System.currentTimeMillis() + 5_000
        while (database!!.taskById(id)?.status != "Retried" &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(25)
        }
        assertEquals("Retried", database!!.taskById(id)?.status)
        assertEquals("Completed", database!!.taskById(retryId!!)?.status)
    }
}
