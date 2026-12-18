package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class BackupJsonSingleSerializeTest {
    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** The pre-patch export tail: serialize to hash, put, serialize again. */
    private fun legacy(json: JSONObject): String {
        json.put("sha256", sha256(json.toString(2)))
        return json.toString(2)
    }

    @Test fun splicedOutputIsByteIdenticalToLegacy() {
        val shapes = listOf(
            JSONObject(),
            JSONObject().put("format", "samavod-library-backup"),
            JSONObject()
                .put("format", "samavod-library-backup")
                .put("schemaVersion", 16)
                .put("localFiles", JSONArray().put(
                    JSONObject().put("name", "مسلسل 🎬").put("size", 123456789L)
                ))
                .put("recordCounts", JSONObject().put("deviceFiles", 1))
                .put("empty", JSONArray())
                .put("nothing", JSONObject.NULL)
        )
        for (shape in shapes) {
            val expected = legacy(JSONObject(shape.toString()))
            val actual = backupJsonWithSha256(JSONObject(shape.toString())) { sha256(it) }
            assertEquals(expected, actual)
        }
    }

    @Test fun previewVerificationRoundTrips() {
        // preview() removes sha256 and re-serializes; that must reproduce
        // the exact body that was hashed, or integrity checks would fail.
        val json = JSONObject()
            .put("format", "samavod-library-backup")
            .put("backupId", "id-1")
            .put("remoteInventories", JSONArray().put(
                JSONObject().put("accountUrl", "https://example.invalid")
                    .put("files", JSONArray().put(JSONObject().put("path", "/a/b.mkv")))
            ))
        val exported = backupJsonWithSha256(json) { sha256(it) }
        val parsed = JSONObject(exported)
        val expected = parsed.optString("sha256")
        parsed.remove("sha256")
        assertEquals(expected, sha256(parsed.toString(2)))
        // The source object is not mutated; no caller relied on the old put.
        assertFalse(json.has("sha256"))
    }

    @Test fun randomObjectsMatchLegacy() {
        val random = Random(36)
        repeat(200) {
            val json = JSONObject()
            repeat(random.nextInt(0, 12)) { index ->
                when (random.nextInt(4)) {
                    0 -> json.put("k$index", "v${random.nextInt(1000)} مسلسل")
                    1 -> json.put("k$index", random.nextLong())
                    2 -> json.put("k$index", JSONArray().put(random.nextInt()).put("x"))
                    else -> json.put("k$index", JSONObject().put("nested", random.nextBoolean()))
                }
            }
            val expected = legacy(JSONObject(json.toString()))
            val actual = backupJsonWithSha256(JSONObject(json.toString())) { sha256(it) }
            assertEquals(expected, actual)
        }
    }
}
