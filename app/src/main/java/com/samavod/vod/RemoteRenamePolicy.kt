package com.samavod.vod

internal enum class RemoteRenameError {
    EMPTY,
    INVALID_SEGMENT,
    INVALID_SEPARATOR,
    INVALID_CONTROL_CHARACTER,
    UNCHANGED
}

internal data class RemoteRenameValidation(
    val name: String? = null,
    val error: RemoteRenameError? = null
)

/** Applies client-safe filename checks while leaving server-specific rules to OpenList. */
internal object RemoteRenamePolicy {
    fun validate(currentName: String, rawName: String, isDirectory: Boolean): RemoteRenameValidation {
        val input = rawName.trim()
        if (input.isBlank()) return RemoteRenameValidation(error = RemoteRenameError.EMPTY)
        if (input == "." || input == "..") return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEGMENT)
        if (input.any { it == '/' || it == '\\' }) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_SEPARATOR)
        }
        if (input.any { it.code < 32 || it.code == 127 }) {
            return RemoteRenameValidation(error = RemoteRenameError.INVALID_CONTROL_CHARACTER)
        }

        val extension = extensionOf(currentName, isDirectory)
        val normalized = if (extension != null && !input.endsWith(".$extension", ignoreCase = true)) {
            "$input.$extension"
        } else {
            input
        }
        // Canonical name identity (P12): a current name listed padded
        // (" old.txt ") renamed to its trimmed twin is unchanged, not a
        // rename. Case-only renames stay allowed, as before.
        if (normalized == currentName.trim()) return RemoteRenameValidation(error = RemoteRenameError.UNCHANGED)
        return RemoteRenameValidation(name = normalized)
    }

    fun isSafeSegment(name: String): Boolean =
        name.isNotBlank() &&
            name != "." &&
            name != ".." &&
            name.none { it == '/' || it == '\\' || it.code < 32 || it.code == 127 }

    fun isDuplicate(newName: String, currentName: String, existingNames: Set<String>): Boolean =
        existingNames.any { existing ->
            // A padded existing listing (" new.txt ") is the same name as
            // the trimmed target; a padded current listing is still self.
            existing.trim().equals(newName.trim(), ignoreCase = true) &&
                !existing.trim().equals(currentName.trim(), ignoreCase = true)
        }

    private fun extensionOf(rawName: String, isDirectory: Boolean): String? {
        if (isDirectory) return null
        // A padded current name ("old.txt ") has extension "txt", never
        // "txt " appended onto the new name.
        val name = rawName.trim()
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot == name.lastIndex) return null
        return name.substring(dot + 1)
    }
}
