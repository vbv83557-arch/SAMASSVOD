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

/**
 * Gap 28 (named extension after map 262's six): the persisted
 * safe-retry flag behind [OperationQueue.canRetry] after a restart.
 * Existing tests only ever store the exact happy-path payload
 * {"safeRetryAfterProgress":true}; the private parser that decides
 * whether a partially-progressed operation may run again was never
 * pinned for the other spellings a stored/restored resume payload can
 * carry. Reading a non-safe payload as safe re-runs work that may
 * already have mutated the remote; reading a safe one as unsafe only
 * loses the retry. Behaviour is pinned as-is, including where
 * [OperationQueue.retry] itself does not re-check the flag.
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
    fun retryItselfDoesNotRecheckThePersistedSafetyFlag() {
        // Documented as-is, not fixed in this slice: canRetry (the UI
        // gate) refuses an operation never declared safe, but a direct
        // retry() call only checks status and recovery work, so it
        // still re-runs it and marks the origin Retried on success.
        val dbQueue = newQueue()
        val done = CountDownLatch(1)
        dbQueue.setRecoveryResolver {
            OperationWork { work ->
                work.progress(1)
                done.countDown()
            }
        }
        val id = storedTask("""{"safeRetryAfterProgress":false}""")

        assertFalse(dbQueue.canRetry(id))
        val retryId = dbQueue.retry(id)

        assertNotNull(retryId)
        assertTrue(done.await(5, TimeUnit.SECONDS))
        // The origin flips to Retried once the retry completes; poll
        // briefly because completion is recorded by the worker thread.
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
