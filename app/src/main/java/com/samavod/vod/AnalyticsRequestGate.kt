package com.samavod.vod

import java.util.concurrent.atomic.AtomicLong

/**
 * Prevents older background analytics requests from replacing newer filter or
 * refresh results. The UI still checks its visible section before rendering.
 */
class AnalyticsRequestGate {
    private val generation = AtomicLong(0L)

    fun begin(): Long = generation.incrementAndGet()

    fun isCurrent(requestGeneration: Long): Boolean =
        requestGeneration == generation.get()

    fun invalidate(): Long = generation.incrementAndGet()
}
