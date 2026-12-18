package com.samavod.vod

internal data class CloudDuplicateCleanupPlan(
    val deletableKeys: Set<String>,
    val retainedKeys: Set<String>,
    val reviewOnlyKeys: Set<String> = emptySet()
)

/** Keeps at least one verified cloud copy in every duplicate group touched by a delete request. */
internal object CloudDuplicateCleanupPolicy {
    /** Cancellation from a repository verification must stop the whole destructive batch. */
    fun throwIfCancelled(result: ApiResult<*>) {
        if (result == ApiResult.Cancelled) throw InterruptedException("Cloud duplicate verification cancelled")
    }

    // Canonical identity: spelling twins of one account/path are the same
    // physical copy, so they must never count as two copies where one can
    // be deleted while the "survivor" is itself.
    fun key(item: CloudDuplicateItem): String =
        AccountTokenKey.normalize(item.account.baseUrl) + "::" +
            RemoteInventoryPolicy.canonicalPath(item.file.path)

    /** One distinct item with its key built exactly once (P0-04 large inventories). */
    private class Keyed(val item: CloudDuplicateItem, val key: String)

    /**
     * Newest by (modified, path, baseUrl) with each timestamp parsed once.
     * The previous comparator re-parsed both dates on every comparison.
     * A strictly-greater scan keeps the first maximum, exactly like maxWith.
     */
    /**
     * Duplicate timestamps compare in one unit: a numeric epoch in
     * seconds (the same range OrganizationRuleEngine already scales)
     * is normalised to millis before comparison with ISO values, so a
     * 2026 epoch-seconds copy is not read as January 1970 and picked
     * as older than a genuinely older ISO copy. Epoch millis and ISO
     * values keep their exact meaning.
     */
    private fun duplicateModifiedMillis(value: String): Long? {
        val trimmed = value.trim()
        trimmed.toLongOrNull()?.let {
            return if (it in -100_000_000_000L..100_000_000_000L) it * 1000L else it
        }
        return RemoteEntrySorter.modifiedMillis(trimmed)
    }

    private fun newest(items: List<Keyed>): Keyed? {
        var best: Keyed? = null
        var bestMillis = Long.MIN_VALUE
        for (candidate in items) {
            val millis = duplicateModifiedMillis(candidate.item.file.modified)
                ?: Long.MIN_VALUE
            val current = best
            if (current == null || millis > bestMillis ||
                (millis == bestMillis &&
                    (candidate.item.file.path > current.item.file.path ||
                        (candidate.item.file.path == current.item.file.path &&
                            candidate.item.account.baseUrl > current.item.account.baseUrl)))
            ) {
                best = candidate
                bestMillis = millis
            }
        }
        return best
    }

    /**
     * Auto-select only when every file has a parseable timestamp and at least one is strictly
     * older. Unknown or tied timestamps require explicit manual selection.
     */
    fun olderKeys(groups: List<RemoteDuplicateGroup>): Set<String> {
        val older = linkedSetOf<String>()
        for (group in groups) {
            if (group.folder || group.confidence != "hash match") continue
            // One pass: first copy per key wins (as distinctBy did), each
            // timestamp parsed once, no intermediate filtered/mapped lists.
            val seen = HashSet<String>()
            val keys = ArrayList<String>()
            val timestamps = ArrayList<Long>()
            var unknownTimestamp = false
            var newestMillis = Long.MIN_VALUE
            for (item in group.items) {
                val itemKey = key(item)
                if (!seen.add(itemKey)) continue
                keys += itemKey
                val millis = duplicateModifiedMillis(item.file.modified)
                if (millis == null) {
                    unknownTimestamp = true
                    timestamps += Long.MIN_VALUE
                } else {
                    timestamps += millis
                    if (millis > newestMillis) newestMillis = millis
                }
            }
            if (keys.size < 2 || unknownTimestamp) continue
            for (index in keys.indices) {
                if (timestamps[index] < newestMillis) older += keys[index]
            }
        }
        return older
    }

