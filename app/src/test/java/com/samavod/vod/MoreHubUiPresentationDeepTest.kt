package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deep characterization of [MoreHubUiPresentation] (item 15, gap 59),
 * updated for the gap-59 fix task:
 *  - duplicate detection trims ids and ignores case, and the card id is
 *    the trimmed id;
 *  - title, description and unavailable-reason fall back to the other
 *    language when the current-language text is blank;
 *  - the accessible description never doubles a period a part already
 *    ends with and folds embedded line breaks to a single space.
 */
class MoreHubUiPresentationDeepTest {

    private fun feature(
        id: String,
        category: MoreHubCategory = MoreHubCategory.FILE_TOOLS,
        titleEnglish: String = "Title $id",
        titleArabic: String = "العنوان $id",
        descriptionEnglish: String = "Description $id",
        descriptionArabic: String = "وصف $id",
        availability: MoreHubAvailability = MoreHubAvailability.AVAILABLE,
        reasonEnglish: String? = null,
        reasonArabic: String? = null,
        action: (() -> Unit)? = {}
    ) = MoreHubFeatureInput(
        id, category, titleEnglish, titleArabic,
        descriptionEnglish, descriptionArabic,
        availability, reasonEnglish, reasonArabic, action
    )

    private fun ids(model: MoreHubUiModel): List<String> =
        model.groups.flatMap { group -> group.features.map { it.id } }

