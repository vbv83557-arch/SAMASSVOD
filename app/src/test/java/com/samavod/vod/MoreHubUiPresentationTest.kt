package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoreHubUiPresentationTest {
    private fun feature(
        id: String,
        category: MoreHubCategory = MoreHubCategory.FILE_TOOLS,
        availability: MoreHubAvailability = MoreHubAvailability.AVAILABLE,
        action: (() -> Unit)? = {},
        reasonEnglish: String? = null,
        reasonArabic: String? = null
    ) = MoreHubFeatureInput(
        id, category, "Title " + id, "العنوان " + id, "Description " + id, "وصف " + id,
        availability, reasonEnglish, reasonArabic, action
    )

    @Test
    fun groupsFollowCategoryOrderAndPreserveHostItemOrder() {
        val model = MoreHubUiPresentation.present(listOf(
            feature("settings", MoreHubCategory.SETTINGS),
            feature("scan", MoreHubCategory.SCAN_TOOLS),
            feature("file-a"), feature("file-b")
        ), MoreHubLanguage.ENGLISH)
        assertEquals(listOf(MoreHubCategory.FILE_TOOLS, MoreHubCategory.SCAN_TOOLS, MoreHubCategory.SETTINGS),
            model.groups.map { it.category })
        assertEquals(listOf("file-a", "file-b"), model.groups.first().features.map { it.id })
        assertEquals("File tools", model.groups.first().title)
    }

    @Test
    fun availableFeaturesRequireAndRetainAHostCallback() {
        val callback: () -> Unit = {}
        val model = MoreHubUiPresentation.present(listOf(
            feature("supported", action = callback), feature("missing-callback", action = null)
        ), MoreHubLanguage.ENGLISH)
        assertEquals(listOf("supported"), model.groups.single().features.map { it.id })
        assertTrue(model.groups.single().features.single().isEnabled)
        assertTrue(model.groups.single().features.single().onAction === callback)
        assertEquals("Available", model.groups.single().features.single().availabilityLabel)
    }

    @Test
    fun unavailableFeaturesNeedAnExplicitReasonAndNeverKeepCallbacks() {
        val model = MoreHubUiPresentation.present(listOf(
            feature("explicit", availability = MoreHubAvailability.UNAVAILABLE,
                action = { error("Unavailable callback must not be retained") },
                reasonEnglish = "Requires an account", reasonArabic = "يتطلب حسابًا"),
            feature("missing-reason", availability = MoreHubAvailability.UNAVAILABLE,
                reasonEnglish = " ", reasonArabic = null)
        ), MoreHubLanguage.ENGLISH)
        val item = model.groups.single().features.single()
        assertEquals("explicit", item.id)
        assertFalse(item.isEnabled)
        assertNull(item.onAction)
        assertEquals("Requires an account", item.unavailableReason)
        assertEquals("Unavailable", item.availabilityLabel)
    }

    @Test
    fun emptyHubHasNoInventedCategoriesOrFeatures() {
        val model = MoreHubUiPresentation.present(emptyList(), MoreHubLanguage.ENGLISH)
        assertTrue(model.groups.isEmpty())
        assertEquals("No additional features are available right now", model.emptyMessage)
    }

    @Test
    fun emptyCategoriesAreOmittedWhenOnlySomeCategoriesHaveHostFeatures() {
        val model = MoreHubUiPresentation.present(listOf(
            feature("backup-only", category = MoreHubCategory.BACKUP)
        ), MoreHubLanguage.ENGLISH)

        assertEquals(listOf(MoreHubCategory.BACKUP), model.groups.map { it.category })
        assertEquals(listOf("backup-only"), model.groups.single().features.map { it.id })
    }

    @Test
    fun duplicateIdsAreRejectedWithoutAffectingUniqueEntries() {
        val model = MoreHubUiPresentation.present(listOf(
            feature("same", category = MoreHubCategory.FILE_TOOLS),
            feature("same", category = MoreHubCategory.SETTINGS),
            feature("unique", category = MoreHubCategory.BACKUP)
        ), MoreHubLanguage.ENGLISH)
        assertEquals(listOf("unique"), model.groups.flatMap { group ->
            group.features.map { it.id }
        })
        assertEquals(listOf(MoreHubCategory.BACKUP), model.groups.map { it.category })
    }

    @Test
    fun arabicLabelsDescriptionsAndUnavailableReasonAreLocalized() {
        val model = MoreHubUiPresentation.present(listOf(
            feature("backup", category = MoreHubCategory.BACKUP,
                availability = MoreHubAvailability.UNAVAILABLE,
                reasonEnglish = "Not configured", reasonArabic = "لم يتم الإعداد")
        ), MoreHubLanguage.ARABIC)
        val item = model.groups.single().features.single()
        assertEquals("النسخ الاحتياطي", model.groups.single().title)
        assertEquals("العنوان backup", item.title)
        assertEquals("وصف backup", item.description)
        assertEquals("غير متاحة", item.availabilityLabel)
        assertEquals("لم يتم الإعداد", item.unavailableReason)
        assertTrue(item.contentDescription.contains("لم يتم الإعداد"))
    }

    @Test
    fun blankIdsTitlesOrDescriptionsAreRejected() {
        val invalid = feature(" ")
        val blankTitle = invalid.copy(id = "blank-title", titleEnglish = " ", titleArabic = " ")
        val blankDescription = invalid.copy(
            id = "blank-description", descriptionEnglish = " ", descriptionArabic = " "
        )
        val model = MoreHubUiPresentation.present(listOf(invalid, blankTitle, blankDescription),
            MoreHubLanguage.ENGLISH)
        assertTrue(model.groups.isEmpty())
    }
    @Test
    fun allEightCategoriesHaveExplicitLocalizedHeadings() {
        val model = MoreHubUiPresentation.present(
            MoreHubCategory.values().map { category -> feature(category.name, category) },
            MoreHubLanguage.ENGLISH
        )
        assertEquals(8, model.groups.size)
        assertEquals(
            listOf("File tools", "Scan tools", "Organization tools", "Backup",
                "Analytics", "Accounts", "Help Center", "Settings"),
            model.groups.map { it.title }
        )
    }

}
