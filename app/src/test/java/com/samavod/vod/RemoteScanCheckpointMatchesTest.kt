package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 15 gap 22 (named extension after the six in map 262):
 * [RemoteScanCheckpointPolicy.matches] is the live resume-identity
 * guard ScanDatabase.beginRemoteScanCheckpoint throws on -- the same
 * run in another spelling must resume, a genuinely different
 * account/mode/root must not -- yet no test called it directly; the
 * existing tests reached it only through the database, for one
 * account/mode mismatch pair and no root mismatch at all. A
 * regression here either fails every resume of a stored checkpoint
 * or resumes one run's checkpoint as another's.
 */
class RemoteScanCheckpointMatchesTest {
    private fun matches(
        storedAccount: String = "https://scan.example",
        storedMode: String = "FULL",
        storedRoot: String = "/Movies",
        account: String = "https://scan.example",
        mode: String = "FULL",
        root: String = "/Movies"
    ) = RemoteScanCheckpointPolicy.matches(
        storedAccount, storedMode, storedRoot, account, mode, root
    )

    @Test
    fun sameRunInOtherSpellingsResumes() {
        assertTrue(matches())
        assertTrue(
            matches(
                storedAccount = " https://scan.example/ ",
                storedMode = " full ",
                storedRoot = "//Movies//"
            )
        )
        assertTrue(
            matches(
                storedAccount = "HTTPS://SCAN.EXAMPLE:443/",
                storedMode = "Full",
                storedRoot = "Movies/"
            )
        )
        assertTrue(matches(storedRoot = "/./Movies/."))
        assertTrue(matches(storedRoot = "/Movies/./Sub", root = "/Movies/Sub"))
    }

    @Test
    fun accountIdentityKeepsSchemePortPathAndUserInfoDistinct() {
        // The default port for the scheme is spelling, any other
        // port is a different account.
        assertTrue(
            matches(
                storedAccount = "http://scan.example:80",
                account = "http://scan.example"
            )
        )
        assertFalse(matches(storedAccount = "https://scan.example:8443"))
        assertFalse(matches(storedAccount = "http://scan.example"))
        assertFalse(matches(storedAccount = "https://other.example"))
        // A base path is part of the account; its trailing slash is not.
        assertTrue(
            matches(
                storedAccount = "https://scan.example/openlist/",
                account = "https://scan.example/openlist"
            )
        )
        assertFalse(matches(storedAccount = "https://scan.example/openlist"))
        // User-info case is kept exactly, unlike scheme/host case.
        assertFalse(
            matches(
                storedAccount = "https://User@scan.example",
                account = "https://user@scan.example"
            )
        )
        // A scheme-less spelling never becomes the https account,
        // though its own padded/trailing-slash twin still matches.
        assertFalse(matches(storedAccount = "scan.example"))
        assertTrue(
            matches(storedAccount = " scan.example/ ", account = "scan.example")
        )
    }

    @Test
    fun queryOrFragmentSpellingBlocksResume() {
        // Documented as-is: normalisation keeps query/fragment, so a
        // checkpoint stored with one never matches the plain account
        // (resume fails loudly rather than resuming the wrong run).
        assertFalse(matches(storedAccount = "https://scan.example?x=1"))
        assertFalse(matches(storedAccount = "https://scan.example#frag"))
        assertTrue(
            matches(
                storedAccount = "https://scan.example?x=1",
                account = "https://scan.example?x=1"
            )
        )
    }

    @Test
    fun modeFoldsCaseAndPaddingButNothingElse() {
        assertFalse(matches(storedMode = "TEMP"))
        // An unknown mode is its own identity: it matches itself in
        // another case, never a known mode.
        assertTrue(matches(storedMode = " custom ", mode = "CUSTOM"))
        assertFalse(matches(storedMode = "CUSTOM"))
        // Inner spacing is not collapsed.
        assertFalse(matches(storedMode = "FULL SCAN", mode = "full  scan"))
        // Blank matches blank at this level; the live caller rejects
        // a blank incoming mode before ever asking.
        assertTrue(matches(storedMode = "  ", mode = ""))
        assertFalse(matches(storedMode = ""))
    }

    @Test
    fun rootIsCaseSensitiveAndDotDotIsNeverResolved() {
        assertFalse(matches(storedRoot = "/movies"))
        assertFalse(matches(storedRoot = "/Other"))
        // ".." stays as written: it is not resolved into the folder
        // it would point at, so only its own spelling twin matches.
        assertFalse(matches(storedRoot = "/Movies/../Other", root = "/Other"))
        assertTrue(
            matches(
                storedRoot = "//Movies//..//Other",
                root = "/Movies/../Other"
            )
        )
        // Percent-encoding is not decoded into the spaced spelling.
        assertFalse(matches(storedRoot = "/My%20Movies", root = "/My Movies"))
    }

    @Test
    fun blankRootIsTheRootFolder() {
        // Documented as-is: unlike a blank pending/active path, a
        // blank checkpoint root canonicalises to "/" -- a stored
        // blank root resumes as a whole-account scan, and only that.
        assertTrue(matches(storedRoot = "", root = "/"))
        assertTrue(matches(storedRoot = "  ", root = "///"))
        assertTrue(matches(storedRoot = "/./", root = ""))
        assertFalse(matches(storedRoot = "", root = "/Movies"))
    }

    @Test
    fun everyFieldMustMatch() {
        // One differing field is enough, however the other two are
        // spelled; two differing fields match no better.
        assertFalse(
            matches(
                storedAccount = "https://other.example",
                storedMode = " full ",
                storedRoot = "//Movies//"
            )
        )
        assertFalse(
            matches(
                storedAccount = " https://scan.example/ ",
                storedMode = "TEMP",
                storedRoot = "//Movies//"
            )
        )
        assertFalse(
            matches(
                storedAccount = " https://scan.example/ ",
                storedMode = " full ",
                storedRoot = "/Other"
            )
        )
        assertFalse(
            matches(
                storedAccount = "https://other.example",
                storedMode = "TEMP",
                storedRoot = "/Other"
            )
        )
    }
}
