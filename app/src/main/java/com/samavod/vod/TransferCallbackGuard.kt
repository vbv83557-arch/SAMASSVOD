package com.samavod.vod

/**
 * Observer callbacks (progress/status/result) must never change the outcome
 * of a transfer. Before this guard, a throwing progress callback after a
 * verified copy (and, for a move, after the source was already deleted) was
 * caught as an item failure: remaining items were reported NOT_ATTEMPTED and
 * the caller could retry an already-completed move. In the failure path a
 * throwing callback also masked the original transfer error and stopped the
 * NOT_ATTEMPTED notifications for the rest of the batch.
 *
 * Ordinary callback failures are therefore swallowed; only VM-level errors
 * (out of memory etc.) still propagate, since continuing is not safe then.
 */
internal object TransferCallbackGuard {
    fun run(callback: () -> Unit) {
        try {
            callback()
        } catch (error: VirtualMachineError) {
            throw error
        } catch (_: Throwable) {
            // Reporting must not fail, mask, or duplicate the transfer itself.
        }
    }
}
