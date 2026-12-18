package com.samavod.vod

import java.util.Locale

/**
 * Item 79: when a remote-inventory entry was first seen, outside
 * MainActivity.
 *
 * `remote_inventory.added_at` follows the favorites stamp: 0 means
 * unknown (rows stored before the column existed) and is never
 * backfilled with an invented time by the migration. The first scan
 * (or save/restore) that actually sees the entry stamps it, later
 * scans preserve that original stamp instead of refreshing it, and a
 * restored/hand-edited future stamp clamps to now so it cannot pin
 * the entry at the top of "recently added" forever.
 */
// Public, unlike the other policy objects: ScanDatabase's public
// remoteInventoryRecentlyAdded() returns Row, and a public function
// cannot expose an internal type.
object RemoteInventoryAddedAtPolicy {

    data class Row(
        val account: String,
        val name: String,
        val path: String,
        val addedAt: Long
    )

    /** Future clamps to [now]; non-positive stays 0 = unknown. */
    fun sane(addedAt: Long, now: Long): Long =
        if (addedAt <= 0L || now <= 0L) 0L else addedAt.coerceAtMost(now)

    /**
     * Stamp for an entry being written now: a known original stamp is
     * preserved (clamped if it was stored in the future); an unknown
     * or absent one becomes [now], its first known appearance.
     */
    fun stamp(existing: Long?, now: Long): Long {
        val known = sane(existing ?: 0L, now)
        return if (known > 0L) known else now.coerceAtLeast(0L)
    }

    /**
     * Restore merge: the earliest known stamp of the stored row and
     * the backup row wins; if neither is known the restore itself is
     * the first known appearance and stamps [now].
     */
    fun resolve(existing: Long?, restored: Long, now: Long): Long {
        val known = listOf(sane(existing ?: 0L, now), sane(restored, now))
            .filter { it > 0L }
            .minOrNull()
        return known ?: now.coerceAtLeast(0L)
    }

    /**
     * "Recently added": newest stamp first, unknown (0) after every
     * stamped row rather than pretending to be the oldest addition,
     * and a deterministic name/path/account tie-break so equal stamps
     * (or two unknowns) never shuffle between renders. Returned rows
     * carry the sanitised stamp.
     */
    fun sortedRecentlyAdded(rows: List<Row>, now: Long): List<Row> =
        rows.map { it.copy(addedAt = sane(it.addedAt, now)) }
            .sortedWith(
                compareByDescending<Row> {
                    if (it.addedAt > 0L) it.addedAt else Long.MIN_VALUE
                }
                    .thenBy { it.name.trim().lowercase(Locale.ROOT) }
                    .thenBy { it.path }
                    .thenBy { it.account }
            )
}
