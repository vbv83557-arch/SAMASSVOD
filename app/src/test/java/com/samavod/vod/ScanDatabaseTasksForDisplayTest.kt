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

/** P0-04: operations-center refresh rows without resume payloads. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanDatabaseTasksForDisplayTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun cleanUp() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun displayRowsMatchTasksExceptThePayload() {
        val db = ScanDatabase(context).also { database = it }
        val first = db.newTask("COPY", "/a", "/b", 3, resumePayload = """{"items":[1,2,3]}""")
        val second = db.newTask("MOVE", "/c", "/d", 5, resumePayload = """{"items":[4]}""")
        db.updateTask(second, "Running", completed = 2)

        val display = db.tasksForDisplay()
        assertEquals(listOf(second, first), display.map { it.id })
        assertTrue(display.all { it.resumePayload.isEmpty() })
        assertEquals(
            db.tasks().map { it.copy(resumePayload = "") },
            display
        )
        // The full read still carries the payload for retry paths.
        assertEquals("""{"items":[1,2,3]}""", db.tasks().first { it.id == first }.resumePayload)
    }

    @Test
    fun displayKeepsTheNewest200VisibilityOfTasks() {
        val db = ScanDatabase(context).also { database = it }
        val first = db.newTask("COPY", "/old", "/b", 1, resumePayload = "x")
        repeat(200) { db.newTask("COPY", "/s$it", "/b", 1, resumePayload = "x") }
        assertEquals(200, db.tasksForDisplay().size)
        assertTrue(db.tasksForDisplay().none { it.id == first })
        assertEquals(db.tasks().map { it.id }, db.tasksForDisplay().map { it.id })
    }
}
