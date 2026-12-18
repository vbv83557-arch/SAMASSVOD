package com.samavod.vod

import android.content.Context

/**
 * Local-only counters for legacy credential paths (pre-AAD SecureStore
 * entries and the legacy token key). Measurement only: recording never
 * changes read/migration behaviour and stores no secret, entry name, or
 * account URL — just an event name, a count, and a last-seen timestamp.
 * Used to prove the legacy paths are unused before they are removed.
 */
class LegacyUsageCounters(context: Context) {
    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun record(event: String) {
        runCatching {
            synchronized(lock) {
                val count = preferences.getLong(countKey(event), 0L)
                // commit(), not apply(): these events are rare and their
                // call sites already commit in SecureStore.put/remove, so
                // the synchronous write is negligible here and prevents a
                // process kill right after a rare event from losing it
                // (a false zero would corrupt the removal evidence).
                preferences.edit()
                    .putLong(countKey(event), count + 1)
                    .putLong(lastSeenKey(event), System.currentTimeMillis())
                    .commit()
            }
        }
        AppLog.info("LEGACY_USAGE", event)
    }

    fun snapshot(): Map<String, Long> = EVENTS.associateWith {
        preferences.getLong(countKey(it), 0L)
    }

    fun lastSeenSnapshot(): Map<String, Long> = EVENTS.associateWith {
        preferences.getLong(lastSeenKey(it), 0L)
    }

    /**
     * Plain-text diagnostic read of every counter, for the logs screen
     * (wiring is Maher's, it passes through MainActivity). Counts and
     * timestamps only: no secret, entry name, account, or URL can appear
     * here because none is ever stored. A zero line is a read zero, not
     * the absence of a log line, which is what the monitoring gates need.
     */
    fun diagnosticText(): String {
        val counts = snapshot()
        val lastSeen = lastSeenSnapshot()
        return buildString {
            appendLine("legacy_usage_v1")
            for (event in EVENTS) {
                val seen = lastSeen[event] ?: 0L
                append(event).append('=').append(counts[event] ?: 0L)
                append(" last_seen=")
                append(if (seen > 0L) seen.toString() else "never")
                appendLine()
            }
        }.trimEnd()
    }

    private fun countKey(event: String) = "count:$event"
    private fun lastSeenKey(event: String) = "last_seen:$event"

    companion object {
        private const val PREFERENCES_NAME = "legacy_usage_v1"
        private val lock = Any()

        const val NO_AAD_READ = "legacy_no_aad_read"
        const val NO_AAD_REWRITE_FAILED = "legacy_no_aad_rewrite_failed"
        const val TOKEN_MIGRATED = "legacy_token_migrated"
        const val TOKEN_MIGRATE_WRITE_FAILED = "legacy_token_migrate_write_failed"
        const val TOKEN_CORRUPT_CURRENT = "legacy_token_corrupt_current"
        const val TOKEN_CORRUPT_LEGACY = "legacy_token_corrupt_legacy"
        const val CLEANUP_FAILED = "legacy_cleanup_failed"

        val EVENTS = listOf(
            NO_AAD_READ, NO_AAD_REWRITE_FAILED, TOKEN_MIGRATED,
            TOKEN_MIGRATE_WRITE_FAILED, TOKEN_CORRUPT_CURRENT,
            TOKEN_CORRUPT_LEGACY, CLEANUP_FAILED
        )
    }
}
