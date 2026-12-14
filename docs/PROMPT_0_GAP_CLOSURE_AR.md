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


## ترتيب ما بعد الأعمال النشطة — 2026-12-10

يستمر KH-003/#136 حتى التسليم بعد مزامنة main الحالي بدمج عادي وCI جديد؛ يستمر KH-005/#146 كتقرير تحليل فقط؛ ويستمر AI-023/#149 كتقرير تسوية فقط. بعد إغلاق هذه الأعمال يبدأ P1 الجديد (KH-013 + AI-029)، ثم P2، P3، P4، P5 بالترتيب المحدد في `docs/AI_WORK_ASSIGNMENTS.md`. لا تبدأ الطوابير القديمة غير المبدوءة KH-006..012 وAI-024..026.


## تصحيح الحالة بعد إغلاق KH-003 وتحديث main — 2026-12-12

- KH-003 / PR #136 أُغلق بالدمج في 2026-12-10؛ أصبح استخراج LogsScreen المحدود وربطه واختباراته جزءاً من main.
- KH-004 / PR #137 أُغلق بالدمج في 2026-12-10؛ أصبح حذف بيانات Offline Index للحساب المحدد ذرياً ومحافظاً على عزل الحسابات.
- Prompt 0 مكتمل في نطاق التأسيس والتحسينات البرمجية/الآلية المدمجة. لا يعني ذلك اكتمال QA الواقعي: الهاتف الفعلي وSAF/OpenList الحي والترقية والاستعادة تبقى NOT_RUN حتى Prompt 17.
- آخر main تم فحصه لهذه الدورة: `d1edfd446921fc94b4d33803af8e941351798714`.


## حالة التحقق والتسليم — 2026-12-13

راجع [التسليم التشغيلي الموحد](STATUS_HANDOFF_2026-12-13_AR.md) لمراجع PR/CI الدقيقة. الدفعة ما زالت BATCH_MERGE_BLOCKED ولا يعني نجاح Android CI اكتمال Prompt أو قبول PR. لا تُعلن اختبارات جهاز/SAF/OpenList/playback/install-upgrade/restore؛ كلها NOT_RUN حتى Prompt 17.


## حالة التحقق والتسليم — 2026-12-13

راجع [التسليم التشغيلي الموحد](STATUS_HANDOFF_2026-12-13_AR.md) لمراجع PR/CI الدقيقة. الدفعة ما زالت BATCH_MERGE_BLOCKED ولا يعني نجاح Android CI اكتمال Prompt أو قبول PR. لا تُعلن اختبارات جهاز/SAF/OpenList/playback/install-upgrade/restore؛ كلها NOT_RUN حتى Prompt 17.
