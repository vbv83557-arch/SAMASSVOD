package com.samavod.vod

import android.content.Context
import android.view.View
import android.widget.LinearLayout

/**
 * The one production renderer for the More hub.
 *
 * It draws only the routes that [MoreHubProductionRoutes] publishes, so a card always opens an
 * implemented section. The host owns navigation: a tap reports the target section through
 * [onOpen]. This class creates no destination and no placeholder entry.
 */
internal object MoreHubProductionRenderer {
    const val CARD_TAG_PREFIX = "more-hub-feature-"
    const val CATEGORY_TAG_PREFIX = "more-hub-category-"

    fun render(
        context: Context,
        routes: List<MoreHubProductionRoute>,
        rtl: Boolean,
        onOpen: (Sections) -> Unit
    ): LinearLayout {
        val hub = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(0, UiKit.dp(context, 8), 0, UiKit.dp(context, 12))
        }
        hub.addView(UiKit.text(context, if (rtl) "مركز المزيد" else "More tools hub", 17f, Ds.ink(), true))
        hub.addView(
            UiKit.text(
                context,
                if (rtl) "وظائف إنتاجية مرتبطة بوجهات حقيقية" else "Production features linked to real destinations",
                12f,
                Ds.muted()
            ).apply { setPadding(0, UiKit.dp(context, 3), 0, UiKit.dp(context, 10)) }
        )
        MoreHubProductionCategory.values().forEach { category ->
            val inCategory = routes.filter { it.category == category }
            if (inCategory.isEmpty()) return@forEach
            hub.addView(
                UiKit.text(context, categoryTitle(category, rtl), 12f, Ds.muted(), true).apply {
                    tag = CATEGORY_TAG_PREFIX + category.name
                    setPadding(0, UiKit.dp(context, 8), 0, UiKit.dp(context, 5))
                }
            )
            inCategory.forEach { route ->
                val card = UiKit.card(context).apply {
                    tag = CARD_TAG_PREFIX + route.id
                    isClickable = true
                    isFocusable = true
                    contentDescription = if (rtl) {
                        "${route.titleArabic}. ${route.descriptionArabic}"
                    } else {
                        "${route.titleEnglish}. ${route.descriptionEnglish}"
                    }
                    setOnClickListener { onOpen(route.section) }
                }
                card.addView(
                    UiKit.text(context, if (rtl) route.titleArabic else route.titleEnglish, 14f, Ds.ink(), true)
                )
                card.addView(
                    UiKit.text(
                        context,
                        if (rtl) route.descriptionArabic else route.descriptionEnglish,
                        11f,
                        Ds.muted()
                    ).apply { setPadding(0, UiKit.dp(context, 2), 0, 0) }
                )
                hub.addView(
                    card,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = UiKit.dp(context, 6) }
                )
            }
        }
        return hub
    }

    fun categoryTitle(category: MoreHubProductionCategory, rtl: Boolean): String = when (category) {
        MoreHubProductionCategory.FILE_TOOLS -> if (rtl) "أدوات الملفات" else "File tools"
        MoreHubProductionCategory.SCAN_TOOLS -> if (rtl) "أدوات الفحص" else "Scan tools"
        MoreHubProductionCategory.ORGANIZATION -> if (rtl) "أدوات التنظيم" else "Organization"
        MoreHubProductionCategory.BACKUP -> if (rtl) "النسخ الاحتياطي" else "Backup"
        MoreHubProductionCategory.ANALYTICS -> if (rtl) "التحليلات" else "Analytics"
        MoreHubProductionCategory.ACCOUNTS -> if (rtl) "الحسابات" else "Accounts"
        MoreHubProductionCategory.HELP -> if (rtl) "التعليمات" else "Help"
        MoreHubProductionCategory.SETTINGS -> if (rtl) "الإعدادات" else "Settings"
    }
}
