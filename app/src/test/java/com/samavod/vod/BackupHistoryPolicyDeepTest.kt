package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 38: deep edges of [BackupHistoryPolicy] beyond the
 * stored-row shapes in BackupHistoryPolicyTest — every known status
 * spelling and the successful matrix, created/size clamp ends, id
 * and sha corners, and each destination branch (plain path, query or
 * fragment on a non-URL, and a real URL through AppLog.redact).
 * A negative now is treated as 0, like the other canonical policies.
 */
class BackupHistoryPolicyDeepTest {
    private fun canonical(
        id: String = "id",
        created: Long = 5L,
        size: Long = 1L,
        sha256: String = "",
        destination: String = "",
        status: String = "Manual",
        now: Long = 10L
    ) = BackupHistoryPolicy.canonical(id, created, size, sha256, destination, status, now)

    @Test fun everyKnownStatusHealsAndSuccessfulMatrixIsExact() {
        val expected = mapOf(
            " completed " to true,
            "FAILED" to false,
            "preRestore" to false,
            "\tScheduled\n" to true,
            "automatic" to true,
            "MANUAL" to true,
            "encrypted\t manual" to true,
            "Incremental" to true
        )
        for ((raw, successful) in expected) {
            val entry = canonical(status = raw)
            assertEquals(raw, successful, entry.isSuccessful)
        }
        assertEquals("Completed", BackupHistoryPolicy.canonicalStatus(" completed "))
        assertEquals("Failed", BackupHistoryPolicy.canonicalStatus("FAILED"))
        assertEquals("Encrypted Manual", BackupHistoryPolicy.canonicalStatus("encrypted\t manual"))
        // Unknown spellings stay honest: whitespace collapsed, pipe
        // neutralised, never upgraded to a known status.
        assertEquals("EncryptedManual", BackupHistoryPolicy.canonicalStatus(" EncryptedManual "))
        assertEquals("Done/Ok", BackupHistoryPolicy.canonicalStatus(" Done|Ok "))
        assertEquals("", BackupHistoryPolicy.canonicalStatus("   "))
        assertFalse(canonical(status = "").isSuccessful)
        assertFalse(canonical(status = "Done").isSuccessful)
        // A directly built entry does no healing: only the exact
        // canonical spelling counts as successful.
        val direct = BackupHistoryPolicy.Entry("i", 1L, 1L, "", "", "manual")
        assertFalse(direct.isSuccessful)
    }

    @Test fun createdAndSizeClampEnds() {
        assertEquals(0L, canonical(created = -1L).created)
        assertEquals(0L, canonical(created = Long.MIN_VALUE).created)
        assertEquals(10L, canonical(created = 10L).created)
        assertEquals(10L, canonical(created = Long.MAX_VALUE).created)
        assertEquals(0L, canonical(created = 5L, now = 0L).created)
        assertEquals(0L, canonical(size = Long.MIN_VALUE).size)
        assertEquals(Long.MAX_VALUE, canonical(size = Long.MAX_VALUE).size)
        // A negative now is treated as 0, unknown, instead of
        // making the clamp range empty and throwing; same
        // treatment as the other canonical policies.
        assertEquals(0L, canonical(created = 5L, now = -1L).created)
        assertEquals(0L, canonical(created = 5L, now = Long.MIN_VALUE).created)
        assertEquals(0L, canonical(created = -5L, now = -1L).created)
    }

    @Test fun idAndShaCorners() {
        assertEquals("", canonical(id = "NULL").id)
        assertEquals("", canonical(id = " Null ").id)
        assertEquals("nullx", canonical(id = "nullx").id)
        assertEquals("a b/c", canonical(id = " a b|c ").id)
        assertEquals("", canonical(id = "   ").id)
        // Any all-hex sha lower-cases, whatever its length.
        assertEquals("ab12", canonical(sha256 = " AB12 ").sha256)
        assertEquals("abcdef", canonical(sha256 = "ABCDEF").sha256)
        // A non-hex sha is kept exactly as written, case included;
        // a pipe inside it is neutralised first and also blocks the
        // lower-casing.
        assertEquals("XYZ", canonical(sha256 = " XYZ ").sha256)
        assertEquals("AB/CD", canonical(sha256 = "AB|CD").sha256)
        assertEquals("", canonical(sha256 = "  ").sha256)
    }

    @Test fun destinationBranches() {
        // Plain local path: trimmed, pipe neutralised, a long digit
        // stamp preserved (not mistaken for a secret).
        assertEquals(
            "/tmp/pre-restore-1797417000000.json",
            canonical(destination = " /tmp/pre-restore-1797417000000.json ").destination
        )
        assertEquals("/tmp/a/b.json", canonical(destination = "/tmp/a|b.json").destination)
        // Query or fragment on a non-URL: path kept, tail replaced.
        assertEquals(
            "/tmp/a.json?<redacted>",
            canonical(destination = "/tmp/a.json?sign=secret").destination
        )
        assertEquals(
            "/tmp/a.json?<redacted>",
            canonical(destination = "/tmp/a.json#fragment").destination
        )
        assertEquals(
            "/tmp/a.json?<redacted>",
            canonical(destination = "/tmp/a.json#frag?x=1").destination
        )
        assertEquals("?<redacted>", canonical(destination = "?").destination)
        // A real URL goes through AppLog.redact: signed query values
        // and userinfo passwords do not survive, and a pipe in the
        // path still cannot shift the pipe fields.
        val signed = canonical(
            destination = "https://example.com/backups/a|b.json?token=secretvalue"
        ).destination
        assertFalse(signed.contains("secretvalue"))
        assertFalse(signed.contains("|"))
        // AppLog.redact also hides the URL host itself; scheme and
        // path stay readable.
        assertTrue(signed.startsWith("https://[redacted]/backups/a/b.json"))
        val userinfo = canonical(
            destination = "https://user:secretpass@example.com/backups/a.json"
        ).destination
        assertFalse(userinfo.contains("secretpass"))
        assertTrue(userinfo.startsWith("https://[redacted]@[redacted]/backups/a.json"))
        // Even a clean URL loses its host to the redaction.
        assertEquals(
            "https://[redacted]/backups/a.json",
            canonical(destination = "https://example.com/backups/a.json").destination
        )
    }

    @Test fun pipeStringShapeIsExact() {
        val entry = canonical(
            id = "a|b", created = 7L, size = 9L, sha256 = "AB",
            destination = "/tmp/x|y.json", status = " manual "
        )
        assertEquals("a/b|7|9|ab|/tmp/x/y.json|Manual", entry.toPipeString())
        assertEquals(6, entry.toPipeString().split("|").size)
        // Even an all-pipes row keeps exactly six fields.
        val pipes = canonical(
            id = "|", sha256 = "|", destination = "|", status = "|"
        )
        assertEquals(6, pipes.toPipeString().split("|").size)
    }
}
