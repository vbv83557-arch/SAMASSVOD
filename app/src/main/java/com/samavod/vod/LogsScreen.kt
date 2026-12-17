package com.samavod.vod

import android.content.Context
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.inputmethod.EditorInfo

/** Builds the logs content while keeping log state and ownership in MainActivity. */
class LogsScreen(private val context: Context) {
    fun view(
        entries: List<String>,
        selectedFilter: String,
        query: String,
        onQueryChanged: (String) -> Unit,
        onQuerySubmitted: () -> Unit,
        onFilterSelected: (String) -> Unit,
        onCopy: (List<String>) -> Unit,
        onShare: (List<String>) -> Unit,
        onClear: () -> Unit
    ): View {
        val ar = LanguageManager.rtl(context)
        val filtered = LogEntryFilter.filter(entries, selectedFilter, query)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        root.addView(
            UiKit.row(
                context,
                UiKit.button(context, if (ar) "▣  نسخ السجل" else "▣  Copy log") { onCopy(filtered) }.apply { contentDescription = Tr.text(context, "copy") },
                UiKit.button(context, if (ar) "مشاركة السجل" else "Share log") { onShare(filtered) },
                UiKit.button(context, "⌫  ${Tr.text(context, "clear")}") { onClear() }.apply { contentDescription = Tr.text(context, "clear") }
            )
        )
        val search = EditText(context).apply {
            hint = if (ar) "ابحث في السجل" else "Search logs"
            contentDescription = hint
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            // Start-aligned in both languages; resolves against the explicit
            // layoutDirection above, not the host/system direction.
            gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setSingleLine()
            setText(query)
            setSelection(text.length)
            UiKit.styleInput(this)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, _, _ -> onQuerySubmitted(); true }
            addTextChangedListener(SimpleTextWatcher { onQueryChanged(it) })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, UiKit.dp(context, 48)))
        val filters = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val filterRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        listOf("all", "API", "Error", "Warning", "Operation", "Connection").forEach { key ->
            val label = if (!ar) {
                if (key == "all") "All" else key
            } else when (key) {
                "all" -> "الكل"
                "API" -> "API"
                "Error" -> "أخطاء"
                "Warning" -> "تحذيرات"
                "Operation" -> "عمليات"
                "Connection" -> "اتصال"
                else -> key
            }
            filterRow.addView(UiKit.button(context, label, selectedFilter == key) { onFilterSelected(key) }.apply {
                // The active filter was signalled by colour alone; expose it
                // to screen readers the same way as the other filter rails.
                isSelected = selectedFilter == key
                if (isSelected) {
                    contentDescription = if (ar) "$label، محدد" else "$label, selected"
                }
            })
        }
        filters.addView(filterRow)
        root.addView(filters, LinearLayout.LayoutParams(-1, -2))
        val card = UiKit.card(context)
        if (filtered.isEmpty()) {
            card.addView(UiKit.text(context, if (ar) "لا توجد سجلات مطابقة. جرّب تغيير البحث أو المرشح، أو نفّذ عملية أولًا." else "No matching log entries. Try a different search or filter, or run an operation first.", 14f, Ds.muted()).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            })
        }
        filtered.forEach { entry ->
            card.addView(UiKit.text(context, entry, 13f, Ds.ink()).apply {
                setTextIsSelectable(true)
                setTextColor(Ds.ink())
                // Log lines are technical LTR text ("MM-dd HH:mm • action • detail",
                // paths and URLs). Pin them LTR even in the Arabic UI so the bidi
                // algorithm does not reverse the time/action/detail segments;
                // gravity START then resolves to the left edge.
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                textDirection = View.TEXT_DIRECTION_LTR
            })
        }
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = UiKit.dp(context, 14)
        })
        return root
    }

    private class SimpleTextWatcher(private val changed: (String) -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            changed(s?.toString().orEmpty())
        }
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }
}
