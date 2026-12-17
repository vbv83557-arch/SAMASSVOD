package com.samavod.vod

/**
 * Prompt 13: a transfer entry carries three views of the same source item —
 * [name] (used for the destination name and, on move, for deleting the
 * source), [path] (used for downloading / listing children) and
 * [sourceParent] (the folder the delete is issued against). They must agree
 * exactly. If a stale or malformed listing pairs the name of one sibling
 * with the path of another, the copy would read one item and a move would
 * then delete a different, never-copied sibling. Reject before any server
 * mutation instead of trusting the listing.
 */
internal object TransferSourceIdentityPolicy {
    /** Returns a rejection reason, or null when the identity is consistent. */
    fun validate(name: String, path: String, sourceParent: String): String? {
        if (!RemoteRenamePolicy.isSafeSegment(name)) {
            return "Source name is not a safe path segment"
        }
        if (!path.startsWith("/") || path == "/") {
            return "Source path does not identify an item below the root: $path"
        }
        if (path.endsWith("/")) {
            return "Source path has a trailing separator and identifies no item: $path"
        }
        val basename = path.substringAfterLast('/')
        if (basename != name) {
            return "Source name does not match source path: $name vs $path"
        }
        val parent = path.substringBeforeLast('/').trimEnd('/').ifBlank { "/" }
        val normalizedParent = sourceParent.trimEnd('/').ifBlank { "/" }
        if (parent != normalizedParent) {
            return "Source parent does not match selected item path: $path"
        }
        return null
    }
}
