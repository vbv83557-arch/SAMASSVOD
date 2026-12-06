package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

data class LocalScanResult(
    val count: Int,
    val cancelled: Boolean = false,
    val error: String? = null,
    val staleEntriesRemoved: Int = 0
)

class ScanEngine(private val context: Context, private val db: ScanDatabase) {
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
            var failure: Exception? = null
            var removed = 0
            val scanStartedAt = System.currentTimeMillis()
            try {
                val root = DocumentsContract.getTreeDocumentId(tree)
                walk(tree, root) { name, uri, mime, size, modified ->
                    if (cancelled.get()) return@walk
                    while (paused && !cancelled.get()) Thread.sleep(180)
                    if (cancelled.get()) return@walk

                    // Hash small local files only; large media is indexed without reading it fully.
                    val digest = if (size > 8L * 1024 * 1024) "" else try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val md = MessageDigest.getInstance("SHA-256")
                            val buffer = ByteArray(32 * 1024)
                            while (true) {
                                if (cancelled.get()) throw InterruptedException("Scan cancelled")
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (read > 0) md.update(buffer, 0, read)
                            }
                            md.digest().joinToString("") { "%02x".format(it) }
                        } ?: ""
                    } catch (error: InterruptedException) {
                        throw error
                    } catch (error: Exception) {
                        // Metadata is still useful when a provider does not permit content reads.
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
                staleEntriesRemoved = removed
            )
            AppLog.info(
                "scan",
                "$count files scanned; removed $removed stale entries; " +
                    when {
                        result.cancelled -> "cancelled"
                        result.error != null -> "failed: ${result.error}"
                        else -> "completed"
                    }
            )
            onDone(result)
        }.start()
    }

    private fun walk(
        tree: Uri,
        parent: String,
        consume: (String, Uri, String, Long, Long) -> Unit
    ) {
        if (cancelled.get()) return
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val cursor = context.contentResolver.query(children, projection, null, null, null)
            ?: throw IllegalStateException("Unable to list local folder: $parent")
        cursor.use {
            while (it.moveToNext() && !cancelled.get()) {
                val id = it.getString(0) ?: continue
                val name = it.getString(1) ?: ""
                val mime = it.getString(2) ?: "application/octet-stream"
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    walk(tree, id, consume)
                } else {
                    consume(name, uri, mime, it.getLong(3).coerceAtLeast(0), it.getLong(4))
                }
            }
        }
    }
}
