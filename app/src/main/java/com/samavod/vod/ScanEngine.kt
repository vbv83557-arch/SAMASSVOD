package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

data class LocalDocument(
    val id: String,
    val name: String,
    val mime: String,
    val size: Long,
    val modified: Long,
    val uri: Uri,
    val isDirectory: Boolean
)

/** Small seam around SAF so scan behavior can be tested without a device/provider. */
interface LocalDocumentSource {
    fun listChildren(tree: Uri, parentId: String): List<LocalDocument>
    fun openInputStream(uri: Uri): InputStream?
}

class SafLocalDocumentSource(private val context: Context) : LocalDocumentSource {
    override fun listChildren(tree: Uri, parentId: String): List<LocalDocument> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val cursor = context.contentResolver.query(children, projection, null, null, null)
            ?: throw IllegalStateException("Unable to list local folder: $parentId")
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val id = it.getString(0) ?: continue
                    val name = it.getString(1) ?: ""
                    val mime = it.getString(2) ?: "application/octet-stream"
                    add(
                        LocalDocument(
                            id = id,
                            name = name,
                            mime = mime,
                            size = it.getLong(3).coerceAtLeast(0),
                            modified = it.getLong(4),
                            uri = DocumentsContract.buildDocumentUriUsingTree(tree, id),
                            isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR
                        )
                    )
                }
            }
        }
    }

    override fun openInputStream(uri: Uri): InputStream? =
        context.contentResolver.openInputStream(uri)
}

data class LocalScanProgress(
    val count: Int,
    val readFailures: Int,
    val hashSkipped: Int,
    val currentName: String
)

data class LocalScanResult(
    val count: Int,
    val cancelled: Boolean = false,
    val error: String? = null,
    val staleEntriesRemoved: Int = 0,
    val readFailures: Int = 0,
    val hashSkipped: Int = 0
)

class ScanEngine(
    context: Context,
    private val db: ScanDatabase,
    private val source: LocalDocumentSource = SafLocalDocumentSource(context)
) {
    private val cancelled = AtomicBoolean(false)
    @Volatile private var paused = false
    @Volatile private var worker: Thread? = null
    @Volatile private var activeInput: InputStream? = null

    fun pause(value: Boolean) {
        paused = value
    }

    fun cancel() {
        cancelled.set(true)
        try {
            activeInput?.close()
        } catch (_: Exception) {
        }
        worker?.interrupt()
    }

    @Synchronized
    fun scan(
        tree: Uri,
        onProgress: (LocalScanProgress) -> Unit,
        onDone: (LocalScanResult) -> Unit
    ) {
        check(worker?.isAlive != true) { "A local scan is already running" }
        cancelled.set(false)
        paused = false
        val thread = Thread {
            var count = 0
            var readFailures = 0
            var hashSkipped = 0
            var failure: Exception? = null
            var removed = 0
            val scanStartedAt = System.currentTimeMillis()
            try {
                val root = DocumentsContract.getTreeDocumentId(tree)
                walk(tree, root) { document ->
                    checkpoint()
                    var digest = ""
                    if (document.size > MAX_HASH_SIZE) {
                        hashSkipped++
                    } else {
                        try {
                            val input = source.openInputStream(document.uri)
                                ?: throw IllegalStateException("Provider returned no input stream")
                            activeInput = input
                            try {
                                val md = MessageDigest.getInstance("SHA-256")
                                input.use { stream ->
                                    val buffer = ByteArray(32 * 1024)
                                    while (true) {
                                        checkpoint()
                                        val read = stream.read(buffer)
                                        if (read < 0) break
                                        if (read > 0) md.update(buffer, 0, read)
                                    }
                                }
                                digest = md.digest().joinToString("") { "%02x".format(it) }
                            } finally {
                                if (activeInput === input) activeInput = null
                            }
                        } catch (error: InterruptedException) {
                            throw error
                        } catch (error: Exception) {
                            if (cancelled.get() || Thread.currentThread().isInterrupted) {
                                throw InterruptedException("Scan cancelled")
                            }
                            // Keep metadata, but report that content hashing could not be completed.
                            readFailures++
                        }
                    }

                    checkpoint()
                    db.put(
                        document.name,
                        document.uri.toString(),
                        document.size,
                        document.mime,
                        document.modified,
                        digest
                    )
                    count++
                    onProgress(LocalScanProgress(count, readFailures, hashSkipped, document.name))
                }

                // Reconcile only after a complete traversal. Failed or cancelled scans must never
                // remove previously indexed files because the provider may have returned partial data.
                checkpoint()
                removed = db.pruneLocalTree(tree.toString(), scanStartedAt)
            } catch (error: Exception) {
                if (error !is InterruptedException || !cancelled.get()) {
                    failure = error
                    AppLog.error("scan", error)
                }
            } finally {
                activeInput = null
                worker = null
            }

            val result = LocalScanResult(
                count = count,
                cancelled = cancelled.get(),
                error = failure?.message,
                staleEntriesRemoved = removed,
                readFailures = readFailures,
                hashSkipped = hashSkipped
            )
            AppLog.info(
                "scan",
                "$count files indexed; $readFailures read failures; $hashSkipped large files not hashed; " +
                    "removed $removed stale entries; " +
                    when {
                        result.cancelled -> "cancelled"
                        result.error != null -> "failed: ${result.error}"
                        result.readFailures > 0 -> "completed with read warnings"
                        else -> "completed"
                    }
            )
            onDone(result)
        }.apply { name = "SAMAVOD-LocalScan" }
        worker = thread
        thread.start()
    }

    private fun checkpoint() {
        while (paused && !cancelled.get()) Thread.sleep(PAUSE_POLL_MS)
        if (cancelled.get() || Thread.currentThread().isInterrupted) {
            throw InterruptedException("Scan cancelled")
        }
    }

    private fun walk(
        tree: Uri,
        parent: String,
        consume: (LocalDocument) -> Unit
    ) {
        checkpoint()
        source.listChildren(tree, parent).forEach { document ->
            checkpoint()
            if (document.isDirectory) walk(tree, document.id, consume)
            else consume(document)
        }
    }

    companion object {
        private const val MAX_HASH_SIZE = 8L * 1024 * 1024
        private const val PAUSE_POLL_MS = 180L
    }
}
