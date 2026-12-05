package com.samavod.vod

/** Central account naming rules used by every destructive workflow. */
object AccountSafety {
    private val completedPattern = Regex(".*SAMA\\s+SA\\s+\\d+.*", RegexOption.IGNORE_CASE)
    private val temporaryPattern = Regex(".*SAMASA\\d+.*", RegexOption.IGNORE_CASE)

    fun isCompleted(name: String): Boolean = completedPattern.matches(name.trim())
    fun isTemporary(name: String): Boolean = temporaryPattern.matches(name.trim())
    fun isProtected(account: AccountProfile): Boolean = account.protected || isCompleted(account.name)
    fun tierFor(name: String, fallback: String): String = when {
        isCompleted(name) -> "FULL"
        isTemporary(name) -> "TEMP"
        else -> fallback
    }
}
