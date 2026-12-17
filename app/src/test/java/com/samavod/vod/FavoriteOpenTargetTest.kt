package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteOpenTargetTest {
    @Test
    fun plainFileAndMimeKindsOpenAsFiles() {
        assertTrue(FavoriteOpenTarget.opensAsFile("file"))
        assertTrue(FavoriteOpenTarget.opensAsFile("video/mp4"))
        assertTrue(FavoriteOpenTarget.opensAsFile(" VIDEO/MP4 "))
        assertTrue(FavoriteOpenTarget.opensAsFile("application/pdf"))
    }

    @Test
    fun folderAccountAndUnknownKindsKeepNavigating() {
        assertFalse(FavoriteOpenTarget.opensAsFile("folder"))
        assertFalse(FavoriteOpenTarget.opensAsFile("account"))
        assertFalse(FavoriteOpenTarget.opensAsFile(""))
    }
}
