package com.samavod.vod

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/** Renders host-supplied More Hub items; it never owns navigation or feature execution. */
internal object MoreHubUiRenderer {
    const val CARD_TAG_PREFIX = "more-hub-card-"

    fun render(context: Context, model: MoreHubUiModel, rtl: Boolean): ScrollView {
        val direction = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            layoutDirection = direction
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = direction
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setPadding(UiKit.dp(context, 16), UiKit.dp(context, 12),
                UiKit.dp(context, 16), UiKit.dp(context, 24))
        }
        if (model.groups.isEmpty()) {
            val empty = UiKit.text(context, model.emptyMessage, 15f, Ds.muted()).apply {
                tag = "more-hub-empty"
                contentDescription = model.emptyMessage
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                layoutDirection = direction
            }
            content.addView(empty, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = UiKit.dp(context, 20)
            })
        } else {
            model.groups.forEach { group ->
                val heading = UiKit.text(context, group.title, 13f, Ds.muted(), true).apply {
                    tag = "more-hub-category-" + group.category.name
                    contentDescription = group.title
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                    layoutDirection = direction
                }
                content.addView(heading, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = UiKit.dp(context, 16)
                    bottomMargin = UiKit.dp(context, 8)
                })
                group.features.forEach { feature ->
                    val card = UiKit.card(context).apply {
                        tag = "more-hub-feature-" + feature.id
                        layoutDirection = direction
                        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                        minimumHeight = UiKit.dp(context, 76)
                        contentDescription = feature.contentDescription
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                        isEnabled = feature.isEnabled
                        isClickable = feature.isEnabled && feature.onAction != null
                        isFocusable = feature.isEnabled && feature.onAction != null
                        if (feature.isEnabled && feature.onAction != null) {
                            setOnClickListener { feature.onAction.invoke() }
                        }
                    }
                    card.addView(UiKit.text(context, feature.title, 16f, Ds.ink(), true).apply {
                        tag = "more-hub-feature-title-" + feature.id
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        layoutDirection = direction
                    }, LinearLayout.LayoutParams(-1, -2))
                    card.addView(UiKit.text(context, feature.description, 13f, Ds.muted()).apply {
                        tag = "more-hub-feature-description-" + feature.id
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        layoutDirection = direction
                    }, LinearLayout.LayoutParams(-1, -2).apply {
                        topMargin = UiKit.dp(context, 3)
                    })
                    val status = if (feature.unavailableReason.isNullOrBlank()) {
                        feature.availabilityLabel
                    } else feature.availabilityLabel + " — " + feature.unavailableReason
                    card.addView(UiKit.text(context, status, 12f,
                        if (feature.isEnabled) Ds.teal() else Ds.muted()).apply {
                        tag = "more-hub-feature-status-" + feature.id
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        layoutDirection = direction
                    }, LinearLayout.LayoutParams(-1, -2).apply {
                        topMargin = UiKit.dp(context, 5)
                    })
                    content.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = UiKit.dp(context, 8)
                    })
                }
            }
        }
        scroll.addView(content)
        return scroll
    }
}
