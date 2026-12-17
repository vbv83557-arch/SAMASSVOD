package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterCatalogTest {
    @Test
    fun catalogCoversRequiredHelpCenterTopics() {
        val ids = HelpCenterCatalog.guides.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf(
            "intro", "account", "connect", "browse", "download", "operations",
            "duplicates", "offline", "backup", "restore", "accounts", "rules",
            "connection-issues", "faq", "dashboard", "upload-manage", "scan",
            "movies", "analytics", "compare", "favorites", "settings"
        )))
    }

    @Test
    fun connectionIssuesGuideUsesCorrectArabicPlural() {
        assertEquals(
            "حل مشكلات الاتصال",
            HelpCenterCatalog.guides.first { it.id == "connection-issues" }.titleAr
        )
    }

    @Test
    fun everyGuideHasArabicAndEnglishTitlesPurposesAndNumberedSteps() {
        HelpCenterCatalog.guides.forEach { guide ->
            assertFalse(guide.titleAr.isBlank())
            assertFalse(guide.titleEn.isBlank())
            assertFalse(guide.purposeAr.isBlank())
            assertFalse(guide.purposeEn.isBlank())
            assertTrue(guide.stepsAr.isNotEmpty())
            assertTrue(guide.stepsEn.isNotEmpty())
            assertEquals(guide.stepsAr.size, guide.stepsEn.size)
        }
    }

    @Test
    fun searchFindsArabicAndEnglishContentAcrossGuideFields() {
        assertTrue(HelpCenterCatalog.search("النسخ الاحتياطي").any { it.id == "backup" })
        assertTrue(HelpCenterCatalog.search("download").any { it.id == "download" })
        assertTrue(HelpCenterCatalog.search("expired session").any { it.id == "connection-issues" })
    }

    @Test
    fun emptyAndWhitespaceSearchReturnAllGuidesAndUnknownSearchReturnsNone() {
        assertEquals(HelpCenterCatalog.guides.size, HelpCenterCatalog.search("").size)
        assertEquals(HelpCenterCatalog.guides.size, HelpCenterCatalog.search("   ").size)
        assertTrue(HelpCenterCatalog.search("no-such-topic-123").isEmpty())
    }

    @Test
    fun everyGuideIsFullyBilingualWithPairedWarnings() {
        val ids = HelpCenterCatalog.guides.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        HelpCenterCatalog.guides.forEach { guide ->
            assertFalse(guide.whenAr.isBlank()); assertFalse(guide.whenEn.isBlank())
            assertFalse(guide.exampleAr.isBlank()); assertFalse(guide.exampleEn.isBlank())
            assertEquals(guide.warningAr.isBlank(), guide.warningEn.isBlank())
            assertTrue(guide.titleAr.any { it in '\u0600'..'\u06FF' })
            assertTrue(guide.titleEn.any { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }

    @Test
    fun relatedGuidesAndIconsResolveForEveryGuide() {
        HelpCenterCatalog.guides.forEach { guide ->
            assertTrue(HelpCenterCatalog.related(guide).isNotEmpty())
            assertFalse(HelpCenterCatalog.icon(guide).isBlank())
        }
    }

    @Test
    fun searchFindsNewCoverageTopicsInBothLanguages() {
        assertTrue(HelpCenterCatalog.search("الأفلام").any { it.id == "movies" })
        assertTrue(HelpCenterCatalog.search("settings").any { it.id == "settings" })
        assertTrue(HelpCenterCatalog.search("مقارنة").any { it.id == "compare" })
        assertTrue(HelpCenterCatalog.search("favorites").any { it.id == "favorites" })
    }

    @Test
    fun moviesGuideNamesMoviesAndSeriesAsSeparateSections() {
        val movies = HelpCenterCatalog.guides.first { it.id == "movies" }
        assertTrue(movies.stepsEn.contains("Open the Movies section or the Series section and search by name."))
        assertTrue(movies.stepsAr.contains("افتح قسم الأفلام أو قسم المسلسلات وابحث بالاسم."))
        assertFalse(HelpCenterCatalog.guides.any { guide ->
            guide.stepsEn.any { it.contains("Movies & Series") }
        })
    }

    @Test
    fun faqGuideCoversCommonQuestionsInBothLanguages() {
        val faq = HelpCenterCatalog.guides.single { it.id == "faq" }
        assertTrue(faq.stepsAr.size >= 12)
        assertEquals(faq.stepsAr.size, faq.stepsEn.size)
        assertTrue(HelpCenterCatalog.search("HTTPS").any { it.id == "faq" })
        assertTrue(HelpCenterCatalog.search("401").any { it.id == "faq" })
        assertTrue(HelpCenterCatalog.search("المكررة").any { it.id == "faq" })
        assertFalse(faq.warningAr.isBlank())
        assertFalse(faq.warningEn.isBlank())
    }

    @Test
    fun settingsGuideUsesOnScreenSettingLabels() {
        val guide = HelpCenterCatalog.guides.single { it.id == "settings" }
        val arabic = (listOf(guide.purposeAr) + guide.stepsAr).joinToString(" ")
        val english = (listOf(guide.purposeEn) + guide.stepsEn).joinToString(" ")
        assertTrue(arabic.contains("عناصر الصفحة"))
        assertTrue(arabic.contains("تقليل الحركات"))
        assertFalse(arabic.contains("حجم الصفحة"))
        assertFalse(arabic.contains("تقليل الحركة"))
        assertTrue(english.contains("items per page"))
        assertTrue(english.contains("appearance"))
        assertFalse(english.contains("page size"))
        assertFalse(english.contains("reduced motion"))
    }

    @Test
    fun favoritesGuideUsesUnifiedFavoritesAndRecentFilesTitles() {
        val guide = HelpCenterCatalog.guides.single { it.id == "favorites" }
        assertEquals("المفضلة وآخر الملفات", guide.titleAr)
        assertEquals("Favorites and recent files", guide.titleEn)
        assertTrue(guide.stepsAr.none { it.contains("سجل الحديث") })
    }

    @Test
    fun backupGuidesUseOnScreenLabelsAndStateEncryptionAndSafetyFacts() {
        val backup = HelpCenterCatalog.guides.single { it.id == "backup" }
        assertTrue(backup.stepsAr.any { it.contains("إنشاء نسخة مشفرة بكلمة مرور") })
        assertTrue(backup.stepsEn.any { it.contains("Create password-encrypted backup") })
        assertFalse(backup.stepsAr.any { it.contains("إنشاء نسخة كاملة") })
        assertFalse(backup.stepsEn.any { it.contains("Create Full Backup") })
        assertTrue(backup.warningAr.contains("غير مشفر"))
        assertTrue(backup.warningEn.contains("not encrypted"))
        val restore = HelpCenterCatalog.guides.single { it.id == "restore" }
        assertTrue(restore.stepsAr.any { it.contains("استعادة انتقائية") })
        assertTrue(restore.stepsEn.any { it.contains("Select data") })
        assertTrue(restore.stepsAr.any { it.contains("نسخة أمان تلقائيًا") })
        assertTrue(restore.warningAr.contains("رموز الدخول"))
    }

    @Test
    fun rulesGuideNamesSizeAndDateConditionsAndMoveWarning() {
        val guide = HelpCenterCatalog.guides.single { it.id == "rules" }
        assertEquals("Automation rules", guide.titleEn)
        assertTrue(guide.stepsAr.any { it.contains("الحجم") && it.contains("تاريخ التعديل") })
        assertTrue(guide.stepsEn.any { it.contains("size") && it.contains("modified date") })
        assertTrue(guide.warningAr.contains("النقل"))
        assertTrue(guide.warningEn.contains("Move"))
    }

    @Test
    fun accountGuidesUseActualScreenAndButtonLabels() {
        val account = HelpCenterCatalog.guides.single { it.id == "account" }
        val accounts = HelpCenterCatalog.guides.single { it.id == "accounts" }
        assertTrue(account.stepsAr.first().contains("حسابات OpenList"))
        assertTrue(account.stepsAr.any { it.contains("حفظ واتصال") })
        assertTrue(account.stepsEn.any { it.contains("Save and connect") })
        assertTrue(accounts.stepsAr.none { it.contains("خيارات الحساب") })
        assertTrue(HelpCenterCatalog.guides.none { guide ->
            guide.stepsAr.any { it.contains("الحسابات والمصادر") } ||
                guide.stepsEn.any { it.contains("Accounts & Sources") }
        })
    }

    @Test
    fun scanAndMoviesGuidesMatchImplementedSectionsAndModes() {
        val scan = HelpCenterCatalog.guides.single { it.id == "scan" }
        val scanAr = scan.stepsAr.joinToString(" ") + " " + scan.exampleAr
        val scanEn = scan.stepsEn.joinToString(" ") + " " + scan.exampleEn
        assertTrue(scanAr.contains("تحديثي"))
        assertTrue(scanAr.contains("لا توفر التغييرات فقط"))
        assertFalse(scanAr.contains("تزايدي"))
        assertTrue(scanEn.contains("update re-reads the whole library"))
        assertFalse(scanEn.contains("incremental"))

        val movies = HelpCenterCatalog.guides.single { it.id == "movies" }
        assertTrue(movies.stepsAr.any { it.contains("قسم الأفلام أو قسم المسلسلات") })
        assertTrue(movies.stepsEn.any { it.contains("Movies section or the Series section") })
    }

    @Test
    fun searchMatchesWordsInAnyOrderAcrossFields() {
        assertTrue(HelpCenterCatalog.search("احتياطي نسخ").any { it.id == "backup" })
        assertTrue(HelpCenterCatalog.search("restore backup").any { it.id == "restore" })
        assertTrue(HelpCenterCatalog.search("نسخ موضوع-غير-موجود").isEmpty())
    }

    @Test
    fun searchFoldsArabicSpellingVariantsAndDiacritics() {
        assertTrue(HelpCenterCatalog.search("المفضله").any { it.id == "favorites" })
        assertTrue(HelpCenterCatalog.search("اعدادات").any { it.id == "settings" })
        assertTrue(HelpCenterCatalog.search("النسخ الاحتياطى").any { it.id == "backup" })
        assertTrue(HelpCenterCatalog.search("النَّسخ").any { it.id == "backup" })
        assertEquals("الاعدادات", HelpCenterCatalog.normalizeForSearch("الإعدادات"))
    }

    @Test
    fun guidesReviewMatchesImplementedLabelsSummaryAndConflictBehavior() {
        val byId = HelpCenterCatalog.guides.associateBy { it.id }
        val browse = byId.getValue("browse")
        assertTrue(browse.stepsAr.any { it.contains("عناصر الصفحة") && it.contains("الإعدادات") })
        assertTrue(browse.stepsEn.any { it.contains("Items per page") && it.contains("Settings") })
        assertFalse(browse.searchableText().contains("حجم الصفحة"))
        assertFalse(browse.searchableText().contains("page size", ignoreCase = true))

        val operations = byId.getValue("operations")
        assertTrue(operations.stepsAr.first().contains("قسم العمليات"))
        assertTrue(operations.stepsEn.first().contains("Operations"))
        assertTrue(operations.exampleAr.contains("مرشح «النشطة»"))
        assertTrue(operations.exampleEn.contains("Active filter"))
        assertFalse(operations.searchableText().contains("المتوقفة في ملخص"))
        assertFalse(operations.searchableText().contains("paused tasks appear in the operations summary"))

        val upload = byId.getValue("upload-manage")
        assertTrue(upload.stepsAr.any { it.contains("لن يُستبدل") && it.contains("تُتخطى") })
        assertTrue(upload.stepsEn.any { it.contains("not overwritten") && it.contains("skipped") })
        assertFalse(upload.searchableText().contains("اختر الاستبدال"))
        assertFalse(upload.searchableText().contains("choose replace", ignoreCase = true))
    }

    @Test
    fun helpReviewGuidesMatchImplementedLabelsAndSteps() {
        val byId = HelpCenterCatalog.guides.associateBy { it.id }
        val compare = byId.getValue("compare")
        assertTrue(compare.stepsAr.any { it.contains("مفاتيح الاختيار") && it.contains("حسابين على الأقل") })
        assertTrue(compare.stepsAr.any { it.contains("مقارنة الفهارس") })
        assertTrue(compare.stepsEn.any { it.contains("checkboxes") && it.contains("Compare indexes") })
        val dashboard = byId.getValue("dashboard")
        assertTrue(dashboard.exampleAr.contains("غير متصل"))
        assertTrue(dashboard.exampleAr.contains("بعض بيانات اللوحة غير متاحة"))
        assertFalse(dashboard.exampleAr.contains("Partial"))
        assertFalse(dashboard.exampleEn.contains("Partial"))
        val issues = byId.getValue("connection-issues")
        assertTrue(issues.stepsAr.any { it.contains("النشاط والتشخيص") })
        assertTrue(issues.stepsEn.any { it.contains("Activity & diagnostics") })
    }

    @Test
    fun connectionIssuesGuideMatchesCurrentErrorKinds() {
        val guide = HelpCenterCatalog.guides.single { it.id == "connection-issues" }
        val text = guide.searchableText()
        // NOT_FOUND / ALREADY_EXISTS next steps, in both languages.
        assertTrue(text.contains("حدّث القائمة"))
        assertTrue(text.contains("refresh the listing", ignoreCase = true))
        assertTrue(text.contains("اسمًا آخر"))
        assertTrue(text.contains("choose another name", ignoreCase = true))
        // Permission-denied is an authentication/permission message, not only a bad token.
        assertTrue(text.contains("صلاحية تنفيذ الإجراء"))
        assertTrue(text.contains("permission to perform the action"))
        // Dropped connections and TLS failures surface as OpenList unreachable.
        assertTrue(text.contains("شهادة SSL/TLS"))
        assertTrue(text.contains("SSL/TLS certificate"))
        assertTrue(text.contains("404"))
        assertTrue(text.contains("409"))
    }

    @Test
    fun dashboardGuideAndFaqUseActualDashboardStateLabels() {
        val dashboard = HelpCenterCatalog.guides.single { it.id == "dashboard" }
        val faq = HelpCenterCatalog.guides.single { it.id == "faq" }
        listOf("متصل", "جارٍ الاتصال", "غير متصل", "انتهت الجلسة", "تعذر الاتصال",
            "الحساب النشط", "لا يوجد حساب نشط", "الفهرس محدث", "الفهرس قديم",
            "فشلت آخر فهرسة", "تحديث ↻").forEach { label ->
            assertTrue(label, dashboard.stepsAr.joinToString(" ").contains(label))
        }
        listOf("CONNECTED", "CONNECTING", "OFFLINE", "SESSION EXPIRED",
            "CONNECTION ERROR", "Active account", "No active account",
            "Index up to date", "Index is stale", "Last indexing failed",
            "Refresh ↻").forEach { label ->
            assertTrue(label, dashboard.stepsEn.joinToString(" ").contains(label))
        }
        assertTrue(dashboard.stepsAr.joinToString(" ").contains("معطّل أثناء «جارٍ الاتصال»"))
        assertTrue(dashboard.stepsEn.joinToString(" ").contains("disabled while CONNECTING"))
        assertFalse(dashboard.purposeAr.contains("التنزيلات"))
        assertFalse(dashboard.purposeEn.contains("downloads"))
        assertTrue(faq.stepsAr.joinToString(" ").contains("«انتهت الجلسة» أو «تعذر الاتصال»"))
        assertTrue(faq.stepsEn.joinToString(" ").contains("SESSION EXPIRED or CONNECTION ERROR"))
    }

    @Test
    fun guidesUseExactEnglishSectionTitlesFromTr() {
        val english = HelpCenterCatalog.guides.joinToString(" ") { it.searchableText() }
        listOf("File manager", "Offline index", "Scan & backup", "Operations center")
            .forEach { assertTrue(english.contains(it)) }
        listOf("File Manager", "Offline Index", "Scan & Backup", "Operations Center")
            .forEach { assertFalse(english.contains(it)) }
    }

    @Test
    fun catalogHasAnExplicitUpdateVersion() {
        assertTrue(HelpCenterCatalog.VERSION.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        // Must be a real calendar date, not just date-shaped (e.g. 2026-99-99),
        // so merge-conflict resolution can safely keep the latest value.
        val parsed = java.time.LocalDate.parse(HelpCenterCatalog.VERSION)
        assertEquals(HelpCenterCatalog.VERSION, parsed.toString())
    }

    @Test
    fun arabicGuideTextsPlaceFathatanBeforeTheAlif() {
        // House style (as in Tr.kt): tanween sits on the letter before the
        // alif, e.g. "مجلدًا" — never after it ("مجلداً").
        HelpCenterCatalog.guides.forEach { guide ->
            val arabic = listOf(
                guide.titleAr, guide.purposeAr, guide.whenAr,
                guide.stepsAr.joinToString(" "), guide.exampleAr, guide.warningAr
            ).joinToString(" ")
            assertFalse(guide.id, arabic.contains("اً"))
        }
    }

    @Test
    fun guidesUseTheActualSectionAndFeatureTerms() {
        val all = HelpCenterCatalog.guides.joinToString(" ") { it.searchableText() }
        // Section title on screen and in Tr is «حسابات OpenList» /
        // "OpenList accounts"; the old lists-and-sources name is retired.
        assertFalse(all.contains("الحسابات والمصادر"))
        assertFalse(all.contains("Accounts & Sources"))
        assertFalse(all.contains("القوائم والمصادر"))
        assertFalse(all.contains("Lists & sources"))
        assertTrue(all.contains("حسابات OpenList"))
        assertTrue(all.contains("OpenList accounts"))
        // Automation rules and Appearance are the Tr terms; operations, not tasks.
        assertFalse(all.contains("Organization rules"))
        assertTrue(all.contains("Automation rules"))
        assertFalse(all.contains("language and theme"))
        assertFalse(all.contains("المهمة الفاشلة"))
        assertFalse(all.contains("failed task"))
    }

    @Test
    fun operationsGuideDescribesCancelConfirmationDialog() {
        val guide = HelpCenterCatalog.guides.single { it.id == "operations" }
        val stepsAr = guide.stepsAr.joinToString(" ")
        val stepsEn = guide.stepsEn.joinToString(" ")
        assertTrue(stepsAr.contains("حوار تأكيد"))
        assertTrue(stepsAr.contains("إلغاء العملية"))
        assertTrue(stepsAr.contains("الاحتفاظ بالعملية"))
        assertTrue(stepsEn.contains("confirmation dialog"))
        assertTrue(stepsEn.contains("Cancel operation"))
        assertTrue(stepsEn.contains("Keep operation"))
        assertTrue(guide.warningAr.contains("لن تكتمل العناصر المتبقية"))
        assertTrue(guide.warningAr.contains("قد لا تكون إعادة المحاولة متاحة"))
        assertTrue(guide.warningEn.contains("remaining items will not finish"))
        assertTrue(guide.warningEn.contains("retry may not be available"))
        assertTrue(HelpCenterCatalog.search("الاحتفاظ بالعملية").any { it.id == "operations" })
        assertTrue(HelpCenterCatalog.search("Keep operation").any { it.id == "operations" })
    }
}
