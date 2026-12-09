package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class IndexStorageEstimateTest {
    @Test fun estimatedIndexSizeUsesMetadataAndNotRemoteFilePayloadSize() {
        val database=ScanDatabase(RuntimeEnvironment.getApplication())
        database.writableDatabase.execSQL(
            "INSERT INTO media(name,uri,size,mime,modified,hash,scanned) VALUES(?,?,?,?,?,?,?)",
            arrayOf<Any>("local.mp4","content://device/local.mp4",9_000_000L,"video/mp4",1L,"local-hash",1L)
        )
        database.writableDatabase.execSQL(
            "INSERT INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned) VALUES(?,?,?,?,?,?,?,?,?)",
            arrayOf<Any>("https://index-test.example","/remote.mp4","remote.mp4",0,90_000_000L,"2026-12-07","video/mp4","remote-hash",1L)
        )
        val before=database.estimatedIndexBytes()
        assertTrue(before>0L)
        database.writableDatabase.execSQL("UPDATE remote_inventory SET size=900000000 WHERE path='/remote.mp4'")
        assertEquals(before,database.estimatedIndexBytes())
        database.close()
    }
}
