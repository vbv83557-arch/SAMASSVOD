package com.samavod.vod

/**
 * Whether a source listing still contains the exact item a move deleted.
 *
 * The delete request names the item exactly, and a case-sensitive server
 * may hold distinct siblings such as `Movie.mkv` and `movie.mkv`. A
 * case-insensitive existence check therefore mistakes the surviving
 * sibling for the deleted item: when the delete actually succeeded but
 * its response reported failure, the move is reported FAILED and a retry
 * can duplicate the already-copied file. Only an exact name match proves
 * the deleted item is still present; a case-variant sibling is a
 * different item and must be left alone.
 */
internal object TransferSourceExistencePolicy {
    fun stillPresent(listedNames: Iterable<String>, deletedName: String): Boolean =
        listedNames.any { it == deletedName }
}
