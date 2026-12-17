package com.samavod.vod

/**
 * Privacy-safe text for operation notifications (Prompt 16).
 *
 * Notifications are visible on the lock screen, so the full source and
 * target paths must never be shown: only the final name segment is
 * displayed, URL query/fragment parts (which may carry signed tokens)
 * are dropped, and paths embedded in error text are shortened the same
 * way after secret redaction.
 */
internal object OperationNotificationTextPolicy {
    private const val MAX_NAME_LENGTH = 80
    private val embeddedPath = Regex("(/[^\\s/]+)+/?")

    fun description(
        source: String,
        target: String,
        error: String,
        redact: (String) -> String = { it }
    ): String = buildString {
        append(displayName(source))
        displayName(target).takeIf { it.isNotBlank() }?.let { append(" → ").append(it) }
        error.takeIf { it.isNotBlank() }?.let { append(" • ").append(safeError(it, redact)) }
    }

    fun displayName(value: String): String {
        val withoutQuery = value.trim()
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/', '\\')
        val name = withoutQuery.substringAfterLast('/').substringAfterLast('\\').trim()
        if (name.isBlank() || name == "." || name == "..") return ""
        return if (name.length > MAX_NAME_LENGTH) {
            name.take(MAX_NAME_LENGTH - 1) + "…"
        } else {
            name
        }
    }

    fun safeError(error: String, redact: (String) -> String = { it }): String =
        embeddedPath.replace(redact(error.trim())) { match ->
            val name = displayName(match.value)
            if (name.isBlank()) "[path]" else "…/$name"
        }
}
