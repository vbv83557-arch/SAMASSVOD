package com.samavod.vod

import android.content.Context
import android.widget.LinearLayout

/**
 * Production adapter from the real route catalogue to the accepted More Hub presentation layer.
 *
 * This class owns route-to-action binding only. Grouping, localization, availability semantics,
 * accessibility and card rendering are delegated to MoreHubUiPresentation/MoreHubUiRenderer.
 */
internal object MoreHubProductionRenderer {
    const val CARD_TAG_PREFIX = MoreHubUiRenderer.CARD_TAG_PREFIX
    const val CATEGORY_TAG_PREFIX = "more-hub-category-"

    fun render(
        context: Context,
        routes: List<MoreHubProductionRoute>,
        rtl: Boolean,
        onOpen: (Sections) -> Unit
    ): LinearLayout {
        val features = routes.map { route ->
            MoreHubFeatureInput(
                id = route.id,
                category = MoreHubCategory.valueOf(route.category.name),
                titleEnglish = route.titleEnglish,
                titleArabic = route.titleArabic,
                descriptionEnglish = route.descriptionEnglish,
                descriptionArabic = route.descriptionArabic,
                availability = MoreHubAvailability.AVAILABLE,
                onAction = { onOpen(route.section) }
            )
        }
        val language = if (rtl) MoreHubLanguage.ARABIC else MoreHubLanguage.ENGLISH
        val model = MoreHubUiPresentation.present(features, language)
        val rendered = MoreHubUiRenderer.render(context, model, rtl)
        val content = rendered.getChildAt(0) as? LinearLayout ?: return LinearLayout(context)

        content.addView(
            UiKit.text(context, if (rtl) "مركز المزيد" else "More tools hub", 17f, Ds.ink(), true),
            0
        )
        content.addView(
            UiKit.text(
                context,
                if (rtl) "وظائف إنتاجية مرتبطة بوجهات حقيقية" else "Production features linked to real destinations",
                12f,
                Ds.muted()
            ).apply { setPadding(0, UiKit.dp(context, 3), 0, UiKit.dp(context, 10)) },
            1
        )
        // The shared renderer returns a ScrollView containing this LinearLayout. The host
        // embeds the content in its own drawer ScrollView, so detach it before returning.
        rendered.removeView(content)
        return content
    }
}
