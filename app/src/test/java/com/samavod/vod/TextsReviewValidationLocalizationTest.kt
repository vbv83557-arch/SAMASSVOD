package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TextsReviewValidationLocalizationTest {
    private fun assertArabic(message: String?) {
        assertTrue("expected Arabic message, was: $message", message != null && message.any { it in '\u0600'..'\u06FF' })
    }

    @Test
    fun ruleValidationErrorsAreArabicWhenRequestedAndEnglishByDefault() {
        val broken = AutomationRule(
            id = 1,
            name = "",
            extension = "",
            containsText = "",
            targetPath = "relative",
            move = false,
            minSizeBytes = 500,
            maxSizeBytes = 100,
            modifiedBeforeMillis = 100,
            modifiedAfterMillis = 200,
            pathPrefix = "relative",
            accountUrl = "ftp://example"
        )
        val english = OrganizationRuleEngine.validate(broken)
        val arabic = OrganizationRuleEngine.validate(broken, arabic = true)
        assertEquals(english.size, arabic.size)
        assertTrue(english.isNotEmpty())
        arabic.forEach { assertArabic(it) }
        assertEquals("Rule name is required", english.first())
    }

    @Test
    fun clipboardTargetErrorsAreArabicWhenRequestedAndEnglishByDefault() {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("samavod.db")
        val clipboard = FileClipboard(ScanDatabase(context))
        val snapshot = ClipboardSnapshot(
            sourceAccount = "https://one",
            sourcePath = "/Movies",
            operation = "COPY",
            created = 0,
            items = listOf(RemoteEntry("Action", "/Movies/Action", true, 0, ""))
        )
        assertEquals(
            "Source and destination are the same folder",
            clipboard.validateTarget(snapshot, "https://one", "/Movies/")
        )
        assertArabic(clipboard.validateTarget(snapshot, "https://one", "/Movies/", arabic = true))
        assertArabic(clipboard.validateTarget(snapshot, "https://one", "/Movies/Action/Sub", arabic = true))
    }

    @Test
    fun transferPathErrorsAreArabicWhenRequestedAndEnglishByDefault() {
        val file = RemoteEntry("a.mkv", "/Movies/a.mkv", false, 0, "")
        val folder = RemoteEntry("Action", "/Movies/Action", true, 0, "")
        assertEquals(
            "Source and destination are the same folder",
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(file), "https://one", "/Movies/")
        )
        assertArabic(
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(file), "https://one", "/Movies/", arabic = true)
        )
        assertArabic(
            RemoteTransferPathPolicy.validate("https://one", "/Movies", listOf(folder), "https://one", "/Movies/Action/Sub", arabic = true)
        )
        assertArabic(
            RemoteTransferPathPolicy.validate("https://one", "/Movies/../", listOf(file), "https://one", "/Archive", arabic = true)
        )
        val traversal = RemoteEntry("secret.txt", "/Movies/../secret.txt", false, 0, "")
        val unsafe = RemoteTransferPathPolicy.validate(
            "https://one", "/Movies", listOf(traversal), "https://one", "/Archive", arabic = true
        )
        assertArabic(unsafe)
        assertTrue(unsafe!!.contains(traversal.path))
    }
}
