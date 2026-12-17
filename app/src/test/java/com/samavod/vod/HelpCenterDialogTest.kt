package com.samavod.vod

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h568dp")
class HelpCenterDialogTest {
    @Test
    fun topicIndexOpensDetailsRelatedTopicsAndNavigatesBack() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val dialog = HelpCenterDialog(activity).show()
        val root = dialog.window!!.decorView
        val arabic = LanguageManager.rtl(activity)
        val firstGuide = HelpCenterCatalog.guides.first()
        val relatedGuide = HelpCenterCatalog.related(firstGuide).first()

        val openLabel = if (arabic) "فتح الموضوع" else "Open topic"
        val openButton = findText(root) { it == openLabel }
        assertNotNull("Topic index must expose an open action", openButton)
        openButton!!.performClick()

        val firstTitle = HelpCenterCatalog.title(firstGuide, arabic)
        assertNotNull("Opening a topic must show its detail page", findText(root) { it.contains(firstTitle) })

        val relatedTitle = HelpCenterCatalog.title(relatedGuide, arabic)
        val relatedLabel = "${HelpCenterCatalog.icon(relatedGuide)}  $relatedTitle"
        val relatedButton = findText(root) { it == relatedLabel }
        assertNotNull("Topic details must expose working internal links", relatedButton)
        relatedButton!!.performClick()
        assertNotNull("Internal link must open the related detail page", findText(root) { it.contains(relatedTitle) })

        val backDescription = if (arabic) "رجوع إلى الموضوع السابق" else "Back to previous topic"
        val backButton = findContentDescription(root, backDescription)
        assertNotNull("Detail page must expose a back action", backButton)
        backButton!!.performClick()
        assertNotNull("Back must return to the previous topic", findText(root) { it.contains(firstTitle) })

        findContentDescription(root, backDescription)!!.performClick()
        val indexTitle = if (arabic) "مركز التعليمات" else "Help Center"
        assertNotNull("Back from the first topic must return to the index", findText(root) { it == indexTitle })
        val indexSearch = findEditText(root)
        assertNotNull("Search must be visible on the topic index", indexSearch)
        assertTrue(
            "Search hint must match the active language",
            indexSearch!!.hint.toString() == if (arabic) "ابحث في التعليمات" else "Search help topics"
        )

