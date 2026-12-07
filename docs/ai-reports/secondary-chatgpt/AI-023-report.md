# AI-023 — اختبارات واجهتي Favorites وRecent

- **المنفذ:** ChatGPT الثاني
- **المهمة:** AI-023
- **Prompt:** 14 — Favorites & Recent
- **الحالة:** SUBMITTED
- **التوصية للمراجع:** REQUEST_CHANGES — تغطية واجهة المسار البعيد المنقول/المحذوف ما زالت غير مكتملة
- **تاريخ التقرير:** 2026-12-08
- **مرجع main وقت التنفيذ:** `37cc5d06b3c53fda67fa376aaf438b93b57763ed`
- **PR:** [#98 — Test: cover Favorites and Recent UI behavior](https://github.com/SACM871/SAMASSVOD/pull/98)
- **الفرع:** `ai/ali/prompt-14-favorites-recent-ui`
- **Commit الكود المفحوص:** `3f65c4a247b3a7daf00852c8910fb305acf584aa`
- **CI:** [Run #560](https://github.com/SACM871/SAMASSVOD/actions/runs/47945447122) — SUCCESS على commit الكود أعلاه

## 1. حدود المهمة

نفذت متابعة UI-level مستقلة ومصرحاً بها من سالم لمراجعة النواقص بعد PR #91 (AI-009، اختبارات طبقة البيانات). بقيت التغييرات في الاختبارات فقط؛ لم أعدل `MainActivity.kt` أو `ScanDatabase.kt` أو أي كود إنتاجي.

بدأت الفرع من main الحالي، وتأكدت من مقارنة الفرع قبل التقرير:
- main/base SHA: `37cc5d06b3c53fda67fa376aaf438b93b57763ed`.
- الفرع متقدم 11 commit عن base ومتأخر 0 commit.
- PR #98 مفتوح وDraft وغير مدمج.

## 2. الملفات التي تغيرت

1. `app/src/test/java/com/samavod/vod/FavoritesRecentUiTest.kt` — إضافة 6 اختبارات Robolectric UI.

لا توجد تغييرات إنتاجية أو تعديلات على قاعدة البيانات المشتركة.

## 3. التغطية المضافة

| الاختبار | ما يثبته |
|---|---|
| `favoritesSearchSortAndEmptyResultAreRenderedByTheScreen` | البحث، الفرز تصاعدياً/تنازلياً، وظهور حالة No results |
| `removingFavoriteFromOneAccountDoesNotRemoveSamePathFromAnotherAccount` | إزالة المفضلة ذات الحساب والمسار المحددين دون المساس بنفس المسار في حساب آخر |
| `recentSearchShowsEmptyStateAndUnavailableAccountDoesNotEraseHistory` | البحث، حالة الحساب غير المتاح، بقاء السجل دون حذف تلقائي، وحالة No results |
| `clearRecentRequiresConfirmationAndPreservesFavoritesAndSourceRecords` | طلب تأكيد لمسح السجل، الإلغاء دون تغيير، ثم مسح Recent files/folders فقط مع بقاء Favorites |
| `removingRecentFileFromOneAccountPreservesTheSamePathForAnotherAccount` | إزالة سجل ملف لحساب واحد مع بقاء المسار نفسه لحساب آخر |
| `arabicFavoritesScreenUsesLocalizedLabelsAndSearchHints` | عناوين وحقول بحث عربية لكل من Favorites وRecent |

تستخدم اختبارات الحذف نقرات AlertDialog ثم تفريغ main looper قبل فحص النتيجة؛ كما تتأكد اختبارات account-scoping من أن هوية الحساب جزء من عملية الإزالة.

## 4. الاختبارات وCI

**GitHub Actions Run #560 — commit `3f65c4a247b3a7daf00852c8910fb305acf584aa`:**

- Android Lint: PASS.
- Robolectric / `testDebugUnitTest`: **236 tests, 0 failures, 0 skipped**.
- `FavoritesRecentUiTest`: **6 tests, 0 failures, 0 skipped**.
- Debug APK build: PASS.
- Artifact upload: PASS — artifact ID `16117490636`.
- Signed release APK: SKIPPED حسب إعداد workflow؛ لم أطلب أو أنشئ إصداراً موقعاً.
- لا يوجد ادعاء باختبار emulator/instrumentation أو جهاز Android حقيقي.

## 5. الحدود والتغطية المتبقية

- اختبار الحساب غير المتاح يتحقق من رسالة واضحة وبقاء سجل Recent؛ لا يحاول تخمين مسار بديل.
- لم أشغّل OpenList حياً، ولم أحذف أي ملف من المصدر عند مسح Recent.
- لم أختبر dialog الخطأ الناتج عن remote path منقول/محذوف داخل `openRecentFile`: الدالة تنشئ `OpenListApi` مباشرة وتبدأ Thread غير متزامن، ولا يوجد test seam لحقن عميل/نقل وهمي. وفق توجيه سالم لم أضف refactor إنتاجياً لمجرد تسهيل الاختبار. يلزم قرار المراجع إن كان يريد test seam منفصلاً أو قبول هذا القيد وتأجيل الاختبار.
- اختبارات AI-023 تتحقق من النصوص العربية المحلية، ولا تدّعي اختبار اتجاه layout RTL؛ تغطية RTL العامة مرتبطة بعمل Help Center/Manifest في PR #92.
- لا يوجد instrumentation أو اختبار على خادم OpenList/SAF حي.

## 6. المراجعة الذاتية

- راجعت diff النهائي: ملف اختبار واحد فقط.
- تأكدت من عدم تغيير MainActivity أو ScanDatabase أو أي ملف إنتاجي.
- تأكدت من أن حالات إزالة العناصر scoped بالحساب، وأن Clear Recent لا يستدعي حذف ملفات المصدر ويحافظ على Favorites.
- CI أخضر على exact code HEAD المذكور أعلاه.
- PR #98 ما زال Draft/Open؛ لم أدمجه ولم أطلب دمجه.

## 7. النتيجة والتسليم

أُنجزت التغطية الأساسية للبحث والفرز والحالات الفارغة والإزالة والمسح وعزل الحسابات، ونجح CI على commit الكود. تبقى تغطية خطأ remote path المنقول/المحذوف غير مكتملة بسبب غياب seam للاختبار دون اتصال حي أو تغيير إنتاجي إضافي.

**حالة التقرير: SUBMITTED — بانتظار مراجعة ChatGPT الرئيسي/سالم.**
