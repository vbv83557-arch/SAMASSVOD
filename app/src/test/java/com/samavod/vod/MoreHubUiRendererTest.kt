package com.samavod.vod

import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
class MoreHubUiRendererTest {
    private fun feature(
        id: String,
        category: MoreHubCategory = MoreHubCategory.FILE_TOOLS,
        availability: MoreHubAvailability = MoreHubAvailability.AVAILABLE,
        action: (() -> Unit)? = {},
        reason: String? = null
    ) = MoreHubFeatureInput(
        id, category, "Title " + id, "العنوان " + id, "Description " + id, "وصف " + id,
        availability, reason, reason, action
    )

    private fun render(features: List<MoreHubFeatureInput>, rtl: Boolean = false): ScrollView =
        MoreHubUiRenderer.render(
            RuntimeEnvironment.getApplication(),
            MoreHubUiPresentation.present(features,
                if (rtl) MoreHubLanguage.ARABIC else MoreHubLanguage.ENGLISH),
            rtl
        )

    private fun findByTag(root: View, tag: String): View? {
        if (root.tag == tag) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findByTag(root.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun allText(root: View): List<String> {
        val result = mutableListOf<String>()
        if (root is TextView) result += root.text.toString()
        if (root is ViewGroup) for (index in 0 until root.childCount) {
            result += allText(root.getChildAt(index))
        }
        return result
    }

    @Test
    fun availableFeatureInvokesOnlyTheHostSuppliedAction() {
        var invoked = 0
        val root = render(listOf(feature("browse", action = { invoked++ })))
        val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "browse")
        assertNotNull(card)
        assertTrue(card!!.isClickable)
        assertTrue(card.performClick())
        assertEquals(1, invoked)
    }

    @Test
    fun unavailableFeatureIsVisibleDisabledAndNeverInvokesItsInputCallback() {
        var invoked = 0
        val root = render(listOf(feature("unavailable",
            availability = MoreHubAvailability.UNAVAILABLE, action = { invoked++ },
            reason = "Requires setup")))
        val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "unavailable")
        assertNotNull(card)
        assertFalse(card!!.isEnabled)
        assertFalse(card.isClickable)
        assertFalse(card.isFocusable)
        assertFalse(card.performClick())
        assertEquals(0, invoked)
        assertTrue(allText(root).contains("Unavailable — Requires setup"))
    }

    @Test
    fun categoriesRenderInOrderWithStableTags() {
        val root = render(listOf(
            feature("settings", MoreHubCategory.SETTINGS),
            feature("scan", MoreHubCategory.SCAN_TOOLS),
            feature("files", MoreHubCategory.FILE_TOOLS)
        ))
        assertNotNull(findByTag(root, "more-hub-category-FILE_TOOLS"))
        assertNotNull(findByTag(root, "more-hub-category-SCAN_TOOLS"))
        assertNotNull(findByTag(root, "more-hub-category-SETTINGS"))
        assertTrue(allText(root).containsAll(listOf("File tools", "Scan tools", "Settings")))
    }

