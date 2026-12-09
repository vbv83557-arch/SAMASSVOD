package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LogsScreenTest {
    private val entries = listOf(
        "[API] GET /",
        "[Error] Request failed",
        "[Warning] Slow response"
    )

    @Test
    fun rendersFilteredEntriesAndReportsQueryAndFilterChanges() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val queries = mutableListOf<String>()
        val filters = mutableListOf<String>()
        val root = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "all",
            query = "",
            onQueryChanged = queries::add,
            onQuerySubmitted = {},
            onFilterSelected = filters::add,
            onCopy = {},
            onShare = {},
            onClear = {}
        )

        assertNotNull(findText(root) { it == "[API] GET /" })
        assertNotNull(findText(root) { it == "[Error] Request failed" })
        assertNotNull(findText(root) { it == "[Warning] Slow response" })
        val search = findEditText(root)
        assertNotNull(search)
        search!!.setText("failed")
        assertEquals(listOf("failed"), queries)
        findText(root) { it == "Error" }!!.performClick()
        assertEquals(listOf("Error"), filters)
    }

    @Test
    fun emptyStateAndActionCallbacksAreExposed() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        var copied: List<String>? = null
        var shared: List<String>? = null
        var cleared = false
        val root = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "missing",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = { copied = it },
            onShare = { shared = it },
            onClear = { cleared = true }
        )

        assertNotNull(findText(root) { it == "No matching log entries." || it == "لا توجد سجلات مطابقة." })
        findText(root) { it.contains("copy", ignoreCase = true) || it.contains("نسخ") }!!.performClick()
        findText(root) { it.contains("share", ignoreCase = true) || it.contains("مشاركة") }!!.performClick()
        findText(root) { it.contains("clear", ignoreCase = true) || it.contains("مسح") }!!.performClick()
        assertEquals(emptyList<String>(), copied)
        assertEquals(emptyList<String>(), shared)
        assertTrue(cleared)
    }

    @Test
    fun rendersArabicRtlAndEnglishLtr() {
        listOf("ar" to View.LAYOUT_DIRECTION_RTL, "en" to View.LAYOUT_DIRECTION_LTR).forEach { (language, direction) ->
            val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
            LanguageManager.set(activity, language)
            val root = LogsScreen(activity).view(
                entries = emptyList(),
                selectedFilter = "all",
                query = "",
                onQueryChanged = {},
                onQuerySubmitted = {},
                onFilterSelected = {},
                onCopy = {},
                onShare = {},
                onClear = {}
            )
            assertEquals(direction, root.layoutDirection)
            assertEquals(direction, findEditText(root)!!.layoutDirection)
        }
    }

    private fun findEditText(root: View): EditText? {
        if (root is EditText) return root
        if (root !is ViewGroup) return null
        for (index in 0 until root.childCount) findEditText(root.getChildAt(index))?.let { return it }
        return null
    }

    private fun findText(root: View, predicate: (String) -> Boolean): TextView? {
        if (root is TextView && predicate(root.text.toString())) return root
        if (root !is ViewGroup) return null
        for (index in 0 until root.childCount) findText(root.getChildAt(index), predicate)?.let { return it }
        return null
    }
}