        dialog.dismiss()
        activity.finish()
    }


    @Test
    fun systemBackReturnsToTopicIndexBeforeClosingDialog() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val dialog = HelpCenterDialog(activity).show()
        val root = dialog.window!!.decorView
        val arabic = LanguageManager.rtl(activity)
        val openLabel = if (arabic) "فتح الموضوع" else "Open topic"

        findText(root) { it == openLabel }!!.performClick()
        assertTrue(dialog.isShowing)

        dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        dialog.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))

        assertTrue("System back from a topic must keep the Help Center open", dialog.isShowing)
        val indexTitle = if (arabic) "مركز التعليمات" else "Help Center"
        assertNotNull("System back must return to the topic index", findText(root) { it == indexTitle })

        dialog.dismiss()
        activity.finish()
    }


    @Test
    fun dialogRendersArabicRtlAndEnglishLtr() {
        val appInfo = RuntimeEnvironment.getApplication().applicationInfo
        assertTrue(
            "Merged application manifest must explicitly enable RTL support (flags=${appInfo.flags})",
            appInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL != 0
        )
        listOf("ar", "en").forEach { language ->
            val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
            LanguageManager.set(activity, language)
            val dialog = HelpCenterDialog(activity).show()
            val root = dialog.window!!.decorView
            val search = findEditText(root)
            val arabic = language == "ar"

            assertNotNull(search)
            assertTrue(
                "Search hint must match $language",
                search!!.hint.toString() == if (arabic) "ابحث في التعليمات" else "Search help topics"
            )
            val expectedTitle = if (arabic) "مركز التعليمات" else "Help Center"
            assertNotNull("Dialog title must match $language", findText(root) { it == expectedTitle })

            val contentRoot = findParentLinearLayout(root, search!!)
            assertNotNull("Dialog must have a vertical content root", contentRoot)
            val verifiedContentRoot = requireNotNull(contentRoot) {
                "Dialog must have a vertical content root for $language"
            }
            assertTrue(
                "Production direction target must be the exact LinearLayout parent found for Search",
                verifiedContentRoot === search.parent
            )
            val expectedDirection = if (arabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            val directionSnapshot = {
                "stored=${LanguageManager.current(activity)} " +
                    "rtl=${LanguageManager.rtl(activity)} " +
                    "appFlags=${appInfo.flags} " +
                    "supportsRtl=${appInfo.flags and ApplicationInfo.FLAG_SUPPORTS_RTL != 0} " +
                    "decor=${root.layoutDirection} " +
                    "contentRoot=${verifiedContentRoot.layoutDirection} " +
                    "searchParent=${(search.parent as? View)?.layoutDirection} " +
                    "search=${search.layoutDirection}"
            }
            assertEquals(
                "Language preference must be resolved before dialog attachment for $language (${directionSnapshot()})",
                arabic,
                LanguageManager.rtl(activity)
            )
            assertEquals(
                "Content root direction must be correct immediately after show for $language (${directionSnapshot()})",
                expectedDirection,
                verifiedContentRoot.layoutDirection
            )
            assertEquals(
                "Search direction must be correct immediately after show for $language (${directionSnapshot()})",
                expectedDirection,
                search.layoutDirection
            )
            assertEquals(
                "Dialog view context must use the selected layout locale for $language",
                expectedDirection,
                search.resources.configuration.layoutDirection
            )
            assertEquals(
                "Dialog window must use the selected layout locale for $language",
                expectedDirection,
                dialog.window!!.decorView.resources.configuration.layoutDirection
            )
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(
                "Content root direction must survive the first idle/layout pass for $language (${directionSnapshot()})",
                expectedDirection,
                verifiedContentRoot.layoutDirection
            )
            assertEquals(
                "Search direction must survive the first idle/layout pass for $language (${directionSnapshot()})",
                expectedDirection,
                search.layoutDirection
            )
            val expectedParagraphDirection = if (arabic) -1 else 1
            val expectedHorizontalGravity = if (arabic) android.view.Gravity.RIGHT else android.view.Gravity.LEFT
            assertEquals(
                "Search input alignment must match $language",
                expectedHorizontalGravity,
                search.gravity and android.view.Gravity.HORIZONTAL_GRAVITY_MASK
            )
            assertEquals(
                "Search input must use first-strong text direction for $language",
                View.TEXT_DIRECTION_FIRST_STRONG,
                search.textDirection
            )
            search.setText(if (arabic) "مرحبا" else "Help")
            shadowOf(Looper.getMainLooper()).idle()
            val searchLayout = search.layout
            val actualDirection = verifiedContentRoot.layoutDirection
            val searchLayoutDirection = search.layoutDirection
            assertNotNull("Search input must lay out text for $language", searchLayout)
            assertEquals(
                "Search text must render in the expected paragraph direction for $language",
                expectedParagraphDirection,
                searchLayout!!.getParagraphDirection(0)
            )
            assertEquals(
                "Language preference must be applied for $language (stored=${LanguageManager.current(activity)}, rtl=${LanguageManager.rtl(activity)})",
                arabic,
                LanguageManager.rtl(activity)
            )
            assertEquals(
                "Dialog content direction must match $language; actual=$actualDirection expected=$expectedDirection root=${verifiedContentRoot.javaClass.simpleName}",
                expectedDirection,
                actualDirection
            )
            assertEquals(
                "Search view layout direction must match $language; actual=$searchLayoutDirection expected=$expectedDirection",
                expectedDirection,
                searchLayoutDirection
            )

            dialog.dismiss()
            activity.finish()
        }
    }

    @Test
    fun dialogWindowFitsTheCompactScreen() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val dialog = HelpCenterDialog(activity).show()
        val metrics = activity.resources.displayMetrics
        val attributes = dialog.window!!.attributes

        assertTrue(attributes.width <= metrics.widthPixels)
        assertTrue(attributes.height <= metrics.heightPixels)

        dialog.dismiss()
        activity.finish()
    }


    @Test
    fun searchFiltersTopicsAndShowsAnExplicitEmptyState() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val dialog = HelpCenterDialog(activity).show()
        val root = dialog.window!!.decorView
        val arabic = LanguageManager.rtl(activity)
        val search = findEditText(root)
        assertNotNull("The topic index must expose search", search)

        search!!.setText("no-such-help-topic-123")
        val emptyLabel = if (arabic) {
            "لا توجد تعليمات مطابقة. جرّب كلمة أقصر أو امسح البحث لعرض كل المواضيع."
        } else {
            "No matching help topics. Try a shorter word or clear the search to see every topic."
        }
        assertNotNull("Unknown search must show an empty state", findText(root) { it == emptyLabel })
        val openLabel = if (arabic) "فتح الموضوع" else "Open topic"
        assertTrue("Unknown search must not leave stale topic cards", findText(root) { it == openLabel } == null)

        search.setText("download")
        val download = HelpCenterCatalog.guides.first { it.id == "download" }
        val downloadTitle = HelpCenterCatalog.title(download, arabic)
        assertNotNull("Search must restore matching topics", findText(root) { it.contains(downloadTitle) })

        dialog.dismiss()
        activity.finish()
    }


    private fun findParentLinearLayout(root: View, target: View): android.widget.LinearLayout? {
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                val child = root.getChildAt(index)
                if (child === target && root is android.widget.LinearLayout) return root
                findParentLinearLayout(child, target)?.let { return it }
            }
        }
        return null
    }

    private fun findEditText(root: View): android.widget.EditText? {
        if (root is android.widget.EditText) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findEditText(root.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun findText(root: View, matches: (String) -> Boolean): TextView? {
        if (root is TextView && matches(root.text?.toString().orEmpty())) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findText(root.getChildAt(index), matches)?.let { return it }
            }
        }
        return null
    }

    private fun findContentDescription(root: View, description: String): View? {
        if (root.contentDescription?.toString() == description) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findContentDescription(root.getChildAt(index), description)?.let { return it }
            }
        }
        return null
    }
}
