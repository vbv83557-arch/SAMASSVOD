package com.samavod.vod

/**
 * Bilingual wording for the Prompt 16 settings controls, following the
 * [NotificationTexts] pattern: the in-app language decides, not the system
 * locale, and MainActivity only wires views to these strings.
 *
 * Honesty gate for whoever wires the screen: only show a control once its
 * effect is actually enforced. Enforced so far: cache + cache lifetime
 * (CacheManager), the three operation-notification details
 * (SettingsPolicy.shouldNotifyOperation), download network (SafDownload)
 * and recent history (ScanDatabase). Date format (AppDateFormatter, wired
 * in OperationsCenter) and folders first (FileManagerUiPresentation) have
 * their effect ready outside MainActivity and may be shown in the same
 * slice that wires their remaining MainActivity spots. Confirm before
 * delete has its classification policy ready (DeleteConfirmationPolicy:
 * safety reviews always ask) and may be shown in the slice that wires
 * its delete entry points. Diagnostic logs still have policy/storage
 * only, so their strings below must stay hidden until the effect lands
 * (the screen's existing "no inactive control" rule). Automatic backup after a full scan already
 * has a switch in the backup screen, so it is deliberately not duplicated
 * here.
 */
internal object SettingsTexts {

    // Display & performance card.
    fun dateFormatTitle(arabic: Boolean) = if (arabic) "تنسيق التاريخ" else "Date format"

    fun dateFormatLabel(arabic: Boolean, value: DateFormatPreference): String = when (value) {
        DateFormatPreference.SYSTEM -> if (arabic) "النظام" else "System"
        DateFormatPreference.ISO -> if (arabic) "رقمي (2026-12-16)" else "Numeric (2026-12-16)"
        DateFormatPreference.RELATIVE -> if (arabic) "نسبي (قبل ساعة)" else "Relative (an hour ago)"
    }

    fun dateFormatDescription(arabic: Boolean) =
        if (arabic) "يطبق على تواريخ التعديل والنشاط داخل التطبيق."
        else "Applies to modified and activity dates in the app."

    // File preferences card.
    fun foldersFirst(arabic: Boolean) =
        if (arabic) "إظهار المجلدات قبل الملفات" else "Show folders before files"

    fun foldersFirstDescription(arabic: Boolean) =
        if (arabic) "عند الترتيب بالاسم أو التاريخ أو الحجم تبقى المجلدات في الأعلى."
        else "Folders stay on top when sorting by name, date or size."

    // Storage & cache card. Arabic wording is unified on
    // "ذاكرة التخزين المؤقت"; the card's older mixed "Cache" strings should
    // be replaced with the helpers below when the card is touched.
    fun cacheEnabled(arabic: Boolean) =
        if (arabic) "استخدام ذاكرة التخزين المؤقت" else "Use cache"

    fun cacheEnabledDescription(arabic: Boolean) =
        if (arabic) "تُحفظ ردود الخادم مؤقتًا لتسريع التصفح. إيقافها لا يمسح المحفوظ الحالي."
        else "Server responses are cached briefly to speed up browsing. Turning this off does not clear what is already cached."

    fun cacheLifetimeTitle(arabic: Boolean) =
        if (arabic) "مدة الاحتفاظ بالذاكرة المؤقتة" else "Cache lifetime"

    /** Preset lifetimes offered in the UI; all inside the policy bounds 1..1440. */
    val cacheLifetimeOptionsMinutes: List<Int> = listOf(2, 15, 60, 360, 1440)

    fun cacheLifetimeLabel(arabic: Boolean, minutes: Int): String {
        val value = SettingsPolicy.cacheTtlMinutes(minutes)
        if (!arabic) return when {
            value < 60 -> if (value == 1) "1 minute" else "$value minutes"
            value % 60 == 0 -> {
                val hours = value / 60
                if (hours == 1) "1 hour" else "$hours hours"
            }
            else -> "$value minutes"
        }
        return when {
            value == 1 -> "دقيقة واحدة"
            value == 2 -> "دقيقتان"
            value in 3..10 -> "$value دقائق"
            value < 60 -> "$value دقيقة"
            value == 60 -> "ساعة"
            value == 120 -> "ساعتان"
            value % 60 == 0 && value / 60 in 3..10 -> "${value / 60} ساعات"
            value % 60 == 0 -> "${value / 60} ساعة"
            else -> "$value دقيقة"
        }
    }

    fun cacheSize(arabic: Boolean, readableSize: String) =
        if (arabic) "حجم ذاكرة التخزين المؤقت التقريبي: $readableSize"
        else "Approx. cache size: $readableSize"

    fun clearCacheDescription(arabic: Boolean) =
        if (arabic) "مسح ذاكرة التخزين المؤقت يزيل الردود المحفوظة مؤقتًا فقط، ولا يحذف الملفات أو الفهارس أو الحسابات أو النسخ الاحتياطية."
        else "Clearing cache removes cached responses only; files, indexes, accounts and backups are kept."

    fun clearCacheButton(arabic: Boolean) =
        if (arabic) "مسح ذاكرة التخزين المؤقت" else "Clear cache"

    fun clearCacheConfirm(arabic: Boolean) =
        if (arabic) "مسح ذاكرة التخزين المؤقت (الردود المحفوظة مؤقتًا) فقط؟" else "Clear cached responses only?"