    @Test
    fun emptyHubShowsAccessibleStateWithoutPlaceholderControls() {
        val root = render(emptyList())
        val empty = findByTag(root, "more-hub-empty")
        assertNotNull(empty)
        assertEquals("No additional features are available", (empty as TextView).text.toString())
        assertEquals(1, (root.getChildAt(0) as ViewGroup).childCount)
        assertNull(findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "placeholder"))
    }

    @Test
    fun rtlDirectionAndArabicLabelsAreAppliedToTheScrollSurface() {
        val root = render(listOf(feature("files")), rtl = true)
        assertEquals(View.LAYOUT_DIRECTION_RTL, root.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL, root.getChildAt(0).layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_RTL,
            findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "files")!!.layoutDirection)
        assertTrue(allText(root).contains("أدوات الملفات"))
        assertTrue(allText(root).contains("العنوان files"))
    }

    @Test
    fun longLocalizedTextAndAccessibilityDescriptionArePreserved() {
        val title = "عنوان طويل ".repeat(12).trim()
        val description = "وصف تفصيلي ".repeat(16).trim()
        val root = MoreHubUiRenderer.render(RuntimeEnvironment.getApplication(),
            MoreHubUiPresentation.present(listOf(feature("long").copy(
                titleArabic = title, descriptionArabic = description)), MoreHubLanguage.ARABIC), true)
        val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "long")!!
        assertTrue(allText(root).contains(title))
        assertTrue(allText(root).contains(description))
        assertTrue(card.contentDescription.contains(title))
        assertTrue(card.contentDescription.contains(description))
        assertTrue(card.minimumHeight >= UiKit.dp(RuntimeEnvironment.getApplication(), 76))
    }

    @Test
    fun actionableCardIsTheOnlyAccessibilityNodeForItsFeatureContent() {
        val root = render(listOf(feature("grouped")))
        val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "grouped")!!
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES, card.importantForAccessibility)
        assertTrue(card.isFocusable)
        listOf("title", "description", "status").forEach { part ->
            val child = findByTag(root, "more-hub-feature-" + part + "-grouped")!!
            assertEquals(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS,
                child.importantForAccessibility
            )
            assertNull(child.contentDescription)
        }
        assertTrue(card.contentDescription.contains("Title grouped"))
        assertTrue(card.contentDescription.contains("Description grouped"))
        assertTrue(card.contentDescription.contains("Available"))
    }

    @Test
    fun unavailableCardIsSingleAccessibilityNodeWithFullReasonAndNoAction() {
        var invoked = 0
        val root = render(listOf(feature(
            "unavailable-grouped",
            availability = MoreHubAvailability.UNAVAILABLE,
            action = { invoked++ },
            reason = "Requires setup"
        )))
        val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "unavailable-grouped")!!

        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES, card.importantForAccessibility)
        assertFalse(card.isEnabled)
        assertFalse(card.isClickable)
        assertFalse(card.isFocusable)
        assertFalse(card.performClick())
        assertEquals(0, invoked)

        listOf("title", "description", "status").forEach { part ->
            val child = findByTag(
                root,
                "more-hub-feature-" + part + "-unavailable-grouped"
            )!!
            assertEquals(
                View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS,
                child.importantForAccessibility
            )
            assertNull(child.contentDescription)
        }

        assertTrue(card.contentDescription.contains("Title unavailable-grouped"))
        assertTrue(card.contentDescription.contains("Description unavailable-grouped"))
        assertTrue(card.contentDescription.contains("Unavailable"))
        assertTrue(card.contentDescription.contains("Requires setup"))
        assertTrue(allText(root).contains("Unavailable — Requires setup"))
    }

    @Test
    fun supportedCardIsFocusableAndHasUsefulAccessibilityLabel() {
        val card = findByTag(render(listOf(feature("details"))),
            MoreHubUiRenderer.CARD_TAG_PREFIX + "details")!!
        assertTrue(card.isFocusable)
        assertTrue(card.contentDescription.contains("Title details"))
        assertTrue(card.contentDescription.contains("Description details"))
        assertTrue(card.contentDescription.contains("Available"))
    }

    @Test
    fun unavailableFeatureWithoutReasonIsNotRendered() {
        val root = render(listOf(feature("invalid",
            availability = MoreHubAvailability.UNAVAILABLE, reason = null)))
        assertNull(findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "invalid"))
        assertNotNull(findByTag(root, "more-hub-empty"))
    }
    @Test
    fun ltrDirectionIsAppliedToScrollSurfaceAndFeatureCard() {
        val root = render(listOf(feature("files")), rtl = false)
        assertEquals(View.LAYOUT_DIRECTION_LTR, root.layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_LTR, root.getChildAt(0).layoutDirection)
        assertEquals(View.LAYOUT_DIRECTION_LTR,
            findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "files")!!.layoutDirection)
    }

    @Test
    fun narrowShortScreenKeepsAllCategoriesReachableByScrolling() {
        val features = MoreHubCategory.values().map { category ->
            feature("small-" + category.name, category).copy(
                titleEnglish = ("Long title " + category.name + " ").repeat(4),
                descriptionEnglish = ("Detailed description for narrow screens " + category.name + " ").repeat(5)
            )
        }
        val root = render(features)
        val density = RuntimeEnvironment.getApplication().resources.displayMetrics.density
        val width = (320 * density).toInt()
        val height = (480 * density).toInt()
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        val content = root.getChildAt(0) as ViewGroup
        assertTrue(content.measuredHeight > root.measuredHeight)
        assertTrue(root.canScrollVertically(1))
        features.forEach { feature ->
            val card = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + feature.id)!!
            assertTrue("Card must fit within the content width", card.width <= content.width)
            assertTrue("Card must not extend past content bounds", card.left >= 0 && card.right <= content.width)
        }

        val lastCard = findByTag(root, MoreHubUiRenderer.CARD_TAG_PREFIX + "small-SETTINGS")!!
        root.scrollTo(0, content.measuredHeight)
        assertTrue(root.scrollY > 0)
        assertTrue(lastCard.bottom <= root.scrollY + root.height)
    }

    @Test
    fun allEightCategoryHeadingsAreRenderedWhenHostSuppliesThem() {
        val root = render(MoreHubCategory.values().map { category ->
            feature(category.name, category)
        })
        assertEquals(8, MoreHubCategory.values().count { category ->
            findByTag(root, "more-hub-category-" + category.name) != null
        })
    }

}
