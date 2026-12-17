package com.samavod.vod

/**
 * Prompt 12 scan checkpoint (`remote_scan_checkpoint` and its
 * pending/visited/items/fingerprints tables) canonicalisation
 * outside MainActivity.
 *
 * Resuming a scan re-enters beginRemoteScanCheckpoint with the
 * saved account/mode/root, but the match was literal: a checkpoint
 * stored as " https://host/ " / " full " / "//Movies//" threw
 * "does not match this run" for the very same run, so the scan
 * failed instead of resuming. The companion tables were raw too:
 * - pending twins "//Movies" and "/Movies" queued the folder
 *   twice, and recording it deleted only the exact spelling, so
 *   the twin was scanned again;
 * - a visited check missed another spelling, re-queueing a done
 *   folder (a self-child could loop the traversal);
 * - checkpoint items twinned by path spelling, inflating the
 *   count toward the 30,000 safety limit and double-publishing;
 * - fingerprint keys kept their "folder:" spelling variants and
 *   blank values, so a retained folder never matched its
 *   fingerprint and was re-scanned, or matched a blank one.
 *
 * Canonical form reuses the scan-run account/mode rules and the
 * saved-page path/item rules; a blank pending/child path is
 * invalid (never silently the root), and a blank fingerprint is
 * no fingerprint.
 */
internal object RemoteScanCheckpointPolicy {

    fun canonicalAccount(account: String): String =
        ScanRunPolicy.canonicalAccount(account)

    fun canonicalMode(mode: String): String = ScanRunPolicy.canonicalMode(mode)

    fun canonicalRoot(root: String): String =
        RemoteScanPagePolicy.canonicalFolder(root)

    fun matches(
        storedAccount: String, storedMode: String, storedRoot: String,
        account: String, mode: String, root: String
    ): Boolean =
        canonicalAccount(storedAccount) == canonicalAccount(account) &&
            canonicalMode(storedMode) == canonicalMode(mode) &&
            canonicalRoot(storedRoot) == canonicalRoot(root)

    /** Null for a blank queue entry: it is not the root folder. */
    fun canonicalPendingPath(path: String): String? =
        if (path.isBlank()) null else RemoteScanPagePolicy.canonicalFolder(path)

    fun canonicalFingerprint(value: String): String = value.trim()

    /** Folder of a stored fingerprint key, with or without "folder:";
     *  blank stays blank (it is not the root folder's fingerprint). */
    fun canonicalFingerprintFolder(key: String): String {
        val folder = key.trim().removePrefix("folder:")
        return if (folder.isBlank()) "" else RemoteScanPagePolicy.canonicalFolder(folder)
    }
}
