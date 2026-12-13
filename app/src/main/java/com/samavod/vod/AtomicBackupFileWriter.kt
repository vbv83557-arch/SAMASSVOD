package com.samavod.vod

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/**
 * Writes a backup beside its destination and promotes it only after the complete
 * payload has been flushed. A failed/interrupted write leaves the previous backup
 * untouched and removes the incomplete temporary file.
 */
internal interface BackupOutput : AutoCloseable {
    fun write(bytes: ByteArray)
    fun sync()
}

private class FileBackupOutput(file: File) : BackupOutput {
    private val output = FileOutputStream(file)
    override fun write(bytes: ByteArray) = output.write(bytes)
    override fun sync() = output.fd.sync()
    override fun close() = output.close()
}

internal object AtomicBackupFileWriter {
    internal fun write(
        destination: File,
        bytes: ByteArray,
        openOutput: (File) -> BackupOutput = { FileBackupOutput(it) },
        promote: (File, File) -> Boolean = { temporary, target -> temporary.renameTo(target) }
    ): File {
        val parent = destination.parentFile
            ?: throw IOException("Backup destination has no parent directory")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Unable to create backup directory")
        }
        if (!parent.isDirectory) throw IOException("Backup destination parent is not a directory")

        val temporary = File(parent, ".${destination.name}.${UUID.randomUUID()}.tmp")
        try {
            openOutput(temporary).use { output ->
                output.write(bytes)
                output.sync()
            }
            // A silent short write (e.g. partial ENOSPC) must never be promoted as a
            // complete backup: verify the temp file holds the full payload first.
            val writtenBytes = temporary.length()
            if (writtenBytes != bytes.size.toLong()) {
                throw IOException(
                    "Incomplete backup write: expected ${bytes.size} bytes but wrote $writtenBytes"
                )
            }
            if (!promote(temporary, destination)) {
                throw IOException("Unable to atomically promote completed backup")
            }
            return destination
        } catch (failure: Exception) {
            temporary.delete()
            throw failure
        }
    }
}
