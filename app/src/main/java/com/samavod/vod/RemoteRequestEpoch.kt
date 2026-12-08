package com.samavod.vod

/**
 * Monotonic request epoch for asynchronous File Manager work.
 *
 * A response may update browser state only while its captured epoch is current.
 * Starting a newer request or invalidating the browser makes older responses stale.
 */
internal class RemoteRequestEpoch {
    private var current: Int = 0

    @Synchronized
    fun begin(): Int = ++current

    @Synchronized
    fun invalidate(): Int = ++current

    @Synchronized
    fun isCurrent(epoch: Int): Boolean = epoch == current
}