    fun cacheCleared(arabic: Boolean) =
        if (arabic) "تم مسح ذاكرة التخزين المؤقت فقط." else "Cache cleared only."

    /** CacheManager.clear() commit() failed: cleared in memory only. */
    fun cacheClearFailed(arabic: Boolean) =
        if (arabic) "تعذّر تأكيد مسح ذاكرة التخزين المؤقت؛ قد تعود البيانات بعد إعادة تشغيل التطبيق. أعد المحاولة."
        else "Cache clear could not be confirmed; cached data may reappear after restarting the app. Try again."

    // Downloads card. The engine enforces the policy in SafDownload, so this
    // replaces the current "no global download preference" sentence.
    fun downloadNetworkTitle(arabic: Boolean) =
        if (arabic) "شبكة التنزيل" else "Download network"

    fun downloadNetworkLabel(arabic: Boolean, value: DownloadNetworkPolicy): String = when (value) {
        DownloadNetworkPolicy.ANY -> if (arabic) "أي شبكة" else "Any network"
        DownloadNetworkPolicy.UNMETERED_ONLY ->
            if (arabic) "Wi-Fi والشبكات غير المحدودة فقط" else "Wi-Fi & unmetered only"
    }

    fun downloadNetworkDescription(arabic: Boolean) =
        if (arabic) "عند اختيار الشبكات غير المحدودة لا يبدأ تنزيل أو معاينة ملف أو نقل بين الحسابات على اتصال محدود؛ أعد المحاولة عند اتصال غير محدود."
        else "With unmetered only, a download, file preview or cross-account transfer does not start on a metered connection; retry it on an unmetered one."

    /** Operation error shown when the download-network gate blocks a start. */
    fun downloadBlockedMetered(arabic: Boolean) =
        if (arabic) "التنزيل متوقف: الاتصال الحالي محدود وإعداد شبكة التنزيل على «Wi-Fi والشبكات غير المحدودة فقط». اتصل بشبكة غير محدودة ثم أعد المحاولة."
        else "Download blocked: this connection is metered and the download network setting is Wi-Fi & unmetered only. Connect to an unmetered network and retry."

    // Operation notifications card, under the master switch.
    fun notificationProgress(arabic: Boolean) =
        if (arabic) "إشعارات التقدم أثناء التشغيل" else "Progress notifications while running"

    fun notificationCompletion(arabic: Boolean) =
        if (arabic) "إشعار عند الاكتمال أو الإلغاء" else "Notify on completion or cancellation"

    fun notificationFailure(arabic: Boolean) =
        if (arabic) "إشعار عند الفشل" else "Notify on failure"

    fun notificationsMasterOffHint(arabic: Boolean) =
        if (arabic) "فعّل إشعارات العمليات أولًا لضبط هذه الخيارات."
        else "Enable operation notifications first to adjust these options."

    // Privacy & data protection card.
    fun recentHistory(arabic: Boolean) =
        if (arabic) "حفظ سجل آخر الملفات" else "Keep recent-files history"

    fun recentHistoryDescription(arabic: Boolean) =
        if (arabic) "عند الإيقاف لا تُسجَّل الملفات والمسارات المفتوحة حديثًا، ويبقى السجل الحالي حتى تمسحه بنفسك."
        else "When off, newly opened files and locations are not recorded; existing history stays until you clear it."

    fun diagnosticLogs(arabic: Boolean) =
        if (arabic) "سجلات التشخيص" else "Diagnostic logs"

    fun diagnosticLogsDescription(arabic: Boolean) =
        if (arabic) "تساعد في فهم الأخطاء، وتمر عبر تنقيح الرموز الحساسة قبل الحفظ. إيقافها يوقف تسجيل أحداث جديدة."
        else "Help diagnose errors and are redacted of sensitive tokens before saving. Turning this off stops recording new events."

    fun confirmBeforeDelete(arabic: Boolean) =
        if (arabic) "تأكيد قبل الحذف" else "Confirm before deleting"

    fun confirmBeforeDeleteDescription(arabic: Boolean) =
        if (arabic) "عند الإيقاف يُحذف المحدد والقواعد والأوامر المحفوظة فورًا دون سؤال، وتبقى مراجعات السلامة (المكررات والحسابات المكتملة والفهرس المحلي) وحذف الحسابات والمفضلة والمسح الجماعي تطلب التأكيد دائمًا."
        else "When off, selected items and saved rules/commands delete immediately without asking; safety reviews (duplicates, completed accounts, local index), account/favorite removal and bulk clearing always ask."

    /** Shown once, in a confirmation dialog, before turning the setting off. */
    fun confirmBeforeDeleteOffWarning(arabic: Boolean) =
        if (arabic) "إيقاف التأكيد يجعل حذف المحدد فوريًا دون سؤال، ولا يمكن التراجع عنه. مراجعات السلامة تبقى تطلب التأكيد دائمًا."
        else "Turning confirmation off deletes selected items immediately without asking, and it cannot be undone. Safety reviews always ask."

    // About card: version line follows the app language like the rest.
    fun versionLine(arabic: Boolean, versionName: String, versionCode: Long) =
        if (arabic) "الإصدار $versionName  •  البناء $versionCode"
        else "Version $versionName  •  Build $versionCode"
}
