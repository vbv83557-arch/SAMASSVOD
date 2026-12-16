package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Guards taskById: one row, with tasks()' newest-200 visibility preserved. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanDatabaseTaskByIdTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun returnsTheSameRowTasksWouldReturn() {
        val db = ScanDatabase(context).also { database = it }
        val id = db.newTask("COPY", "/a", "/b", 3, resumePayload = """{"k":1}""")
        val expected = db.tasks().first { it.id == id }
        assertEquals(expected, db.taskById(id))
        assertNull(db.taskById(id + 1000))
    }

    @Test
    fun olderThanNewest200StaysInvisibleLikeTasks() {
        val db = ScanDatabase(context).also { database = it }
        val first = db.newTask("COPY", "/old", "/b", 1)
        repeat(200) { db.newTask("COPY", "/s$it", "/b", 1) }
        assertNull(db.tasks().firstOrNull { it.id == first })
        assertNull(db.taskById(first))
    }
}
