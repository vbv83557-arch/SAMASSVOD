# إغلاق فجوات البرومبت 0 — SAMAVOD

**الحالة:** نُفذ هذا النطاق عبر PR #24 ودمج في `main` بالالتزام `4294dc76ca4e7a64dc450761955a71c7d0844758`. CI الخاص بالـ PR نجح في [run 47576087267](https://github.com/SACM871/SAMASSVOD/actions/runs/47576087267). لم يتضمن هذا التغيير اختبار هاتف أو خادم OpenList حي.

## 1. Reduce Motion

- يوجد تفضيل داخل التطبيق محفوظ في `samavod_settings/animations`.
- أصبح قرار الحركة يجمع بين تفضيل SAMAVOD وحالة Android العامة عبر `ValueAnimator.areAnimatorsEnabled()`.
- تعطيل حركة النظام يتغلب دائماً على تفضيل التطبيق.
- جرى تطبيق السياسة على حركة فتح القائمة الجانبية؛ مراجعة استخدامات المصدر لم تجد انتقالات/Animations صريحة أخرى غير هذه الحركة.
- أضيفت اختبارات للحالات الأربع الممكنة لتفضيل التطبيق والنظام.

## 2. جرد المكونات المشتركة

| مواصفة المكون | الموجود في المصدر | النتيجة |
|---|---|---|
| AppButton | `UiKit.button` و`UiKit.dangerButton` | أساس مشترك موجود |
| AppCard | `UiKit.card` | أساس مشترك موجود |
| AppToolbar | شريط رئيسي مبني داخل `MainActivity` | موجود كسلوك شاشة، ليس مكوناً مستقلاً |
| AppDialog | `themedDialog(AlertDialog.Builder)` | غلاف ثيم موجود |
| AppBottomNavigation | `renderFooter()` | تنقل سفلي موجود، غير مستخرج |
| AppLoading / AppProgressIndicator | `ProgressBar` في شاشات العمليات | موجود بشكل موضعي |
| AppEmptyState | رسائل فارغة داخل الأقسام | أنماط موضعية، لا مكون موحد |
| AppErrorState | `showError` ورسائل أخطاء موضعية | تحسن التوحيد برسائل مصنفة؛ لا شاشة خطأ مستقلة |
| AppSearchField | `UiKit.styleInput` مع `EditText` | تنسيق مشترك موجود |
| AppSnackbar | `Toast` | لا توجد Snackbar موحدة؛ لا نضيف اعتماداً جديداً بلا حاجة |
| AppConfirmDialog | `AlertDialog.Builder` و`themedDialog` | نمط تأكيد مستخدم، غير مستخرج |

**قرار التنفيذ:** لم ننشئ 12 صنفاً شكلياً لمجرد مطابقة الأسماء. التطبيق مبني على Android Views ويحتوي أساساً مشتركاً جزئياً؛ استخراج Toolbar/Navigation/Dialogs دفعة واحدة يرفع مخاطر إعادة الهيكلة ولا يلزم لإنجاز Prompt 0. تُستخرج المكونات عند وجود تكرار فعلي أثناء تطوير كل شاشة.

## 3. تصنيف الأخطاء ورسائل المستخدم

أضيف `AppErrorMapper` لتصنيف الأنواع التالية برسائل عربية وإنجليزية مفهومة:
- انقطاع الإنترنت / تعذر حل عنوان المضيف.
- تعذر الوصول إلى خادم OpenList.
- انتهاء الجلسة (HTTP 401).
- فشل المصادقة أو الصلاحيات (HTTP 403).
- انتهاء مهلة الطلب.
- أخطاء الخادم (HTTP 429 و5xx).
- أخطاء التخزين المحلي وقاعدة البيانات.
- نقص مساحة الجهاز (ENOSPC).
- فشل عمليات الملفات عند تمرير سياق العملية.

