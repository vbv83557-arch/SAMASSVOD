package com.samavod.vod

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

/** Renders the isolated Dashboard presentation model without owning Activity navigation or data. */
internal object DashboardUiRenderer {
    fun render(
        context: Context,
        model: DashboardUiModel,
        rtl: Boolean,
        onNavigate: (DashboardUiDestination) -> Unit,
        onRefresh: (DashboardUiRefreshDecision) -> Unit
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

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = root.layoutDirection
        }
        val title = UiKit.text(context, if (rtl) "لوحة التحكم" else "Dashboard", 22f, Ds.ink(), true)
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val refresh = UiKit.button(context, if (rtl) "تحديث ↻" else "Refresh ↻") {
            onRefresh(model.refreshDecision)
        }.apply {
            tag = REFRESH_TAG
            isEnabled = model.refreshEnabled
            alpha = if (isEnabled) 1f else 0.55f
        }
        header.addView(refresh)
        root.addView(header)

        val status = UiKit.card(context).apply {
            tag = ACCOUNT_SUMMARY_TAG
            addView(UiKit.text(context, model.connectionLabel, 13f, Ds.teal(), true))
            addView(UiKit.text(context, model.dataStateLabel, 12f, Ds.muted(), true))
            addView(UiKit.text(context, model.accountSummary, 13f, Ds.ink(), true))
            addView(UiKit.text(context, model.indexSummary, 12f, Ds.muted()))
            isClickable = true
            isFocusable = true
            setOnClickListener { onNavigate(DashboardUiDestination.SOURCES) }
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 12)
        })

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

        val operations = UiKit.card(context).apply {
            tag = OPERATIONS_SUMMARY_TAG
            addView(UiKit.text(context, if (rtl) "مركز العمليات" else "OPERATIONS CENTER", 12f, Ds.muted(), true))
            addView(UiKit.text(context, model.operationsSummary, 14f, Ds.ink(), true))
            isClickable = true
            isFocusable = true
            setOnClickListener { onNavigate(DashboardUiDestination.OPERATIONS) }
        }
        root.addView(operations, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = UiKit.dp(context, 12)
        })
        return root
    }

    const val REFRESH_TAG = "dashboard-refresh"
    const val ACCOUNT_SUMMARY_TAG = "dashboard-account-summary"
    const val OPERATIONS_SUMMARY_TAG = "dashboard-operations-summary"
}
