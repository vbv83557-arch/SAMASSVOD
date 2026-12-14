package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class AtomicBackupFileWriterTest {
    @Test
    fun completedWriteReplacesDestinationWithExactPayload() {
        val directory = Files.createTempDirectory("samavod-backup-atomic").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            destination.writeText("previous-valid-backup")
            val payload = """{"format":"samavod-library-backup","sha256":"verified"}"""
                .toByteArray(Charsets.UTF_8)

            val written = AtomicBackupFileWriter.write(destination, payload)

            assertEquals(destination, written)
            assertEquals(String(payload, Charsets.UTF_8), destination.readText())
            assertTrue(directory.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun interruptedWritePreservesPreviousBackupAndRemovesPartialFile() {
        val directory = Files.createTempDirectory("samavod-backup-interrupted").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            destination.writeText("previous-valid-backup")
            val failure = assertThrows(IOException::class.java) {
                AtomicBackupFileWriter.write(
                    destination,
                    "new-backup-payload".toByteArray(Charsets.UTF_8),
                    openOutput = { temporary ->
                    object : BackupOutput {
                        private val output = java.io.FileOutputStream(temporary)
                        override fun write(bytes: ByteArray) {
                            output.write(bytes, 0, minOf(bytes.size, 4))
                            throw IOException("No space left on device")
                        }
                        override fun sync() = output.fd.sync()
                        override fun close() = output.close()
                    }
                })
            }

            assertTrue(failure.message.orEmpty().contains("No space left"))
            assertEquals("previous-valid-backup", destination.readText())
            assertFalse(directory.listFiles().orEmpty().any { it.name.endsWith(".tmp") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun failedFirstWriteDoesNotLeaveAUsableLookingBackup() {
        val directory = Files.createTempDirectory("samavod-backup-first-write").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            assertThrows(IOException::class.java) {
                AtomicBackupFileWriter.write(destination, byteArrayOf(1, 2, 3), openOutput = { temporary ->
                    object : BackupOutput {
                        private val output = java.io.FileOutputStream(temporary)
                        override fun write(bytes: ByteArray) {
                            output.write(bytes, 0, minOf(bytes.size, 1))
                            throw IOException("Injected interrupted write")
                        }
                        override fun sync() = output.fd.sync()
                        override fun close() = output.close()
                    }
                })
            }

            assertFalse(destination.exists())
            assertTrue(directory.listFiles().orEmpty().isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun failedPromotionPreservesPreviousBackupAndRemovesCompletedTemporaryFile() {
        val directory = Files.createTempDirectory("samavod-backup-promotion").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            destination.writeText("previous-valid-backup")

            val failure = assertThrows(IOException::class.java) {
                AtomicBackupFileWriter.write(
                    destination,
                    "new-complete-backup".toByteArray(Charsets.UTF_8),
                    promote = { _, _ -> false }
                )
            }

            assertTrue(failure.message.orEmpty().contains("promote"))
            assertEquals("previous-valid-backup", destination.readText())
            assertTrue(directory.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun silentShortWriteIsRejectedBeforePromotion() {
        val directory = Files.createTempDirectory("samavod-backup-short-write").toFile()
        try {
            val destination = File(directory, "scheduled.json")
            destination.writeText("previous-valid-backup")
            val failure = assertThrows(IOException::class.java) {
                AtomicBackupFileWriter.write(
                    destination,
                    "complete-payload-that-must-not-be-truncated".toByteArray(Charsets.UTF_8),
                    openOutput = { temporary ->
                        object : BackupOutput {
                            private val output = java.io.FileOutputStream(temporary)
                            override fun write(bytes: ByteArray) {
                                // Simulates a partial ENOSPC flush that returns without throwing.
                                output.write(bytes, 0, 4)
                            }
                            override fun sync() = output.fd.sync()
                            override fun close() = output.close()
                        }
                    }
                )
            }

            assertTrue(failure.message.orEmpty().contains("Incomplete backup write"))
            assertEquals("previous-valid-backup", destination.readText())
            assertTrue(directory.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        } finally {
            directory.deleteRecursively()
        }
    }
}