تم ربط المصنف بمسار `showError` العام. تبقى تفاصيل التشخيص في `AppLog` مع تنقية الأسرار، بينما تعرض نافذة الخطأ رسالة آمنة ومترجمة. بعض مسارات الواجهة الأخرى التي تعرض أخطاء inline/Toast ستبقى مرتبطة بالشاشة إلى أن يجري توحيدها ضمن البرومبت الخاص بها.

## 4. ما لم ندّعِ تنفيذه

- لم يُجر اختبار تثبيت/ترقية على هاتف فعلي.
- لم يُجر اتصال بخادم OpenList حي.
- لا يثبت Unit Tests سلامة كل الأجهزة أو جميع مزودي Document Provider.
- لم تتغير هوية التطبيق أو إعدادات التوقيع أو إصدار التطبيق أو مخطط SQLite أو بيانات المستخدم.


## 5. حالة الدمج

- [PR #24](https://github.com/SACM871/SAMASSVOD/pull/24) — merged.
- Merge commit: `4294dc76ca4e7a64dc450761955a71c7d0844758`.
- CI: [47576087267](https://github.com/SACM871/SAMASSVOD/actions/runs/47576087267) — success.
- Post-merge main CI: [47576449040](https://github.com/SACM871/SAMASSVOD/actions/runs/47576449040) — success؛ Unit Tests وDebug APK وSigned Release APK وArtifacts.

## تصحيح حالة Prompt 0 بعد KH-003 ودمج KH-004 — 2026-12-10

- KH-004 / PR #137 مدمج عند af8588652b978bac1f13c7e2c2750d7350774871؛ main CI #48521640724 SUCCESS.
- KH-003 / PR #136 نفذ LogsScreen extraction محدوداً واختبارات query/filter وIME و14dp وRTL/LTR؛ HEAD 8fa5d7a9dce77957d76e415ed5091c603faac568، CI #48519779227 SUCCESS.
- لا يعتبر KH-003 مقبولاً بعد؛ يجب دمج current main إلى فرعه بدمج عادي، مراجعة دمج MainActivity، تحديث التقرير، ثم CI على exact synchronized HEAD.
- Prompt 0 لا يغلق بهذه الشريحة وحدها؛ لا اختبار هاتف فعلي أو SAF provider أو OpenList live ضمن هذا PR.

## تصحيح حالة Prompt 0 بعد PR #143 — 2026-12-10

- KH-004 مدمج؛ KH-003 لم يُقبل بعد. HEAD KH-003 القديم 8fa5d7a9... وCI #48519779227 SUCCESS قبل مزامنة main الحالي.
- يجب مزامنة فرع KH-003 مع main 3613e524...، مراجعة الدمج في MainActivity، تحديث التقرير وCI على exact final HEAD.
- PR #143 توثيق الحالة مدمج، ولا يثبت إغلاق جميع فجوات Prompt 0.

---

## حالة KH-003 بعد تحديث main — 2026-12-10
- Main الحالي `43cd331e2ebbc9623bee20d01f958f6a92824cc1`؛ KH-003/#136 لم يثبت بعد على هذا الأساس.
- المطلوب: normal merge لـmain إلى فرع KH-003، الحفاظ على KH-004 merged changes في MainActivity/ScanDatabase، تحديث تقرير KH-003 ووصف PR، ثم CI على exact synchronized HEAD.
- لا يعتبر Prompt 0 مغلقاً حتى مراجعة سالم للـdiff والاختبارات والوثائق؛ لا جهاز فعلي/SAF/OpenList live ضمن هذه الشريحة.


## قرار ترتيب ما بعد Prompt 0 — 2026-12-10

يستمر KH-003/#136 حتى التسليم والمراجعة. بعد إغلاق الأعمال النشطة، ينتقل طابور خالد الجديد إلى KH-013 / Prompt 1 ثم KH-014 / Prompt 2 ثم KH-015 / Prompt 3 ثم KH-016 / Prompt 4 ثم KH-017 / Prompt 5. لا تبدأ المهام القديمة KH-006..012 غير المبدوءة. راجع Issue #77 و`docs/AI_WORK_ASSIGNMENTS.md`.
