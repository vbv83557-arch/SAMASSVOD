package com.samavod.vod

/**
 * Decides which destination listing entry, if any, a transfer target name
 * refers to.
 *
 * Destination lookup is case-insensitive (matching the conflict check that
 * has always guarded overwrites), but a case-sensitive backend can hold
 * both `Movie.mkv` and `movie.mkv` in one folder. Returning the first
 * case-insensitive match in that situation is unsafe: a confirmed REPLACE
 * would back up and replace only that one entry while its case-variant
 * sibling stays behind, and the post-upload `details` check could verify
 * against either item — after which a move would delete the source.
 *
 * Exact repeats of the same entry (a listing page shifting under the
 * scan) are one item, not an ambiguity. Two *distinct* entries whose
 * names differ only by case are ambiguous and must stop the transfer
 * before anything is downloaded, renamed, replaced or deleted, so the
 * user can rename one of them and retry.
 */
internal object TransferDestinationMatchPolicy {

    /**
     * Returns the single destination entry matching [targetName]
     * case-insensitively, or null when there is none.
     *
     * @throws IllegalStateException when two or more distinct entries
     * match, naming them so the user can resolve the ambiguity manually.
     */
    fun select(targetName: String, matches: List<FileItem>): FileItem? {
        val distinct = matches.distinctBy { Triple(it.name, it.path, it.isDirectory) }
        if (distinct.size > 1) {
            val names = distinct.joinToString(", ") { it.name }
            throw IllegalStateException(
                "Destination is ambiguous: ${distinct.size} items match $targetName " +
                    "ignoring case ($names); rename one of them and retry — " +
                    "nothing was overwritten and the source item was retained"
            )
        }
        return distinct.firstOrNull()
    }
}
