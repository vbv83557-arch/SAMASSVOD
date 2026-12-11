package com.samavod.vod

import android.content.Context
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScheduledBackupServiceTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanUp() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun failedFileWriteDoesNotCreateScheduledBackupHistoryEntry() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-failure.json")
        destination.delete()
        try {
            var validationCompleted = false

            try {
                persistScheduledBackup(
                    raw = raw,
                    destination = destination,
                    validate = { payload ->
                        manager.preview(payload)
                        validationCompleted = true
                    },
                    write = { _, _ ->
                        assertTrue("backup must be validated before writing", validationCompleted)
                        throw IOException("Injected storage write failure")
                    },
                    record = { record ->
                        database.recordBackup(
                            record.id, record.createdAt, record.size, record.sha256,
                            record.destination, "Scheduled"
                        )
                    }
                )
                throw AssertionError("Expected injected write failure")
            } catch (expected: IOException) {
                assertEquals("Injected storage write failure", expected.message)
            }

            assertTrue(validationCompleted)
            assertFalse(destination.exists())
            assertEquals(null, database.lastBackup())
        } finally {
            database.close()
            destination.delete()
        }
    }

    @Test
    fun scheduledBackupIsRecordedOnlyAfterVerifiedFilePromotion() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-success.json")
        destination.delete()
        try {
            var promoted = false
            val saved = persistScheduledBackup(
                raw = raw,
                destination = destination,
                validate = { manager.preview(it) },
                write = { file, bytes ->
                    val result = AtomicBackupFileWriter.write(file, bytes)
                    promoted = result.isFile && result.length() == bytes.size.toLong()
                    result
                },
                record = { record ->
                    assertTrue("history must follow successful file promotion", promoted)
                    database.recordBackup(
                        record.id, record.createdAt, record.size, record.sha256,
                        record.destination, "Scheduled"
                    )
                }
            )

            assertTrue(saved.isFile)
            assertTrue(promoted)
            assertNotNull(database.lastBackup())
            assertTrue(database.lastBackup().orEmpty().endsWith("|Scheduled"))
        } finally {
            database.close()
            destination.delete()
        }
    }

    @Test
    fun truncatedDestinationIsNotRecordedAsScheduledHistory() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        val raw = manager.export()
        val destination = File(context.cacheDir, "scheduled-backup-truncated.json")
        destination.delete()
        try {
            try {
                persistScheduledBackup(
                    raw = raw,
                    destination = destination,
                    validate = { manager.preview(it) },
                    write = { target, bytes ->
                        // A writer that returns without throwing but leaves a short file.
                        target.writeBytes(bytes.copyOf(minOf(bytes.size, 8)))
                        target
                    },
                    record = { record ->
                        database.recordBackup(
                            record.id, record.createdAt, record.size, record.sha256,
                            record.destination, "Scheduled"
                        )
                    }
                )
                throw AssertionError("Expected truncated-write verification failure")
            } catch (expected: IOException) {
                assertEquals("Backup file verification failed after write", expected.message)
            }

            assertEquals(null, database.lastBackup())
        } finally {
            database.close()
            destination.delete()
        }
    }
}
