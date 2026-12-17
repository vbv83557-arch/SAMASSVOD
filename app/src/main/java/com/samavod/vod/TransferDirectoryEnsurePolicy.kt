package com.samavod.vod

/**
 * Decision table for making sure a transfer destination directory exists.
 *
 * The first listing can fail transiently, or another client can create the
 * directory between that listing and our create call. In both cases the
 * create then fails with "already exists" even though the destination is
 * exactly what the transfer needs. A single fresh re-listing after a failed
 * create separates that harmless race from a real failure: only a directory
 * that is listable right now counts as ensured, so an auth/network failure
 * is never papered over.
 */
internal object TransferDirectoryEnsurePolicy {
    enum class Probe { EXISTS, FAILED, CANCELLED, INDETERMINATE }
    enum class Decision { ENSURED, CREATE, RECHECK, CANCELLED, FAIL }

    /** What to do after probing the destination directory. */
    fun afterProbe(probe: Probe): Decision = when (probe) {
        Probe.EXISTS -> Decision.ENSURED
        Probe.FAILED -> Decision.CREATE
        Probe.CANCELLED -> Decision.CANCELLED
        Probe.INDETERMINATE -> Decision.FAIL
    }

    /** What to do after the create attempt for a directory that probed missing. */
    fun afterCreate(create: Probe): Decision = when (create) {
        Probe.EXISTS -> Decision.ENSURED
        // Failed or indeterminate create may still mean "someone else made
        // it first" or "the first probe was transient": verify once, fresh.
        Probe.FAILED, Probe.INDETERMINATE -> Decision.RECHECK
        Probe.CANCELLED -> Decision.CANCELLED
    }

    /** Final verdict from the fresh re-listing after a failed create. */
    fun afterRecheck(recheck: Probe): Decision = when (recheck) {
        Probe.EXISTS -> Decision.ENSURED
        Probe.CANCELLED -> Decision.CANCELLED
        Probe.FAILED, Probe.INDETERMINATE -> Decision.FAIL
    }
}