    fun plan(groups: List<RemoteDuplicateGroup>, requestedKeys: Set<String>): CloudDuplicateCleanupPlan {
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()
        val reviewOnly = linkedSetOf<String>()
        for (group in groups) {
            // One pass per group: each key string is built once and reused
            // for de-duplication, selection, survivor and output sets,
            // instead of being rebuilt in every filter/map stage.
            val seen = HashSet<String>()
            val distinct = ArrayList<Keyed>()
            val selected = ArrayList<Keyed>()
            val unselected = ArrayList<Keyed>()
            for (item in group.items) {
                val itemKey = key(item)
                if (!seen.add(itemKey)) continue
                if (group.folder) {
                    if (itemKey in requestedKeys) reviewOnly += itemKey
                } else {
                    val keyed = Keyed(item, itemKey)
                    distinct += keyed
                    if (itemKey in requestedKeys) selected += keyed else unselected += keyed
                }
            }
            if (group.folder || selected.isEmpty()) continue
            val survivor = newest(unselected.ifEmpty { distinct }) ?: continue
            retained += survivor.key
            for (candidate in selected) {
                if (candidate.key != survivor.key) deletable += candidate.key
            }
        }
        // The plan sets are exclusive across groups: a key retained as
        // one group's survivor, or held review-only as a folder, is
        // never also deletable from another group. Retention/review
        // wins over deletion.
        deletable.removeAll(retained)
        deletable.removeAll(reviewOnly)
        return CloudDuplicateCleanupPlan(deletable, retained, reviewOnly)
    }

    /**
     * Snapshot guard used both before the batch and immediately before each
     * cloud deletion. Identity fields compare canonically (P12), exactly as
     * [key] and the duplicate engine already do: a re-listing that spells
     * the same path ("//Movies//a.mkv/"), the same instant
     * ("2026-01-01T03:00:00+03:00" for "2026-01-01T00:00:00Z") or the same
     * digest ("SHA256:<hex>" for the raw hex) differently is the same file,
     * not a changed one that silently blocks a confirmed deletion. Anything
     * genuinely different -- another canonical path, type, size, instant or
     * digest -- still fails the guard.
     */
    fun matchesSnapshot(candidate: CloudDuplicateItem, current: FileItem): Boolean =
        RemoteInventoryPolicy.canonicalPath(current.path).let { it.isNotBlank() && it == RemoteInventoryPolicy.canonicalPath(candidate.file.path) } &&
            current.isDirectory == candidate.file.isDirectory &&
            (current.isDirectory || current.size == candidate.file.size) &&
            sameModified(candidate.file.modified, current.modified) &&
            sameHash(candidate.file.hash, current.hash)

    private fun sameModified(expected: String, current: String): Boolean {
        if (expected.trim() == current.trim()) return true
        val expectedMillis = duplicateModifiedMillis(expected) ?: return false
        val currentMillis = duplicateModifiedMillis(current) ?: return false
        return expectedMillis == currentMillis
    }

    private fun sameHash(expected: String?, current: String?): Boolean {
        // A placeholder expected digest (null/blank/"null"/"{}") is not
        // evidence of identity: it must not accept any current hash,
        // not even another placeholder, before a destructive delete.
        val expectedKey = DuplicateDetectionEngine.duplicateHashKey(expected) ?: return false
        return DuplicateDetectionEngine.duplicateHashKey(current) == expectedKey
    }
}

/**
 * Executes each cloud duplicate deletion independently. A failed revalidation or delete is
 * reported for that candidate without preventing later safe candidates from being attempted.
 * Cancellation is control flow and must stop the batch immediately.
 */
internal object CloudDuplicateCleanupExecutor {
    fun <T> execute(
        candidates: List<T>,
        attempt: (T) -> String?,
        onFailure: (T, String) -> Unit,
        onProgress: (Int) -> Unit
    ) {
        candidates.forEachIndexed { index, candidate ->
            // One candidate's failure -- Exception or Error alike --
            // is reported for that candidate only; it never stops the
            // rest of the batch. Cancellation stays control flow.
            val failure: String? = try {
                val result = attempt(candidate)
                when {
                    result == null -> null
                    result.isBlank() -> "Delete failed"
                    else -> result
                }
            } catch (cancelled: InterruptedException) {
                throw cancelled
            } catch (error: Throwable) {
                error.message?.takeIf { it.isNotBlank() } ?: "Delete failed"
            }
            // A throwing reporter/progress callback likewise must not
            // stop later safe candidates from being attempted.
            if (failure != null) {
                try {
                    onFailure(candidate, failure)
                } catch (cancelled: InterruptedException) {
                    throw cancelled
                } catch (_: Throwable) {
                    // Reporting failed; the batch continues.
                }
            }
            try {
                onProgress(index + 1)
            } catch (cancelled: InterruptedException) {
                throw cancelled
            } catch (_: Throwable) {
                // Progress reporting failed; the batch continues.
            }
        }
    }

    /** Re-check cancellation after the final snapshot verification and immediately before delete. */
    fun <T> executeAfterVerification(
        verify: () -> Unit,
        checkpoint: () -> Unit,
        delete: () -> T
    ): T {
        verify()
        checkpoint()
        return delete()
    }
}
