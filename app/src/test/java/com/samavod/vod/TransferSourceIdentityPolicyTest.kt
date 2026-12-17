package com.samavod.vod

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransferSourceIdentityPolicyTest {
    @Test
    fun consistentRootAndNestedIdentitiesPass() {
        assertNull(TransferSourceIdentityPolicy.validate("movie.mkv", "/movie.mkv", "/"))
        assertNull(TransferSourceIdentityPolicy.validate("movie.mkv", "/Movies/movie.mkv", "/Movies"))
        assertNull(TransferSourceIdentityPolicy.validate("movie.mkv", "/Movies/movie.mkv", "/Movies/"))
    }

    @Test
    fun siblingNamePairedWithAnotherPathIsRejected() {
        // Download would read /Movies/b.mkv while a move would delete a.mkv.
        assertNotNull(TransferSourceIdentityPolicy.validate("a.mkv", "/Movies/b.mkv", "/Movies"))
    }

    @Test
    fun caseOnlyNameDifferenceIsRejected() {
        assertNotNull(TransferSourceIdentityPolicy.validate("Movie.mkv", "/Movies/movie.mkv", "/Movies"))
    }

    @Test
    fun parentMismatchIsRejected() {
        assertNotNull(TransferSourceIdentityPolicy.validate("movie.mkv", "/Movies/movie.mkv", "/Other"))
        assertNotNull(TransferSourceIdentityPolicy.validate("movie.mkv", "/movie.mkv", "/Movies"))
    }

    @Test
    fun rootTrailingSlashAndUnsafeNamesAreRejected() {
        assertNotNull(TransferSourceIdentityPolicy.validate("Movies", "/", "/"))
        assertNotNull(TransferSourceIdentityPolicy.validate("Movies", "/Movies/", "/"))
        assertNotNull(TransferSourceIdentityPolicy.validate("../movie.mkv", "/../movie.mkv", "/.."))
        assertNotNull(TransferSourceIdentityPolicy.validate("", "/Movies/", "/Movies"))
    }
}
