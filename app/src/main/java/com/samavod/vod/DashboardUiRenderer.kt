package com.samavod.vod

import android.content.Context
import android.view.View
import android.widget.LinearLayout

/** Renders the isolated Dashboard presentation model without owning Activity navigation or data. */
internal object DashboardUiRenderer {
    fun render(
        context: Context,
        model: DashboardUiModel,
        rtl: Boolean,
        onNavigate: (DashboardUiDestination) -> Unit
    ): LinearLayout {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                UiKit.dp(context, 16),
                UiKit.dp(context, 12),
                UiKit.dp(context, 16),
                UiKit.dp(context, 24)
            )
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }

        val metricsTitle = UiKit.text(context, if (rtl) "نظرة عامة" else "OVERVIEW", 12f, Ds.muted(), true)
        root.addView(metricsTitle, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 18)
            bottomMargin = UiKit.dp(context, 8)
        })
        model.metrics.chunked(3).forEach { group ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = root.layoutDirection
            }
            group.forEach { metric ->
                val tile = UiKit.card(context).apply {
                    tag = metric.id
                    isClickable = true
                    isFocusable = true
                    contentDescription = metric.label + ": " +
                        (metric.value ?: if (rtl) "غير متاح" else "Unavailable")
                    addView(UiKit.text(context, metric.label, 11f, Ds.muted(), true))
                    addView(UiKit.text(context, metric.value ?: if (rtl) "غير متاح" else "Unavailable", 20f, Ds.ink(), true))
                    setOnClickListener { onNavigate(metric.destination) }
                }
                row.addView(tile, LinearLayout.LayoutParams(0, UiKit.dp(context, 92), 1f).apply {
                    marginEnd = UiKit.dp(context, 6)
                    marginStart = UiKit.dp(context, 6)
                })
            }
            root.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = UiKit.dp(context, 7)
            })
        }

        val shortcutsTitle = UiKit.text(context, if (rtl) "اختصارات" else "QUICK ACTIONS", 12f, Ds.muted(), true)
        root.addView(shortcutsTitle, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 14)
            bottomMargin = UiKit.dp(context, 8)
        })
        model.shortcuts.chunked(2).forEach { group ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = root.layoutDirection
            }
            group.forEach { shortcut ->
                val button = UiKit.button(context, "${shortcut.symbol}   ${shortcut.label}") {
                    onNavigate(shortcut.destination)
                }.apply {
                    // Decorative symbol: screen readers announce the label only.
                    contentDescription = shortcut.label
                    tag = shortcut.destination
                    textSize = 12f * UiKit.textScale
                }
                row.addView(button, LinearLayout.LayoutParams(0, UiKit.dp(context, 58), 1f).apply {
                    marginEnd = UiKit.dp(context, 4)
                    marginStart = UiKit.dp(context, 4)
                })
            }
            root.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = UiKit.dp(context, 7)
            })
        }

        return root
    }

}
