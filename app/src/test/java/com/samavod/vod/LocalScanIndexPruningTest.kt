package com.samavod.vod

import android.content.Context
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
class LocalScanIndexPruningTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @After
    fun cleanDatabase() {
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun successfulScanPrunesOnlyOlderRowsUnderTheSelectedTree() {
        val db = ScanDatabase(context)
        try {
            val tree = "content://com.android.externalstorage.documents/tree/primary%3AMedia"
            db.put("removed.mp4", "$tree/document/primary%3AMedia%2Fremoved.mp4", 10, "video/mp4", 1, "", 10)
            db.put("kept.mp4", "$tree/document/primary%3AMedia%2Fkept.mp4", 20, "video/mp4", 2, "", 150)
            db.put("other.mp4", "content://other/tree/other/document/other%3Aother.mp4", 30, "video/mp4", 3, "", 10)

            assertEquals(1, db.pruneLocalTree(tree, 100))
            val remaining = db.items().map { it.name }.toSet()
            assertEquals(setOf("kept.mp4", "other.mp4"), remaining)
        } finally {
            db.close()
        }
    }

    @Test
    fun emptyTreePrefixDoesNotDeleteRowsOutsideTheSelectedTree() {
        val db = ScanDatabase(context)
        try {
            db.put("one.mp4", "content://provider/tree/root/document/root%3Aone.mp4", 10, "video/mp4", 1, "", 1)
            assertEquals(0, db.pruneLocalTree("content://provider/tree/other", 100))
            assertEquals(1, db.count())
        } finally {
            db.close()
        }
    }
}
