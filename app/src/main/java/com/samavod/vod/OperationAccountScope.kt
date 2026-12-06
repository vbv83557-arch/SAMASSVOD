package com.samavod.vod

/** Extract only explicit account identifiers from persisted recovery metadata. */
object OperationAccountScope {
    private val accountValuePattern = Regex(
        "\\"(account|sourceUrl|targetUrl|sourceAccount|targetAccount)\\"\\s*:\\s*\\"((?:\\\\.|[^\\\"\\\\])*)\\""
    )

    fun fromResumePayload(payload: String): Set<String> {
        if (payload.isBlank()) return emptySet()
        return accountValuePattern.findAll(payload)
            .mapNotNull { match -> decodeJsonString(match.groupValues[2]) }
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun decodeJsonString(value: String): String? = try {
        buildString {
            var index = 0
            while (index < value.length) {
                val char = value[index++]
                if (char != '\\\\') {
                    append(char)
                    continue
                }
                if (index >= value.length) return null
                when (val escaped = value[index++]) {
                    '"', '\\\\', '/' -> append(escaped)
                    'b' -> append('\\b')
                    'f' -> append('\\u000C')
                    'n' -> append('\\n')
                    'r' -> append('\\r')
                    't' -> append('\\t')
                    'u' -> {
                        if (index + 4 > value.length) return null
                        val code = value.substring(index, index + 4).toIntOrNull(16) ?: return null
                        append(code.toChar())
                        index += 4
                    }
                    else -> return null
                }
            }
        }
    } catch (_: Exception) {
        null
    }
}
