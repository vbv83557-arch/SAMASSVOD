package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupEncryptionIsEncryptedTest {

    @Test fun plainBackupIsNotEncrypted() {
        val plain = """{"format":"samavod-library-backup","localFiles":[]}"""
        assertFalse(BackupEncryption.isEncrypted(plain))
        assertFalse(BackupEncryption.isEncrypted(""))
        assertFalse(BackupEncryption.isEncrypted("not json"))
    }

    @Test fun encryptedEnvelopeIsDetected() {
        val encrypted = BackupEncryption.encrypt(
            """{"format":"samavod-library-backup"}""", "password-123", "3.3"
        )
        assertTrue(BackupEncryption.isEncrypted(encrypted))
    }

    @Test fun escapedFormatStillParses() {
        // The fast negative must not skip a format built with \u escapes.
        val escapedValue = """{"format":"\u0073amavod-library-backup-encrypted"}"""
        assertTrue(BackupEncryption.isEncrypted(escapedValue))
        val escapedKey = """{"\u0066ormat":"samavod-library-backup-encrypted"}"""
        assertTrue(BackupEncryption.isEncrypted(escapedKey))
        val escapedPlain = """{"format":"\u0073amavod-library-backup"}"""
        assertFalse(BackupEncryption.isEncrypted(escapedPlain))
    }

    @Test fun formatTextElsewhereDoesNotFoolTheCheck() {
        val mentioned = """{"format":"samavod-library-backup","note":"samavod-library-backup-encrypted"}"""
        assertFalse(BackupEncryption.isEncrypted(mentioned))
        assertFalse(BackupEncryption.isEncrypted("""{"format":"samavod-library-backup-encrypted"""))
    }
}
