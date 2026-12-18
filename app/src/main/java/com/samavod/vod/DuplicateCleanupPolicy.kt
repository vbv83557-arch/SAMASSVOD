package com.samavod.vod

internal data class LocalDuplicateCleanupPlan(
    val deletableUris: Set<String>,
    val retainedUris: Set<String>,
    val staleUris: Set<String>
)

internal data class LocalDocumentSnapshot(
    val name: String,
    val mime: String,
    val size: Long,
    val modified: Long,
    val contentHash: String
)

/** Prevents a bulk duplicate-cleanup selection from removing every indexed copy in a group. */
internal object DuplicateCleanupPolicy {
    /**
     * One SAF document under twin URI spellings (a padded restored row beside
     * the clean spelling) is one copy, never two: counting both let a group
     * with a single real copy pass as multi-copy, retain one spelling as the
     * survivor and mark the other deletable -- deleting the only copy. A
     * blank URI identifies nothing and never joins a group. Returned URIs
     * keep the group's original spelling so deletion still targets it.
     */
    internal fun uriKey(uri: String): String = uri.trim()

    internal fun distinctCopies(group: List<MediaItem>): List<MediaItem> =
        group.filter { uriKey(it.uri).isNotBlank() }.distinctBy { uriKey(it.uri) }

    /**
     * A SAF document is eligible only while its indexed metadata and
     * content hash still match. Identity fields compare canonically
     * (P12), as the cloud snapshot guard already does: a restored row
     * spelling the same name padded, the same mime with case/parameters
     * ("Video/MP4; codecs=...") or the same digest prefixed/upper-case
     * ("SHA256:<hex>") is the same document, not a changed one that
     * silently blocks a confirmed cleanup forever. Anything genuinely
     * Mime derivation also reads the trimmed name, so a padded current
     * name (" movie.mkv ") derives the same mime as the indexed one
     * instead of failing the guard on a "mkv " extension. Anything
     * genuinely different -- another trimmed name, canonical mime,
     * size, instant or digest -- still fails the guard, and a
     * blank/"null" indexed
     * hash never matches.
     */
    fun matchesMetadata(
        item: MediaItem,
        name: String,
        mime: String,
        size: Long,
        modified: Long
    ): Boolean =
        name.trim() == item.name.trim() &&
            LocalMediaPolicy.canonicalMime(mime, name.trim()) ==
                LocalMediaPolicy.canonicalMime(item.mime, item.name.trim()) &&
            size == item.size &&
            modified == item.modified

    fun matchesSnapshot(item: MediaItem, current: LocalDocumentSnapshot): Boolean =
        matchesMetadata(item, current.name, current.mime, current.size, current.modified) &&
            DuplicateDetectionEngine.duplicateHashKey(item.hash)?.let {
                it == DuplicateDetectionEngine.duplicateHashKey(current.contentHash)
            } == true

    /**
     * Plans duplicate-only deletion. Requested URIs which are no longer in a current duplicate
     * group are stale and must never be treated as ordinary delete requests.
     *
     * One pass per group: de-duplication by URI (first occurrence wins, as
     * distinctBy did), the selected/unselected split, and the survivor
     * (newest modified, then largest trimmed URI key) are all tracked together instead
     * of materializing distinct/flattened/filtered copies of every group.
     * Insertion order into deletable/retained is unchanged.
     */
    fun plan(groups: List<List<MediaItem>>, requestedUris: Set<String>): LocalDuplicateCleanupPlan {
        val requestedKeys = requestedUris.mapTo(linkedSetOf()) { uriKey(it) }
        val members = HashSet<String>()
        val deletable = linkedSetOf<String>()
        val retained = linkedSetOf<String>()

        for (group in groups) {
            val seen = HashSet<String>()
            var distinctCount = 0
            var selected: MutableList<String>? = null
            var unselected: MutableList<String>? = null
            var survivor: MediaItem? = null
            for (item in group) {
                val key = uriKey(item.uri)
                if (key.isBlank() || !seen.add(key)) continue
                distinctCount++
                if (key in requestedKeys) {
                    (selected ?: mutableListOf<String>().also { selected = it }).add(item.uri)
                } else {
                    (unselected ?: mutableListOf<String>().also { unselected = it }).add(item.uri)
                }
                val current = survivor
                if (current == null || item.modified > current.modified ||
                    (item.modified == current.modified && uriKey(item.uri) > uriKey(current.uri))
                ) {
                    survivor = item
                }
            }
            if (distinctCount <= 1) continue
            members.addAll(seen)
            val selectedUris = selected ?: continue
            val unselectedUris = unselected
            if (!unselectedUris.isNullOrEmpty()) {
                // Every unselected copy remains untouched; list all of them in the confirmation.
                retained.addAll(unselectedUris)
                deletable.addAll(selectedUris)
            } else {
                val keep = survivor ?: continue
                retained += keep.uri
                for (uri in selectedUris) {
                    if (uriKey(uri) != uriKey(keep.uri)) deletable += uri
                }
            }
        }

        // Overlapping groups are decided one by one above, so a URI kept
        // as one group's survivor (or unselected copy) could also be
        // marked deletable by another group. Retained always wins --
        // the same rule protectedUris/safeSelection apply -- so no URI
        // is ever both retained and deletable. Removal keeps the
        // insertion order of everything that stays deletable, and
        // non-overlapping groups are unaffected.
        val retainedKeys = retained.mapTo(linkedSetOf()) { uriKey(it) }
        deletable.removeAll { uriKey(it) in retainedKeys }

        val stale = requestedUris.filterTo(linkedSetOf()) { uriKey(it) !in members }
        return LocalDuplicateCleanupPlan(deletable, retained, stale)
    }

    fun protectedUris(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> {
        val requestedKeys = requestedUris.mapTo(linkedSetOf()) { uriKey(it) }
        val protected = linkedSetOf<String>()
        for (group in groups) {
            val seen = HashSet<String>()
            var distinctCount = 0
            var allSelected = true
            var survivor: MediaItem? = null
            for (item in group) {
                val key = uriKey(item.uri)
                if (key.isBlank() || !seen.add(key)) continue
                distinctCount++
                if (key !in requestedKeys) {
                    // One unselected distinct copy settles this group: nothing is protected.
                    allSelected = false
                    break
                }
                val current = survivor
                if (current == null || item.modified > current.modified ||
                    (item.modified == current.modified && uriKey(item.uri) > uriKey(current.uri))
                ) {
                    survivor = item
                }
            }
            if (allSelected && distinctCount > 1) {
                survivor?.let { protected += it.uri }
            }
        }
        return protected
    }

    /** General Library deletion keeps its existing semantics; duplicate-only deletion uses plan(). */
    fun safeSelection(groups: List<List<MediaItem>>, requestedUris: Set<String>): Set<String> {
        val protectedKeys = protectedUris(groups, requestedUris).mapTo(linkedSetOf()) { uriKey(it) }
        return requestedUris.filterTo(linkedSetOf()) { uriKey(it) !in protectedKeys }
    }
}