    @Test
    fun duplicateDetectionTrimsAndIgnoresCase() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("tool"), feature("Tool"), feature(" tool"), feature("tool "),
                feature("kept")
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(listOf("kept"), ids(model))
    }

    @Test
    fun paddedIdIsTrimmedOnTheCardKeepingItsCase() {
        val model = MoreHubUiPresentation.present(
            listOf(feature("  Padded-Id  ")), MoreHubLanguage.ENGLISH
        )
        assertEquals("Padded-Id", model.groups.single().features.single().id)
    }

    @Test
    fun triplicateIdsAreAllRejectedEvenAcrossCategories() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("same", MoreHubCategory.FILE_TOOLS),
                feature("same", MoreHubCategory.BACKUP),
                feature("same", MoreHubCategory.SETTINGS),
                feature("kept", MoreHubCategory.HELP)
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(listOf("kept"), ids(model))
    }

    @Test
    fun duplicatePairIsRejectedEvenWhenOneCopyWouldFailValidationAnyway() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("same"),
                feature("same", action = null),
                feature("kept")
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(listOf("kept"), ids(model))
    }

    @Test
    fun availableFeatureDropsAnySuppliedReasonEverywhere() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(
                    "ready",
                    reasonEnglish = "Stale reason",
                    reasonArabic = "سبب قديم"
                )
            ),
            MoreHubLanguage.ENGLISH
        )
        val card = model.groups.single().features.single()
        assertNull(card.unavailableReason)
        assertEquals("Title ready. Description ready. Available", card.contentDescription)
        assertFalse(card.contentDescription.contains("Stale"))
    }

    @Test
    fun unavailableReasonFallsBackAcrossLanguages() {
        val englishOnly = feature(
            "english-reason",
            availability = MoreHubAvailability.UNAVAILABLE,
            reasonEnglish = "Needs setup",
            reasonArabic = null
        )
        val arabicOnly = feature(
            "arabic-reason",
            availability = MoreHubAvailability.UNAVAILABLE,
            reasonEnglish = "  ",
            reasonArabic = "يحتاج إعدادًا"
        )
        val english = MoreHubUiPresentation.present(
            listOf(englishOnly, arabicOnly), MoreHubLanguage.ENGLISH
        )
        assertEquals(listOf("english-reason", "arabic-reason"), ids(english))
        assertEquals(
            listOf("Needs setup", "يحتاج إعدادًا"),
            english.groups.single().features.map { it.unavailableReason }
        )
        val arabic = MoreHubUiPresentation.present(
            listOf(englishOnly, arabicOnly), MoreHubLanguage.ARABIC
        )
        assertEquals(listOf("english-reason", "arabic-reason"), ids(arabic))
        assertEquals(
            listOf("Needs setup", "يحتاج إعدادًا"),
            arabic.groups.single().features.map { it.unavailableReason }
        )
    }

    @Test
    fun blankLocalizedTitleOrDescriptionFallsBackAcrossLanguages() {
        val arabicTitleBlank = feature("a", titleArabic = "   ")
        val arabicDescriptionBlank = feature("b", descriptionArabic = "")
        val englishTitleBlank = feature("c", titleEnglish = "\t\n")
        val complete = feature("d")
        val all = listOf(arabicTitleBlank, arabicDescriptionBlank, englishTitleBlank, complete)
        val english = MoreHubUiPresentation.present(all, MoreHubLanguage.ENGLISH)
        assertEquals(listOf("a", "b", "c", "d"), ids(english))
        assertEquals(
            "العنوان c",
            english.groups.single().features.single { it.id == "c" }.title
        )
        val arabic = MoreHubUiPresentation.present(all, MoreHubLanguage.ARABIC)
        assertEquals(listOf("a", "b", "c", "d"), ids(arabic))
        assertEquals(
            "Title a",
            arabic.groups.single().features.single { it.id == "a" }.title
        )
        assertEquals(
            "Description b",
            arabic.groups.single().features.single { it.id == "b" }.description
        )
    }

    @Test
    fun titleOrDescriptionBlankInBothLanguagesStillRejects() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("no-title", titleEnglish = " ", titleArabic = ""),
                feature("no-description", descriptionEnglish = "", descriptionArabic = "  "),
                feature("kept")
            ),
            MoreHubLanguage.ARABIC
        )
        assertEquals(listOf("kept"), ids(model))
    }

    @Test
    fun localizedTextsAndReasonAreTrimmedAtTheEdgesOnly() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(
                    "trim",
                    titleEnglish = "  Two  Words  ",
                    descriptionEnglish = "\nLine one\nLine two\n",
                    availability = MoreHubAvailability.UNAVAILABLE,
                    reasonEnglish = "  Not  yet  "
                )
            ),
            MoreHubLanguage.ENGLISH
        )
        val card = model.groups.single().features.single()
        assertEquals("Two  Words", card.title)
        assertEquals("Line one\nLine two", card.description)
        assertEquals("Not  yet", card.unavailableReason)
    }

    @Test
    fun contentDescriptionNeverDoublesPeriodAndFoldsLineBreaks() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(
                    "join",
                    titleEnglish = "Ends here.",
                    descriptionEnglish = "First\nSecond",
                    availability = MoreHubAvailability.UNAVAILABLE,
                    reasonEnglish = "Because."
                )
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(
            "Ends here. First Second. Unavailable. Because.",
            model.groups.single().features.single().contentDescription
        )
    }

    @Test
    fun arabicContentDescriptionAndEmptyMessageAreExact() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(
                    "ar",
                    availability = MoreHubAvailability.UNAVAILABLE,
                    reasonArabic = "غير مهيأ"
                )
            ),
            MoreHubLanguage.ARABIC
        )
        val card = model.groups.single().features.single()
        assertEquals("العنوان ar. وصف ar. غير متاحة. غير مهيأ", card.contentDescription)
        assertEquals("لا توجد وظائف إضافية متاحة حاليًا", model.emptyMessage)
        val empty = MoreHubUiPresentation.present(emptyList(), MoreHubLanguage.ARABIC)
        assertTrue(empty.groups.isEmpty())
        assertEquals("لا توجد وظائف إضافية متاحة حاليًا", empty.emptyMessage)
    }

    @Test
    fun emptyMessageIsPopulatedEvenWhenGroupsExist() {
        val english = MoreHubUiPresentation.present(
            listOf(feature("x")), MoreHubLanguage.ENGLISH
        )
        assertEquals("No additional features are available right now", english.emptyMessage)
        assertEquals(1, english.groups.size)
    }

    @Test
    fun allEightArabicCategoryTitlesInOrderFromReversedInput() {
        val reversed = MoreHubCategory.values().reversed()
            .map { category -> feature(category.name, category) }
        val model = MoreHubUiPresentation.present(reversed, MoreHubLanguage.ARABIC)
        assertEquals(
            listOf(
                MoreHubCategory.FILE_TOOLS, MoreHubCategory.SCAN_TOOLS,
                MoreHubCategory.ORGANIZATION, MoreHubCategory.BACKUP,
                MoreHubCategory.ANALYTICS, MoreHubCategory.ACCOUNTS,
                MoreHubCategory.HELP, MoreHubCategory.SETTINGS
            ),
            model.groups.map { it.category }
        )
        assertEquals(
            listOf(
                "أدوات الملفات", "أدوات الفحص", "أدوات التنظيم", "النسخ الاحتياطي",
                "التحليلات", "الحسابات", "مركز التعليمات", "الإعدادات"
            ),
            model.groups.map { it.title }
        )
        assertTrue(model.groups.all { it.features.single().availabilityLabel == "متاحة" })
    }

    @Test
    fun hostOrderInsideACategoryIsStableWithInterleavedCategories() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("file-1"),
                feature("backup-1", MoreHubCategory.BACKUP),
                feature("file-2"),
                feature("backup-2", MoreHubCategory.BACKUP),
                feature("file-3")
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(
            listOf("file-1", "file-2", "file-3"),
            model.groups.first().features.map { it.id }
        )
        assertEquals(
            listOf("backup-1", "backup-2"),
            model.groups.last().features.map { it.id }
        )
    }

    @Test
    fun nonBreakingSpaceOnlyIdTitleOrReasonCountsAsBlank() {
        val nbsp = "\u00A0"
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(nbsp),
                feature("nbsp-title", titleEnglish = nbsp),
                feature(
                    "nbsp-reason",
                    availability = MoreHubAvailability.UNAVAILABLE,
                    reasonEnglish = nbsp
                ),
                feature("kept", titleEnglish = nbsp + "Kept" + nbsp)
            ),
            MoreHubLanguage.ENGLISH
        )
        // The NBSP-only English title falls back to the Arabic title; the
        // NBSP-only reason has no Arabic fallback, so that card is dropped.
        assertEquals(listOf("nbsp-title", "kept"), ids(model))
        val cards = model.groups.single().features
        assertEquals("العنوان nbsp-title", cards[0].title)
        assertEquals("Kept", cards[1].title)
    }

    @Test
    fun unavailableWithoutCallbackIsKeptAndAvailableKeepsExactCallback() {
        val callback: () -> Unit = {}
        val model = MoreHubUiPresentation.present(
            listOf(
                feature("off", availability = MoreHubAvailability.UNAVAILABLE,
                    reasonEnglish = "Later", action = null),
                feature("on", action = callback)
            ),
            MoreHubLanguage.ENGLISH
        )
        val cards = model.groups.single().features
        assertFalse(cards[0].isEnabled)
        assertNull(cards[0].onAction)
        assertTrue(cards[1].isEnabled)
        assertTrue(cards[1].onAction === callback)
    }

    @Test
    fun contentDescriptionFoldsCrLfRunsAndPeriodEndedDescription() {
        val model = MoreHubUiPresentation.present(
            listOf(
                feature(
                    "fold",
                    titleEnglish = "Title",
                    descriptionEnglish = "First line.\r\n\r\n  Second line"
                )
            ),
            MoreHubLanguage.ENGLISH
        )
        assertEquals(
            "Title. First line. Second line. Available",
            model.groups.single().features.single().contentDescription
        )
    }
}
