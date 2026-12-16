package com.samavod.vod

/**
 * The service-side control state machine for a remote scan run.
 *
 * `RemoteScanService` prepares the scanner on a worker thread while pause/resume/cancel intents can
 * already arrive. This gate is the only place that decides what happens to a request that lands
 * before the scanner exists, so the decision is testable without threads, sleeps or `isAlive`.
 *
 * Every public method is synchronous and guarded by one lock; attaching a new run applies (and
 * clears) the requests that were remembered for it, and detaching drops requests that belonged to
 * the run that just ended so they can never leak into the next one.
 */
internal class ScanControlGate {
    private val lock = Any()
    private var scanner: RemoteLibraryScanner? = null
    private var pendingCancel = false
    private var pendingPause: Boolean? = null
    private var pendingPauseStop = false

    /**
     * Publishes [next] as the run that external control now reaches and applies every request
     * observed before this moment. Returns true when a cancel was waiting for this run.
     */
    fun attach(next: RemoteLibraryScanner): Boolean = synchronized(lock) {
        scanner = next
        val cancelledNow = pendingCancel
        if (pendingCancel) {
            pendingCancel = false
            next.cancel()
        }
        pendingPause?.let { value ->
            next.pause(value)
            pendingPause = null
        }
        if (pendingPauseStop) {
            pendingPauseStop = false
            next.requestPauseStop()
        }
        cancelledNow
    }

    /** True when a scanner is published, i.e. the request reached a live run. */
    fun pause(): Boolean = synchronized(lock) {
        pendingPause = true
        scanner?.pause(true)
        scanner != null
    }

    /**
     * Pause and end the foreground service: the live run unwinds at its next checkpoint
     * (or the request is remembered for the run about to be published). True when a scanner
     * is published.
     */
    fun pauseStop(): Boolean = synchronized(lock) {
        pendingPause = true
        pendingPauseStop = true
        scanner?.requestPauseStop()
        scanner != null
    }

    fun resume(): Boolean = synchronized(lock) {
        pendingPause = false
        scanner?.pause(false)
        scanner != null
    }

    /** True when a scanner is published, i.e. the request reached a live run. */
    fun cancel(): Boolean = synchronized(lock) {
        pendingCancel = true
        scanner?.cancel()
        scanner != null
    }

    /** The run finished: forget its scanner and any request that belonged to it. */
    fun detach() = synchronized(lock) {
        scanner = null
        pendingCancel = false
        pendingPause = null
        pendingPauseStop = false
    }

    fun current(): RemoteLibraryScanner? = synchronized(lock) { scanner }

    /** Test-visible snapshot: (cancel waiting, pause waiting, scanner published). */
    internal fun pending(): Triple<Boolean, Boolean?, Boolean> =
        synchronized(lock) { Triple(pendingCancel, pendingPause, scanner != null) }
}
