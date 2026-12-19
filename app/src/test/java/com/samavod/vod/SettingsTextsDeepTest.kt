package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTextsDeepTest {

    @Test fun everyDateFormatLabelIsExactInBothLanguages() {
        assertEquals("النظام", SettingsTexts.dateFormatLabel(true, DateFormatPreference.SYSTEM))
        assertEquals("System", SettingsTexts.dateFormatLabel(false, DateFormatPreference.SYSTEM))
        assertEquals("رقمي (2026-12-16)", SettingsTexts.dateFormatLabel(true, DateFormatPreference.ISO))
        assertEquals("Numeric (2026-12-16)", SettingsTexts.dateFormatLabel(false, DateFormatPreference.ISO))
        assertEquals("نسبي (قبل ساعة)", SettingsTexts.dateFormatLabel(true, DateFormatPreference.RELATIVE))
        assertEquals("Relative (an hour ago)", SettingsTexts.dateFormatLabel(false, DateFormatPreference.RELATIVE))
        assertEquals("تنسيق التاريخ", SettingsTexts.dateFormatTitle(true))
        assertEquals("Date format", SettingsTexts.dateFormatTitle(false))
        assertEquals(
            "يطبق على تواريخ التعديل والنشاط داخل التطبيق.",
            SettingsTexts.dateFormatDescription(true)
        )
        assertEquals(
            "Applies to modified and activity dates in the app.",
            SettingsTexts.dateFormatDescription(false)
        )
    }

    @Test fun foldersFirstWordingIsExact() {
        assertEquals("إظهار المجلدات قبل الملفات", SettingsTexts.foldersFirst(true))
        assertEquals("Show folders before files", SettingsTexts.foldersFirst(false))
        assertEquals(
            "عند الترتيب بالاسم أو التاريخ أو الحجم تبقى المجلدات في الأعلى.",
            SettingsTexts.foldersFirstDescription(true)
        )
        assertEquals(
            "Folders stay on top when sorting by name, date or size.",
            SettingsTexts.foldersFirstDescription(false)
        )
    }

    @Test fun cacheCardWordingIsExactInBothLanguages() {
        assertEquals("استخدام ذاكرة التخزين المؤقت", SettingsTexts.cacheEnabled(true))
        assertEquals("Use cache", SettingsTexts.cacheEnabled(false))
        assertEquals(
            "تُحفظ ردود الخادم مؤقتًا لتسريع التصفح. إيقافها لا يمسح المحفوظ الحالي.",
            SettingsTexts.cacheEnabledDescription(true)
        )
        assertEquals(
            "Server responses are cached briefly to speed up browsing. Turning this off does not clear what is already cached.",
            SettingsTexts.cacheEnabledDescription(false)
        )
        assertEquals("مدة الاحتفاظ بالذاكرة المؤقتة", SettingsTexts.cacheLifetimeTitle(true))
        assertEquals("Cache lifetime", SettingsTexts.cacheLifetimeTitle(false))
        assertEquals("مسح ذاكرة التخزين المؤقت", SettingsTexts.clearCacheButton(true))
        assertEquals("Clear cache", SettingsTexts.clearCacheButton(false))
        assertEquals(
            "مسح ذاكرة التخزين المؤقت (الردود المحفوظة مؤقتًا) فقط؟",
            SettingsTexts.clearCacheConfirm(true)
        )
        assertEquals("Clear cached responses only?", SettingsTexts.clearCacheConfirm(false))
        assertEquals("تم مسح ذاكرة التخزين المؤقت فقط.", SettingsTexts.cacheCleared(true))
        assertEquals("Cache cleared only.", SettingsTexts.cacheCleared(false))
        assertEquals(
            "تعذّر تأكيد مسح ذاكرة التخزين المؤقت؛ قد تعود البيانات بعد إعادة تشغيل التطبيق. أعد المحاولة.",
            SettingsTexts.cacheClearFailed(true)
        )
        assertEquals(
            "Cache clear could not be confirmed; cached data may reappear after restarting the app. Try again.",
            SettingsTexts.cacheClearFailed(false)
        )
        assertEquals(
            "مسح ذاكرة التخزين المؤقت يزيل الردود المحفوظة مؤقتًا فقط، ولا يحذف الملفات أو الفهارس أو الحسابات أو النسخ الاحتياطية.",
            SettingsTexts.clearCacheDescription(true)
        )
        assertEquals(
            "Clearing cache removes cached responses only; files, indexes, accounts and backups are kept.",
            SettingsTexts.clearCacheDescription(false)
        )
    }

    @Test fun cacheLifetimePresetsAreExactAndOrdered() {
        assertEquals(listOf(2, 15, 60, 360, 1440), SettingsTexts.cacheLifetimeOptionsMinutes)
    }

    @Test fun arabicCacheLifetimeCoversEveryPluralBand() {
        val cases = mapOf(
            1 to "دقيقة واحدة", 2 to "دقيقتان", 3 to "3 دقائق", 10 to "10 دقائق",
            11 to "11 دقيقة", 59 to "59 دقيقة", 60 to "ساعة", 120 to "ساعتان",
            180 to "3 ساعات", 600 to "10 ساعات", 660 to "11 ساعة", 1440 to "24 ساعة"
        )
        for ((minutes, expected) in cases) {
            assertEquals("$minutes", expected, SettingsTexts.cacheLifetimeLabel(true, minutes))
        }
    }

    @Test fun englishCacheLifetimeCoversSingularAndPlural() {
        val cases = mapOf(
            1 to "1 minute", 2 to "2 minutes", 59 to "59 minutes",
            60 to "1 hour", 120 to "2 hours", 1440 to "24 hours"
        )
        for ((minutes, expected) in cases) {
            assertEquals("$minutes", expected, SettingsTexts.cacheLifetimeLabel(false, minutes))
        }
    }

    @Test fun nonHourCacheLifetimeFallsBackToMinutesInBothLanguages() {
        // Documented as-is: 61/90/119 minutes are never shown as hours+minutes.
        for (minutes in listOf(61, 90, 119, 121, 1439)) {
            assertEquals("$minutes minutes", SettingsTexts.cacheLifetimeLabel(false, minutes))
            assertEquals("$minutes دقيقة", SettingsTexts.cacheLifetimeLabel(true, minutes))
        }
    }

    @Test fun cacheLifetimeClampsOutsidePolicyBounds() {
        assertEquals("دقيقة واحدة", SettingsTexts.cacheLifetimeLabel(true, 0))
        assertEquals("دقيقة واحدة", SettingsTexts.cacheLifetimeLabel(true, -500))
        assertEquals("1 minute", SettingsTexts.cacheLifetimeLabel(false, Int.MIN_VALUE))
        assertEquals("24 ساعة", SettingsTexts.cacheLifetimeLabel(true, 1441))
        assertEquals("24 hours", SettingsTexts.cacheLifetimeLabel(false, Int.MAX_VALUE))
    }

    @Test fun cacheSizeInterpolatesReadableSizeVerbatim() {
        assertEquals("حجم ذاكرة التخزين المؤقت التقريبي: 1 MB", SettingsTexts.cacheSize(true, "1 MB"))
        assertEquals("Approx. cache size: 1 MB", SettingsTexts.cacheSize(false, "1 MB"))
        // No trimming or fallback: blank and padded values pass through.
        assertEquals("Approx. cache size: ", SettingsTexts.cacheSize(false, ""))
        assertEquals("حجم ذاكرة التخزين المؤقت التقريبي:   2 MB  ", SettingsTexts.cacheSize(true, "  2 MB  "))
    }

    @Test fun downloadNetworkWordingIsExact() {
        assertEquals("شبكة التنزيل", SettingsTexts.downloadNetworkTitle(true))
        assertEquals("Download network", SettingsTexts.downloadNetworkTitle(false))
        assertEquals("أي شبكة", SettingsTexts.downloadNetworkLabel(true, DownloadNetworkPolicy.ANY))
        assertEquals("Any network", SettingsTexts.downloadNetworkLabel(false, DownloadNetworkPolicy.ANY))
        assertEquals(
            "Wi-Fi والشبكات غير المحدودة فقط",
            SettingsTexts.downloadNetworkLabel(true, DownloadNetworkPolicy.UNMETERED_ONLY)
        )
        assertEquals(
            "Wi-Fi & unmetered only",
            SettingsTexts.downloadNetworkLabel(false, DownloadNetworkPolicy.UNMETERED_ONLY)
        )
        assertEquals(
            "عند اختيار الشبكات غير المحدودة لا يبدأ تنزيل أو معاينة ملف أو نقل بين الحسابات على اتصال محدود؛ أعد المحاولة عند اتصال غير محدود.",
            SettingsTexts.downloadNetworkDescription(true)
        )
        assertEquals(
            "With unmetered only, a download, file preview or cross-account transfer does not start on a metered connection; retry it on an unmetered one.",
            SettingsTexts.downloadNetworkDescription(false)
        )
    }

    @Test fun downloadBlockedMessageNamesTheSettingInBothLanguages() {
        assertEquals(
            "التنزيل متوقف: الاتصال الحالي محدود وإعداد شبكة التنزيل على «Wi-Fi والشبكات غير المحدودة فقط». اتصل بشبكة غير محدودة ثم أعد المحاولة.",
            SettingsTexts.downloadBlockedMetered(true)
        )
        assertEquals(
            "Download blocked: this connection is metered and the download network setting is Wi-Fi & unmetered only. Connect to an unmetered network and retry.",
            SettingsTexts.downloadBlockedMetered(false)
        )
    }

    @Test fun notificationWordingIsExact() {
        assertEquals("إشعارات التقدم أثناء التشغيل", SettingsTexts.notificationProgress(true))
        assertEquals("Progress notifications while running", SettingsTexts.notificationProgress(false))
        assertEquals("إشعار عند الاكتمال أو الإلغاء", SettingsTexts.notificationCompletion(true))
        assertEquals("Notify on completion or cancellation", SettingsTexts.notificationCompletion(false))
        assertEquals("إشعار عند الفشل", SettingsTexts.notificationFailure(true))
        assertEquals("Notify on failure", SettingsTexts.notificationFailure(false))
        assertEquals(
            "فعّل إشعارات العمليات أولًا لضبط هذه الخيارات.",
            SettingsTexts.notificationsMasterOffHint(true)
        )
        assertEquals(
            "Enable operation notifications first to adjust these options.",
            SettingsTexts.notificationsMasterOffHint(false)
        )
    }

    @Test fun privacyWordingIsExact() {
        assertEquals("حفظ سجل آخر الملفات", SettingsTexts.recentHistory(true))
        assertEquals("Keep recent-files history", SettingsTexts.recentHistory(false))
        assertEquals(
            "عند الإيقاف لا تُسجَّل الملفات والمسارات المفتوحة حديثًا، ويبقى السجل الحالي حتى تمسحه بنفسك.",
            SettingsTexts.recentHistoryDescription(true)
        )
        assertEquals(
            "When off, newly opened files and locations are not recorded; existing history stays until you clear it.",
            SettingsTexts.recentHistoryDescription(false)
        )
        assertEquals("سجلات التشخيص", SettingsTexts.diagnosticLogs(true))
        assertEquals("Diagnostic logs", SettingsTexts.diagnosticLogs(false))
        assertEquals(
            "تساعد في فهم الأخطاء، وتمر عبر تنقيح الرموز الحساسة قبل الحفظ. إيقافها يوقف تسجيل أحداث جديدة.",
            SettingsTexts.diagnosticLogsDescription(true)
        )
        assertEquals(
            "Help diagnose errors and are redacted of sensitive tokens before saving. Turning this off stops recording new events.",
            SettingsTexts.diagnosticLogsDescription(false)
        )
    }

    @Test fun confirmBeforeDeleteWordingIsExact() {
        assertEquals("تأكيد قبل الحذف", SettingsTexts.confirmBeforeDelete(true))
        assertEquals("Confirm before deleting", SettingsTexts.confirmBeforeDelete(false))
        assertEquals(
            "عند الإيقاف يُحذف المحدد والقواعد والأوامر المحفوظة فورًا دون سؤال، وتبقى مراجعات السلامة (المكررات والحسابات المكتملة والفهرس المحلي) وحذف الحسابات والمفضلة والمسح الجماعي تطلب التأكيد دائمًا.",
            SettingsTexts.confirmBeforeDeleteDescription(true)
        )
        assertEquals(
            "When off, selected items and saved rules/commands delete immediately without asking; safety reviews (duplicates, completed accounts, local index), account/favorite removal and bulk clearing always ask.",
            SettingsTexts.confirmBeforeDeleteDescription(false)
        )
        assertEquals(
            "إيقاف التأكيد يجعل حذف المحدد فوريًا دون سؤال، ولا يمكن التراجع عنه. مراجعات السلامة تبقى تطلب التأكيد دائمًا.",
            SettingsTexts.confirmBeforeDeleteOffWarning(true)
        )
        assertEquals(
            "Turning confirmation off deletes selected items immediately without asking, and it cannot be undone. Safety reviews always ask.",
            SettingsTexts.confirmBeforeDeleteOffWarning(false)
        )
    }

    @Test fun versionLineInterpolatesVerbatimWithDoubleSpaces() {
        assertEquals("الإصدار 3.3  •  البناء 42", SettingsTexts.versionLine(true, "3.3", 42))
        assertEquals("Version 3.3  •  Build 42", SettingsTexts.versionLine(false, "3.3", 42))
        // Blank name and negative/zero code are shown as given, no fallback.
        assertEquals("Version   •  Build 0", SettingsTexts.versionLine(false, "", 0))
        assertEquals("الإصدار x  •  البناء -1", SettingsTexts.versionLine(true, "x", -1))
        assertEquals(
            "Version 1.0  •  Build ${Long.MAX_VALUE}",
            SettingsTexts.versionLine(false, "1.0", Long.MAX_VALUE)
        )
    }

    @Test fun arabicAndEnglishWordingNeverCollide() {
        val pairs = listOf(
            SettingsTexts.dateFormatTitle(true) to SettingsTexts.dateFormatTitle(false),
            SettingsTexts.foldersFirst(true) to SettingsTexts.foldersFirst(false),
            SettingsTexts.cacheEnabled(true) to SettingsTexts.cacheEnabled(false),
            SettingsTexts.downloadNetworkTitle(true) to SettingsTexts.downloadNetworkTitle(false),
            SettingsTexts.notificationFailure(true) to SettingsTexts.notificationFailure(false),
            SettingsTexts.recentHistory(true) to SettingsTexts.recentHistory(false),
            SettingsTexts.diagnosticLogs(true) to SettingsTexts.diagnosticLogs(false),
            SettingsTexts.confirmBeforeDelete(true) to SettingsTexts.confirmBeforeDelete(false)
        )
        assertTrue(pairs.all { (ar, en) -> ar != en && ar.isNotBlank() && en.isNotBlank() })
    }
}
