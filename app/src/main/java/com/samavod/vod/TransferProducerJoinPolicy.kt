package com.samavod.vod

/**
 * Decides how long to wait for the download producer after the upload side
 * has already returned. Upload success means the declared bytes were sent,
 * so only a short tail (EOF/close) may remain: waiting forever would hang
 * the whole transfer if the upload stopped consuming and the producer is
 * blocked on the bounded pipe, and a plain join() also ignores cancellation.
 */
internal object TransferProducerJoinPolicy {
    const val POLL_MILLIS = 50L
    const val GRACE_MILLIS = 10_000L

    enum class Decision { WAIT, DONE, CANCELLED, TIMED_OUT }

    fun decide(producerAlive: Boolean, cancelled: Boolean, waitedMillis: Long): Decision = when {
        !producerAlive -> Decision.DONE
        cancelled -> Decision.CANCELLED
        waitedMillis >= GRACE_MILLIS -> Decision.TIMED_OUT
        else -> Decision.WAIT
    }
}
