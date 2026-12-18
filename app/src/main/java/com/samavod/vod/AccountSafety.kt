package com.samavod.vod

/** Central account naming rules used by every destructive workflow. */
object AccountSafety {
    // DOT_MATCHES_ALL: a marker on its own line of a multi-line name must
    // still count; without it "." stops at the line break and the marker
    // evades detection. The markers themselves are unchanged.
    private val completedPattern =
        Regex(".*SAMA\\s+SA\\s+\\d+.*", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val temporaryPattern =
        Regex(".*SAMASA\\d+.*", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    fun isCompleted(name: String): Boolean = completedPattern.matches(name.trim())
    fun isTemporary(name: String): Boolean = temporaryPattern.matches(name.trim())
    fun isProtected(account: AccountProfile): Boolean = account.protected || isCompleted(account.name)
    fun tierFor(name: String, fallback: String): String =
        tierFor(name, fallback, isCompleted(name))

    /**
     * [tierFor] for a caller that already evaluated [isCompleted] for the
     * same name (account listing and saving both need the completed flag
     * for protection as well as the tier): the completed-pattern regex is
     * not run a second time per account. [completed] must be exactly
     * `isCompleted(name)`; the temporary check and fallback are unchanged.
     */
    fun tierFor(name: String, fallback: String, completed: Boolean): String = when {
        completed -> "FULL"
        isTemporary(name) -> "TEMP"
        else -> fallback
    }
}
