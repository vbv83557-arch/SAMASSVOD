# تقرير AI-023 — اختبارات واجهتي Favorites وRecent

- **المنفذ:** علي (ChatGPT الثاني)
- **المهمة:** AI-023
- **Prompt:** 14 — Favorites & Recent
- **الحالة:** SUBMITTED
- **حالة التنفيذ:** IMPLEMENTED — اختبارات UI وفجوات القبول الأربع مغطاة آلياً على exact HEAD، وCI أخضر. PR ما زال Draft/Open وغير مدمج، بانتظار مراجعة سالم.
- **تاريخ التقرير:** 2026-12-08
- **مرجع main:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`
- **PR:** [#98 — Test: cover Favorites and Recent UI behavior](https://github.com/SACM871/SAMASSVOD/pull/98)
- **الفرع:** `ai/ali/prompt-14-favorites-recent-ui`
- **Exact HEAD:** `1bc2c0aa4ce4b19d5700a421b1ddf99e62362678`
- **CI:** [Run 48001973208](https://github.com/SACM871/SAMASSVOD/actions/runs/48001973208) — SUCCESS

## 1. حدود التكليف

هذه متابعة UI-level مستقلة ومصرح بها من سالم لسد فجوات مراجعة PR #91 (AI-009). لا توجد اتصالات OpenList حية أو حذف ملفات مصدر. استُخرج seam UI-only لحوار فشل فتح مسار بعيد؛ التغيير في MainActivity محصور في تفويض عرض الحوار إلى helper مع callbacks scoped بالحساب.

بدأ الفرع من main الحالي:
- Base SHA: `37cc5d06b3c53fda67fa376aaf438b93b57763ed`.
- الفرع متقدم عن base ولا يتأخر عنه.
- PR #98 مفتوح وDraft وغير مدمج.

## 2. ما تم تنفيذه

### Favorites
- البحث بالاسم والمسار والحساب، مع حالة No results.
- التحقق من خيارات الفرز الثلاثة الظاهرة فعلياً: Name A-Z وName Z-A وType.
- زرع أنواع صوت/فيديو مختلفة لإثبات ترتيب Type وليس مجرد الضغط على الزر.
- إزالة مفضلة لحساب محدد مع بقاء المسار نفسه لحساب آخر.

### Recent
- البحث وحالة No results.
- حالة الحساب غير المتاح تبقي سجل Recent ولا تحاول تخمين مسار بديل.
- إزالة سجل لحساب محدد دون إزالة السجل نفسه لحساب آخر.
- Clear Recent يتطلب تأكيداً؛ الإلغاء لا يغير البيانات.
- بعد التأكيد، يتم مسح recent_files وrecent_locations فقط، مع بقاء Favorites وسجلات media المحلية.

### سلامة مصدر الفهرس
اختبار Clear Recent يزرع فعلياً سجلاً محلياً عبر `db.put(...)` ثم يثبت بعد المسح:
- `db.count() == 1`.
- بقاء نفس URI واسم السجل في `db.items()`.
- بقاء المفضلة.
- خلو جداول Recent files/folders من السجلات بعد التأكيد.

### RTL/LTR مع فصل لغة التطبيق عن الجهاز
- اختبار العربية يستخدم app preference = `ar` مع device Resources = `en` و`Configuration.layoutDirection = LTR`.
- يثبت `LanguageManager.rtl(activity) == true` واتجاه Activity root/body إلى RTL فعلياً في Favorites وRecent.
- اختبار مستقل للإنجليزية يثبت LTR في الشاشتين.
- لا يستخدم الاختبار `@Config(qualifiers = "ar")`. يفعّل fixture علم `FLAG_SUPPORTS_RTL` كقدرة منصة فقط مع إبقاء Resources إنجليزية/LTR؛ إثبات Manifest الفعلي موجود في AI-010/PR #92.

### حوار المسار البعيد غير المتاح
أُضيف `RecentPathUnavailableDialog` helper بلا I/O، ويستخدمه catch في `MainActivity.openRecentFile()`:
- Done/dismissal يبقي Favorite وRecent كما هما.
- Remove favorite يزيل المفضلة المحددة فقط ويبقي Recent.
- Remove from history يزيل سجل Recent المحدد فقط ويبقي Favorite.
- رسالة الحوار تشرح أن المسار ربما نُقل أو حُذف أو توجد مشكلة اتصال/صلاحيات، وتؤكد عدم الحذف التلقائي.
- لا يختبر هذا seam طلب OpenList الفعلي أو Thread/الشبكة؛ يختبر عرض الحوار واختياراته deterministically دون اتصال حي.

## 3. الملفات المتغيرة

1. `app/src/test/java/com/samavod/vod/FavoritesRecentUiTest.kt` — 8 اختبارات Robolectric UI.
2. `app/src/main/java/com/samavod/vod/RecentPathUnavailableDialog.kt` — helper عرض UI فقط بلا I/O.
3. `app/src/main/java/com/samavod/vod/MainActivity.kt` — استبدال كتلة عرض الخطأ داخل catch في `openRecentFile()` باستدعاء helper وتمرير callbacks scoped بالحساب.
4. `docs/ai-reports/secondary-chatgpt/AI-023-report.md` — هذا التقرير.

لم يتم تعديل ScanDatabase أو API أو schema أو migrations أو منطق الشبكة. لم يتم تغيير عقد OpenList أو حذف ملفات مصدر.

## 4. الاختبارات ونتيجة CI

**GitHub Actions Run 48001973208 — exact HEAD `1bc2c0aa4ce4b19d5700a421b1ddf99e62362678`:**
- Android Lint: PASS.
- Robolectric / `testDebugUnitTest`: **238 tests, 0 failures, 0 skipped**.
- `FavoritesRecentUiTest`: **8 tests, 0 failures, 0 skipped**.
- Debug APK build: PASS.
- Artifact upload: PASS — artifact ID `16141092938`.
- Signed Release APK: SKIPPED وفق إعداد PR workflow.
- لا يوجد ادعاء باختبار emulator/instrumentation أو جهاز Android حقيقي أو OpenList حي.

## 5. المراجعة الذاتية والحدود

- راجعت diff النهائي: ملف الاختبار، helper جديد، وتغيير محدود في catch داخل MainActivity، والتقرير.
- تأكدت من أن callbacks الخاصة بإزالة Favorite/Recent تستهدف الحساب والمسار المحددين فقط.
- Clear Recent لا يستدعي حذف ملفات المصدر ولا يمس جدول media.
- اختبارات RTL تثبت لغة التطبيق العربية مع موارد الجهاز الإنجليزية/LTR؛ دعم Manifest الفعلي مستقل في AI-010.
- لا يوجد اتصال OpenList حي؛ لم يتم اختبار moved/deleted path عبر خادم حقيقي أو API فعلي.
- لا يوجد اختبار Emulator/Instrumentation أو هاتف حقيقي؛ هذه الفحوص تبقى ضمن Prompt 17.
- PR #98 ما زال Draft/Open؛ لم أدمجه ولم أطلب دمجه. لم أعدل main.

## 6. النتيجة والتسليم

تمت تغطية فجوات القبول المطلوبة آلياً: sort modes الثلاثة، Clear Recent مع حفظ media المحلي، RTL/LTR الفعلي تحت تفضيل لغة التطبيق، وحوار المسار غير المتاح مع أفعال مستقلة وآمنة. CI أخضر على exact HEAD المذكور.

**حالة التقرير: SUBMITTED — بانتظار مراجعة سالم.**
