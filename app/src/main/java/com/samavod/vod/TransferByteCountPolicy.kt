package com.samavod.vod

/**
 * Byte-count verdict for one streamed file transfer (P13, item 113).
 *
 * The upload declares the listed size up front, but nothing counted what the
 * download actually produced: a truncated source stream could leave the
 * upload waiting for bytes that never arrive (or store a short file that only
 * the later size check catches), and an over-long stream would be pushed past
 * the declared length. Counting in the pipe lets the transfer abort early on
 * overflow and fail with a precise reason on underflow, before any source
 * deletion is considered.
 */
internal object TransferByteCountPolicy {
    enum class Verdict { MATCH, TRUNCATED, OVERFLOW, UNKNOWN_EXPECTED }

    /** True when [counted] already exceeds a known [expected] size. */
    fun exceeds(counted: Long, expected: Long): Boolean =
        expected >= 0 && counted > expected

    fun verdict(counted: Long, expected: Long): Verdict = when {
        expected < 0 -> Verdict.UNKNOWN_EXPECTED
        counted < expected -> Verdict.TRUNCATED
        counted > expected -> Verdict.OVERFLOW
        else -> Verdict.MATCH
    }

    /** Only an exact match (or an unknown listed size) may proceed. */
    fun mayProceed(counted: Long, expected: Long): Boolean =
        verdict(counted, expected) == Verdict.MATCH ||
            verdict(counted, expected) == Verdict.UNKNOWN_EXPECTED
}
