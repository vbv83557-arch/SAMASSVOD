package com.samavod.vod

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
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
        assertTrue("Search must be visible on the topic index", findText(root) {
            it == if (arabic) "ابحث في التعليمات" else "Search help topics"
        } != null)

        dialog.dismiss()
        activity.finish()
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
