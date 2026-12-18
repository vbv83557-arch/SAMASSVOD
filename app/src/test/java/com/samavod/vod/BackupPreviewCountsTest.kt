package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupPreviewCountsTest {
    private fun group(vararg rows: Any): JSONObject =
        JSONObject().put("accountUrl", "https://list.example").put("files", JSONArray(rows.toList()))

    @Test
    fun countsFilesAndFoldersAcrossGroups() {
        val groups = JSONArray(listOf(
            group(
                JSONObject().put("path", "/Movies").put("directory", true),
                JSONObject().put("path", "/Movies/a.mp4").put("directory", false),
                JSONObject().put("path", "/Movies/b.mp4")
            ),
            group(JSONObject().put("path", "/Series").put("directory", true))
        ))
        assertEquals(4 to 2, backupRemoteCounts(groups))
    }

    @Test
    fun malformedGroupsAndRowsContributeAsBefore() {
        val groups = JSONArray(listOf(
            "not-an-object",
            JSONObject().put("accountUrl", "https://list.example"),
            group("not-a-row", JSONObject().put("path", "/x").put("directory", "true"))
        ))
        // Non-object group and missing files array add zero; the string row
        // counts as a file but not a folder; optBoolean parses "true".
        assertEquals(2 to 1, backupRemoteCounts(groups))
    }

    @Test
    fun emptyGroupsCountZero() {
        assertEquals(0 to 0, backupRemoteCounts(JSONArray()))
        assertEquals(0 to 0, backupRemoteCounts(JSONArray(listOf(group()))))
    }
}
