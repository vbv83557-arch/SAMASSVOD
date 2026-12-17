package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.InputStream
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicBoolean

data class LocalScanResult(
    val count: Int,
    val cancelled: Boolean = false,
    val error: String? = null,
    val staleEntriesRemoved: Int = 0,
    val unreadableCount: Int = 0
) {
    /** A traversal can complete while one or more optional content reads fail; metadata remains indexed. */
    val isPartial: Boolean
        get() = unreadableCount > 0 && !cancelled && error == null
}

data class LocalScanDocument(
    val id: String,
    val name: String,
    val mime: String,
    val size: Long,
    val modified: Long
) {
    val isDirectory: Boolean
        get() = mime == DocumentsContract.Document.MIME_TYPE_DIR
}

interface LocalScanSource {
    fun rootDocumentId(tree: Uri): String

    /** Streams child metadata while the provider cursor is open; implementations must honor cancellation. */
    fun forEachChild(
        tree: Uri,
        parent: String,
        isCancelled: () -> Boolean,
        consume: (LocalScanDocument) -> Unit
    )

    fun openInputStream(uri: Uri): InputStream?
}

private class AndroidLocalScanSource(context: Context) : LocalScanSource {
    private val resolver = context.contentResolver

    override fun rootDocumentId(tree: Uri): String = DocumentsContract.getTreeDocumentId(tree)

    override fun forEachChild(
        tree: Uri,
        parent: String,
        isCancelled: () -> Boolean,
        consume: (LocalScanDocument) -> Unit
    ) {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val cursor = resolver.query(children, projection, null, null, null)
            ?: throw IllegalStateException("Unable to list local folder: $parent")
        cursor.use {
            while (!isCancelled() && it.moveToNext()) {
                val id = it.getString(0) ?: continue
                consume(
                    LocalScanDocument(
                        id = id,
                        name = it.getString(1) ?: "",
                        mime = it.getString(2) ?: "application/octet-stream",
                        size = it.getLong(3).coerceAtLeast(0),
                        modified = it.getLong(4)
                    )
                )
            }
        }
    }

    override fun openInputStream(uri: Uri): InputStream? = resolver.openInputStream(uri)
}

class ScanEngine(
    private val context: Context,
    private val db: ScanDatabase,
    private val source: LocalScanSource = AndroidLocalScanSource(context)
) {
    private val cancelled = AtomicBoolean(false)
    @Volatile private var paused = false

    fun pause(value: Boolean) { paused = value }
    fun cancel() { cancelled.set(true) }

    fun scan(
        tree: Uri,
        onProgress: (Int, String) -> Unit,
        onDone: (LocalScanResult) -> Unit
    ) {
        cancelled.set(false)
        Thread {
            var count = 0
            var unreadable = 0
            var failure: Exception? = null
            var removed = 0
            val scanStartedAt = System.currentTimeMillis()
            // One buffer and digest reused for every small file in this scan instead of
            // allocating 32 KiB and a MessageDigest per file; the walk is sequential on
            // this thread, and sha256Hex resets the digest even after a failed read.
            val hashBuffer = ByteArray(32 * 1024)
            val hashDigest = MessageDigest.getInstance("SHA-256")
            try {
                val root = source.rootDocumentId(tree)
                walk(tree, root) { name, uri, mime, size, modified ->
                    if (cancelled.get()) return@walk
                    while (paused && !cancelled.get()) Thread.sleep(180)
                    if (cancelled.get()) return@walk

                    // Hash small local files only; large media is indexed without reading it fully.
                    val digest = if (size > 8L * 1024 * 1024) "" else try {
                        val input = source.openInputStream(uri)
                        if (input == null) {
                            unreadable++
                            ""
                        } else {
                            input.use { sha256Hex(it, hashBuffer, hashDigest) { cancelled.get() } }
                        }
                    } catch (error: InterruptedException) {
                        throw error
                    } catch (error: Exception) {
                        // Metadata is still useful when a provider denies or fails content reads.
                        unreadable++
                        ""
                    }

                    if (cancelled.get()) return@walk
                    db.put(name, uri.toString(), size, mime, modified, digest)
                    count++
                    onProgress(count, name)
                }

                // Reconcile only after a complete traversal. Failed or cancelled scans must never
                // remove previously indexed files because the provider may have returned partial data.
                if (!cancelled.get()) {
                    removed = db.pruneLocalTree(tree.toString(), scanStartedAt)
                }
            } catch (error: Exception) {
                if (error !is InterruptedException || !cancelled.get()) {
                    failure = error
                    AppLog.error("scan", error)
                }
            }

            val result = LocalScanResult(
                count = count,
                cancelled = cancelled.get(),
                error = failure?.message,
                staleEntriesRemoved = removed,
                unreadableCount = unreadable
            )
            AppLog.info(
                "scan",
                "$count ${EnglishPlural.files(count)} scanned; $unreadable ${EnglishPlural.noun(unreadable, "content read", "content reads")} unavailable; removed $removed ${EnglishPlural.staleEntries(removed)}; " +
                    when {
                        result.cancelled -> "cancelled"
                        result.error != null -> "failed: ${result.error}"
                        result.isPartial -> "completed with unreadable content"
                        else -> "completed"
                    }
            )
            onDone(result)
        }.start()
    }

    /**
     * Traverses directories iteratively. Each provider cursor is fully closed by forEachChild before
     * the next directory is queried; only directory IDs are queued while file metadata is consumed
     * immediately. This avoids nested open SAF cursors and recursive call-stack growth.
     */
    private fun walk(
        tree: Uri,
        parent: String,
        consume: (String, Uri, String, Long, Long) -> Unit
    ) {
        val pendingDirectories = ArrayDeque<String>()
        pendingDirectories.addLast(parent)

        while (pendingDirectories.isNotEmpty() && !cancelled.get()) {
            val currentDirectory = pendingDirectories.removeLast()
            source.forEachChild(tree, currentDirectory, { cancelled.get() }) { document ->
                if (cancelled.get()) return@forEachChild
                if (document.isDirectory) {
                    pendingDirectories.addLast(document.id)
                } else {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, document.id)
                    consume(document.name, uri, document.mime, document.size, document.modified)
                }
            }
        }
    }
}

/**
 * Streams [input] through the caller-owned [digest] using the caller-owned [buffer] and
 * returns lowercase hex, identical to a fresh MessageDigest per file. The digest is always
 * reset, so a cancelled or failed read never leaks partial state into the next file.
 */
internal fun sha256Hex(
    input: InputStream,
    buffer: ByteArray,
    digest: MessageDigest,
    isCancelled: () -> Boolean
): String {
    try {
        while (true) {
            if (isCancelled()) throw InterruptedException("Scan cancelled")
            val read = input.read(buffer)
            if (read < 0) break
            if (read > 0) digest.update(buffer, 0, read)
        }
        val bytes = digest.digest()
        val hex = "0123456789abcdef"
        val out = CharArray(bytes.size * 2)
        bytes.forEachIndexed { index, byte ->
            val value = byte.toInt() and 0xff
            out[index * 2] = hex[value ushr 4]
            out[index * 2 + 1] = hex[value and 0x0f]
        }
        return String(out)
    } finally {
        digest.reset()
    }
}
