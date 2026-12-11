package com.samavod.vod

import android.content.Context
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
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

    @Test
    fun restoreWritesACompletePreRestoreSnapshotFile() {
        val database = ScanDatabase(context)
        val manager = BackupManager(database, context)
        try {
            val raw = manager.export()
            manager.restore(raw)

            // lastBackup() format: backup_id|created|size|sha256|destination|status
            val last = database.lastBackup().orEmpty()
            val fields = last.split("|")
            assertEquals("unexpected lastBackup format: $last", 6, fields.size)
            assertEquals("PreRestore", fields[5])
            val file = File(fields[4])
            assertTrue(file.isFile)
            val snapshot = file.readText()
            // The safety snapshot must itself be a complete, checksum-valid backup,
            // never a truncated partial write.
            val summary = manager.preview(snapshot)
            assertTrue(summary.checksumValid == true)
            assertTrue(!summary.incremental)
            assertEquals(snapshot.toByteArray(Charsets.UTF_8).size.toLong(), fields[2].toLong())
        } finally {
            database.close()
        }
    }
}
