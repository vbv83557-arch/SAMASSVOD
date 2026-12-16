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

/**
 * Guards the single-formatter logs() page (P0-04): same row text
 * ("MM-dd HH:mm • action • detail"), newest first, capped at 200 rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScanDatabaseLogsFormatTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private var database: ScanDatabase? = null

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase("samavod.db")
    }

    @Test
    fun logsKeepTextOrderAndCap() {
        val db = ScanDatabase(context).also { database = it }
        assertTrue(db.logs().isEmpty())
        repeat(205) { db.operation("action$it", "detail$it") }
        val logs = db.logs()
        assertEquals(200, logs.size)
        // Newest first: the last inserted operation leads the page.
        assertTrue(logs.first().endsWith(" • action204 • detail204"))
        assertTrue(logs.last().endsWith(" • action5 • detail5"))
        // Every row keeps the "MM-dd HH:mm" prefix shape.
        assertTrue(logs.all { Regex("""\d{2}-\d{2} \d{2}:\d{2} • .*""").matches(it) })
    }
}
