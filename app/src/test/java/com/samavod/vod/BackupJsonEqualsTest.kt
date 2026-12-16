package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guards the structural diff comparison that replaced per-row toString(). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupJsonEqualsTest {

    @Test
    fun identicalRowsAreEqualRegardlessOfKeyOrder() {
        val before = JSONObject("""{"uri":"u1","size":42,"directory":false,"hash":"abc"}""")
        val now = JSONObject("""{"hash":"abc","directory":false,"size":42,"uri":"u1"}""")
        assertTrue(backupJsonEquals(before, now))
        assertTrue(backupJsonEquals(before, before))
    }

    @Test
    fun changedNestedAndArrayValuesAreNotEqual() {
        val before = JSONObject("""{"uri":"u1","meta":{"a":[1,2,{"x":"y"}]}}""")
        assertFalse(backupJsonEquals(before, JSONObject("""{"uri":"u1","meta":{"a":[1,2,{"x":"z"}]}}""")))
        assertFalse(backupJsonEquals(before, JSONObject("""{"uri":"u1","meta":{"a":[1,2]}}""")))
        assertFalse(backupJsonEquals(before, JSONObject("""{"uri":"u1"}""")))
        assertFalse(backupJsonEquals(JSONArray("[1,2]"), JSONArray("[2,1]")))
    }

    @Test
    fun absentDiffersFromExplicitNullAndNumberFormsStayDistinct() {
        assertFalse(backupJsonEquals(null, JSONObject.NULL))
        assertTrue(backupJsonEquals(JSONObject.NULL, JSONObject.NULL))
        assertTrue(backupJsonEquals(null, null))
        assertFalse(backupJsonEquals(JSONObject("""{"size":5}"""), JSONObject("""{"size":5.0}""")))
        assertFalse(backupJsonEquals(JSONObject("""{"size":5}"""), null))
    }
}
