package com.samavod.vod

import android.content.Context
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreRestoreAtomicTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanUp() {
        context.deleteDatabase("samavod.db")
        context.filesDir.listFiles()?.filter { it.name.startsWith("samavod-pre-restore-") }
            ?.forEach { it.delete() }
    }

    /** lastBackup() format: backup_id|created|size|sha256|destination|status */
    private fun preRestoreSnapshot(database: ScanDatabase): Pair<File, String> {
        val fields = database.lastBackup().orEmpty().split("|")
        assertEquals("unexpected lastBackup value", 6, fields.size)
        assertEquals("PreRestore", fields[5])
        return File(fields[4]) to fields[2]
    }

    @Test
    fun restoreWritesACompletePreRestoreSnapshotFile() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        try {
            val raw = manager.export()
            manager.restore(raw)

            val (file, recordedSize) = preRestoreSnapshot(database)
            assertTrue(file.isFile)
            val snapshot = file.readText()
            // The safety snapshot must itself be a complete, checksum-valid backup,
            // never a truncated partial write.
            val summary = manager.preview(snapshot)
            assertTrue(summary.checksumValid == true)
            assertTrue(!summary.incremental)
            assertEquals(snapshot.toByteArray(Charsets.UTF_8).size.toLong(), recordedSize.toLong())
        } finally {
            database.close()
        }
    }

    @Test
    fun failedRestoreStillLeavesACompletePreRestoreSnapshotFile() {
        val database = ScanDatabase(context)
        try {
            database.put("keep.mp4", "content://media/keep", 10L, "video/mp4", 1L, "keep")
            val raw = BackupManager(database, context).export()
            // Fail after the DB and settings were restored, i.e. exactly when the
            // Pre-Restore snapshot becomes the only rollback source.
            val failing = BackupManager(database, context) { _, _ ->
                throw IOException("injected baseline promotion failure")
            }

            assertThrows(IllegalStateException::class.java) { failing.restore(raw) }

            val (file, recordedSize) = preRestoreSnapshot(database)
            assertTrue("Pre-Restore snapshot must survive a failed restore", file.isFile)
            val snapshot = file.readText()
            val summary = BackupManager(database, context).preview(snapshot)
            assertTrue(summary.checksumValid == true)
            assertEquals(snapshot.toByteArray(Charsets.UTF_8).size.toLong(), recordedSize.toLong())
            assertEquals(listOf("content://media/keep"), database.items().map { it.uri })
        } finally {
            database.close()
        }
    }
}
