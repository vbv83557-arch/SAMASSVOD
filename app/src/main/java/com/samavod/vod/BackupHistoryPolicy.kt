package com.samavod.vod

/**
 * Prompt 12 backup-history (`backup_history`) canonicalisation
 * outside MainActivity.
 *
 * Rows are written live by recordBackup from the backup JSON
 * (backupId/createdAt/sha256 read with optString/optLong, so a
 * present-but-blank id or a future createdAt was stored raw) and
 * read back as one pipe-joined string MainActivity splits by index:
 * - a padded or lower-case status (" prerestore ") missed the exact
 *   status NOT IN ('Failed','PreRestore') predicate, so a
 *   pre-restore safety snapshot counted as the latest successful
 *   backup; an unknown or blank status counted as one too, because
 *   the predicate only excluded two spellings;
 * - a future created pinned the row as lastBackup forever, and the
 *   incremental-backup "since" baseline taken from it skipped every
 *   change made before that future instant;
 * - a '|' in the destination (a legal file-name character) or id
 *   shifted every pipe field after it, so the history card showed
 *   the wrong status and size;
 * - a negative size was displayed as a negative backup, and a
 *   destination carrying a signed query was stored and shown raw.
 *
 * Canonical form trims every field and neutralises '|' the way
 * ScanRunPolicy does, title-cases a known status (unknown stays
 * trimmed and honest, never upgraded to a success), clamps created
 * to [0, now] (a negative now is treated as 0), floors size at 0,
 * lower-cases a hex sha256, and
 * redacts the destination like AppLog. A blank id stays blank on
 * read -- identity is not invented per read; recordBackup mints one
 * UUID at write time instead. Only a known successful status counts
 * toward latestBackupTime.
 */
internal object BackupHistoryPolicy {

    data class Entry(
        val id: String,
        val created: Long,
        val size: Long,
        val sha256: String,
        val destination: String,
        val status: String
    ) {
        val isSuccessful: Boolean get() = status in SUCCESSFUL

        fun toPipeString(): String = listOf(
            id, created.toString(), size.toString(), sha256,
            destination, status
        ).joinToString("|")
    }

    private val KNOWN = setOf(
        "Completed", "Failed", "PreRestore", "Scheduled",
        "Automatic", "Manual", "Encrypted Manual", "Incremental"
    )

    // Every status that records a backup actually saved. Failed and
    // PreRestore never counted; unknown/blank must not either.
    private val SUCCESSFUL = KNOWN - setOf("Failed", "PreRestore")

    fun canonicalStatus(status: String): String {
        val collapsed = status.trim().replace(Regex("\\s+"), " ")
        return KNOWN.firstOrNull { it.equals(collapsed, ignoreCase = true) }
            ?: collapsed.replace('|', '/')
    }

    private fun pipeSafe(value: String): String =
        value.trim().replace('|', '/')

    fun canonical(
        id: String,
        created: Long,
        size: Long,
        sha256: String,
        destination: String,
        status: String,
        now: Long = System.currentTimeMillis()
    ): Entry {
        val cleanId = pipeSafe(id)
        val cleanSha = pipeSafe(sha256)
        // A negative now (a clock before the epoch) is treated as 0,
        // unknown, instead of making the clamp range empty and
        // throwing; same treatment as ScanRunPolicy.canonical.
        val cleanNow = now.coerceAtLeast(0L)
        return Entry(
            id = if (cleanId.equals("null", ignoreCase = true)) "" else cleanId,
            created = created.coerceIn(0L, cleanNow),
            size = size.coerceAtLeast(0L),
            sha256 = if (cleanSha.all {
                    it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F'
                } && cleanSha.isNotEmpty()
            ) cleanSha.lowercase() else cleanSha,
            // A local file path is not a secret: redacting it could
            // mangle the timestamped Pre-Restore filename (a 13-digit
            // millis stamp can look like a card number) and orphan
            // the rollback file. Only URL destinations can carry a
            // signed query worth redacting.
            destination = when {
                "://" in destination ->
                    AppLog.redact(destination).trim().replace('|', '/')
                // A query/fragment on a non-URL destination can still
                // carry a signed secret; drop it, keep the path.
                '?' in destination || '#' in destination ->
                    pipeSafe(
                        destination.substringBefore('?')
                            .substringBefore('#')
                    ) + "?<redacted>"
                else -> pipeSafe(destination)
            },
            status = canonicalStatus(status)
        )
    }
}
