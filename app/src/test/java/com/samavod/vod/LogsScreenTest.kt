package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.view.inputmethod.EditorInfo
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
        findText(root) { it == "Error" || it == "أخطاء" }!!.performClick()
        assertEquals(listOf("Error"), filters)

        val filteredRoot = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "Error",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        assertNotNull(findText(filteredRoot) { it == "[Error] Request failed" })
        assertTrue(findText(filteredRoot) { it == "[API] GET /" } == null)
        assertTrue(findText(filteredRoot) { it == "[Warning] Slow response" } == null)

        val queryRoot = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "all",
            query = "failed",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        assertNotNull(findText(queryRoot) { it == "[Error] Request failed" })
        assertTrue(findText(queryRoot) { it == "[API] GET /" } == null)
        assertTrue(findText(queryRoot) { it == "[Warning] Slow response" } == null)

        val card = (queryRoot as ViewGroup).getChildAt(3)
        assertEquals(UiKit.dp(activity, 14), (card.layoutParams as android.widget.LinearLayout.LayoutParams).bottomMargin)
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

        assertNotNull(findText(root) { it.startsWith("No matching log entries.") || it.startsWith("لا توجد سجلات مطابقة.") })
        findText(root) { it.contains("copy", ignoreCase = true) || it.contains("نسخ") }!!.performClick()
        findText(root) { it.contains("share", ignoreCase = true) || it.contains("مشاركة") }!!.performClick()
        findText(root) { it.contains("clear", ignoreCase = true) || it.contains("مسح") }!!.performClick()
        assertEquals(emptyList<String>(), copied)
        assertEquals(emptyList<String>(), shared)
        assertTrue(cleared)
    }

    @Test
    fun selectedFilterAndEmptyStateAreExposedToScreenReaders() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        LanguageManager.set(activity, "en")
        val root = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "Error",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        val selected = findText(root) { it == "Error" }!!
        assertTrue(selected.isSelected)
        assertEquals("Error, selected", selected.contentDescription)
        assertTrue(findText(root) { it == "All" }!!.isSelected.not())

        val emptyRoot = LogsScreen(activity).view(
            entries = entries,
            selectedFilter = "missing",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        val empty = findText(emptyRoot) { it == "No matching log entries. Try a different search or filter, or run an operation first." }!!
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, empty.accessibilityLiveRegion)
    }

    @Test
    fun imeSearchSubmitsOnceAndRebuildsFilteredResults() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        var query = ""
        var submitted = 0
        var rendered: View? = null

        fun render() {
            rendered = LogsScreen(activity).view(
                entries = entries,
                selectedFilter = "all",
                query = query,
                onQueryChanged = { query = it },
                onQuerySubmitted = { submitted++; render() },
                onFilterSelected = {},
                onCopy = {},
                onShare = {},
                onClear = {}
            )
        }

        render()
        val search = findEditText(rendered!!)
        assertNotNull(search)
        search!!.setText("failed")
        search.onEditorAction(EditorInfo.IME_ACTION_SEARCH)
        assertEquals(1, submitted)
        assertNotNull(findText(rendered!!) { it == "[Error] Request failed" })
        assertTrue(findText(rendered!!) { it == "[API] GET /" } == null)
        assertTrue(findText(rendered!!) { it == "[Warning] Slow response" } == null)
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
            assertEquals(EditorInfo.IME_ACTION_SEARCH, findEditText(root)!!.imeOptions)
            assertEquals(findEditText(root)!!.hint.toString(), findEditText(root)!!.contentDescription.toString())
            if (language == "ar") {
                listOf("الكل", "أخطاء", "تحذيرات", "عمليات", "اتصال").forEach { label ->
                    assertNotNull(findText(root) { it == label })
                }
                assertTrue(findText(root) { it == "Error" || it == "Warning" || it == "Operation" || it == "Connection" } == null)
            }
        }
    }

    @Test
    fun logEntriesStayLtrInsideArabicUi() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        LanguageManager.set(activity, "ar")
        val entry = "12-16 06:40 • queue:download • /movies/a.mkv"
        val root = LogsScreen(activity).view(
            entries = listOf(entry),
            selectedFilter = "all",
            query = "",
            onQueryChanged = {},
            onQuerySubmitted = {},
            onFilterSelected = {},
            onCopy = {},
            onShare = {},
            onClear = {}
        )
        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        val entryView = findText(root) { it == entry }!!
        assertEquals(View.LAYOUT_DIRECTION_LTR, entryView.layoutDirection)
        assertEquals(View.TEXT_DIRECTION_LTR, entryView.textDirection)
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
