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
    fun tierFor(name: String, fallback: String): String = when {
        isCompleted(name) -> "FULL"
        isTemporary(name) -> "TEMP"
        else -> fallback
    }
}
