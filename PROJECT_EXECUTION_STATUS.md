# SAMAVOD 3.3 — حالة التنفيذ والتحقق

**تاريخ التحديث:** 2026-12-06  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)

## الحالة الحالية

- آخر commit مدمج في `main`: `555b58c9e96d7f08c5e14abcf983cb146ea9976e` — بعد دمج PR #20 لاختبار rollback في Incremental Restore.
- PR #14 — استخراج `AnalyticsSnapshotBuilder`: **مُدمج** بعد نجاح اختبارات الوحدة وبناء Debug في CI run [47550722444](https://github.com/SACM871/SAMASSVOD/actions/runs/47550722444).
- CI بعد PR #14: [run 47551501853](https://github.com/SACM871/SAMASSVOD/actions/runs/47551501853) — success، اختبارات الوحدة وDebug وRelease الموقّع ورفع artifact.
- PR #15 — **مُدمج**؛ CI بعده [run 47564030390](https://github.com/SACM871/SAMASSVOD/actions/runs/47564030390) — success.
- PR #16 — **مُدمج**؛ CI [run 47565655275](https://github.com/SACM871/SAMASSVOD/actions/runs/47565655275) — success؛ Unit Tests وDebug APK وSigned Release APK وArtifacts.
- PR #17 — **مُدمج**؛ تقرير تدقيق البرومبت 0 وتحديث خارطة الطريق؛ CI [run 47566114544](https://github.com/SACM871/SAMASSVOD/actions/runs/47566114544) — success.
- PR #18 — **مُدمج**؛ أضاف 4 اختبارات Incremental Backup/Restore؛ CI [run 47566293600](https://github.com/SACM871/SAMASSVOD/actions/runs/47566293600) — success، مع Debug APK artifact.
- CI بعد دمج PR #18 على main: [run 47566491558](https://github.com/SACM871/SAMASSVOD/actions/runs/47566491558) — **success**؛ Unit Tests وDebug APK وSigned Release APK.\n- PR #20 — **مُدمج**؛ أضاف Fault Injection يفشل كتابة `remote_inventory` عمداً ويتحقق من rollback المحلي والسحابي وبقاء Full baseline صالحاً.\n- CI بعد PR #20 على main: [run 47571365290](https://github.com/SACM871/SAMASSVOD/actions/runs/47571365290) — **success**؛ نجح Job اختبارات الوحدة وبناء Debug APK، وJob بناء Release الموقّع ورفع الـ Artifacts.
- Artifacts على main: [Debug APK](https://github.com/SACM871/SAMASSVOD/actions/runs/47566491558/artifacts/15952351389) (3,360,966 bytes) و[Release APK](https://github.com/SACM871/SAMASSVOD/actions/runs/47566491558/artifacts/15951884289) (2,524,287 bytes).
- أحدث إصدار Release موثق التوقيع: CI run [47547676557](https://github.com/SACM871/SAMASSVOD/actions/runs/47547676557)، artifact `samavod-release-533a21e2d3274fda3b172b5cee59b8245ee9240e`.
- شهادة الإصدار التي تم فحصها: SHA-1 `979A752450D994F7F75AD117EF4CBEA068C98D8F`، SHA-256 `3D8DD5EC0259A1F35471CC01D0F88DD1B295F5076D3C6D6F6100E2032EFD9FC7`.
- نجاح CI يثبت الاختبارات والبناء/التوقيع التي نفذها workflow فقط؛ لا يثبت التثبيت على هاتف المستخدم أو التوافق مع شهادة نسخة قديمة أو الاتصال بخادم OpenList حي.

## مواصفات المالك

- أضيفت ودمجت الوثيقة المرجعية [برومبتات SAMAVOD الاحترافية — Native Android (0–17)](docs/SAMAVOD_NATIVE_ANDROID_PROMPTS_AR.md) عبر PR #16.
- الوثيقة تحدد التعليمات العامة، ثوابت المشروع، طريقة العمل، الاختبارات، تقرير كل مرحلة، مواصفات كل قسم 0–17، ومعايير القبول.
- **حالة التنفيذ الحالية:** اكتمل البرومبت 0 (التدقيق والتوثيق والتحقق الأساسي)؛ التالي هو البرومبت 1 لمراجعة Dashboard الحالية واختبارها، دون إعادة بنائها من الصفر.
- مواصفات 0–17 هي هدف المنتج؛ لا تعني أن كل ميزة غير موجودة. يجب فحص التنفيذ والاختبارات قبل إعادة العمل.

## هوية التطبيق والبيئة

- Android أصلي: Kotlin + Android Views.
- `applicationId` و`namespace`: `com.samavod.vod`.
- `versionName = 3.3`، `versionCode = 8`.
- `minSdk = 26`، `compileSdk = 36`، `targetSdk = 36`.
- SQLite schema version: 17.
- CI: JDK 21، Gradle 9.9.3، Android SDK 36، Build Tools 36.0.0.

## الإنجازات المثبتة في المستودع

- PR #3: حماية تمرير بيانات اعتماد OpenList وسياسة HTTPS/loopback.
- PR #4 و#5: اختبارات ترحيل SQLite والنسخ الاحتياطي/الاستعادة وسلامة checksum.
- PR #6: تحسين إعادة محاولة الحذف وتجميع التحليلات في الخلفية مع generation guard.
- PR #7 و#8: توثيق الخطة وقائمة QA العربية.
- PR #9 و#10: حواجز المراجعة وخطة استخراج MainActivity.
- PR #11 و#12: توقيع Release دائم وعزل أسرار التوقيع عن PR builds.
- PR #13: توثيق التحقق من Release run #43.
- PR #14: استخراج تجميع عدادات التحليلات إلى `AnalyticsSnapshotBuilder` وإضافة اختبارات له.
- PR #15: تحديث README والخارطة وتعليمات المشروع وتنظيف ملفات قديمة غير مطلوبة.\n- PR #20: اختبار Fault Injection لسلامة rollback في Incremental Restore؛ لا تعديل على كود الإنتاج.

## نتيجة البرومبت 0 والخطوة التالية

- [x] اكتمل التدقيق التوثيقي دون تعديل كود التطبيق: [تقرير البرومبت 0 الهندسي](docs/PROMPT_0_ENGINEERING_AUDIT_AR.md).
- [x] جرد البنية والوظائف والاختبارات وManifest وGradle وOpenList وDB والتخزين والصلاحيات والتنقل والثيم والتوقيع وCI.
- [x] تحديد المخاطر والفجوات، وأهمها تضخم MainActivity، تغطية Incremental Backup/Restore، ومراجعة الخصوصية لمسار Crash Reporting الخارجي.
- [x] إضافة 4 اختبارات Incremental Backup/Restore أساسية عبر PR #18.
- [ ] الخطوة التالية: Fault Injection لاختبار rollback والفشل الجزئي في الاستعادة، ثم مراجعة Crash Reporting الخارجي.
- [ ] البرومبت 1: مراجعة Dashboard الحالية واختبارها؛ لا إعادة تصميمها من الصفر لأنها موجودة بالفعل.
- [ ] مراجعة مسار Crash Reporting الخارجي ووضوح الموافقة قبل أي تغيير.
- [ ] البرومبت 1: مراجعة Dashboard الموجودة واختبارها؛ لا إعادة تصميمها من الصفر لأنها موجودة بالفعل.

**تفويض التنفيذ الحالي:** فوّض المالك تنفيذ العمل الهندسي واتخاذ القرارات والدمج دون طلب موافقة متكررة. يجوز دمج PR بعد مراجعة diff كاملة، ونجاح CI، وعدم وجود تعارض أو مخاطرة عالية غير محلولة. لا تعديل مباشر على `main`، ولا تغيير لثوابت الهوية أو التوقيع أو بيانات المستخدم. لا تنفذ عمليات حذف/نقل سحابية مدمرة خارج التطبيق دون تأكيد مناسب.

## QA والإصدار — ما زال مطلوباً

- [ ] اختبار واجهة على جهاز Android: عربي/إنجليزي، RTL/LTR، داكن/فاتح، شاشات صغيرة، القائمة الجانبية والرجوع.
- [ ] اختبار OpenList حي باستخدام حساب/بيانات اختبار: اتصال، تصفح، بحث، pagination، رفع/تنزيل، نقل/نسخ وحذف.
- [ ] اختبار دورة Full ثم Incremental ثم restore ومقارنة النتائج.
- [ ] اختبار فشل checksum وmanifest وrollback.
- [ ] التحقق من التوافق عند ترقية النسخة المثبتة.

**تحذير الترقية:** النسخة القديمة لدى المستخدم قد تكون موقّعة بشهادة مختلفة. Android لن يسمح بتحديثها فوقها إذا اختلف التوقيع. لا تحذف النسخة القديمة قبل تصدير البيانات والتحقق من النسخة الاحتياطية. رمز وصول OpenList لا يُحفظ في النسخة الاحتياطية ويجب إدخاله مجدداً بعد الاستعادة عند الحاجة.

## تعريف الحالات

- `PASS`: نتيجة CI أو اختبار محدد ناجح ومرفق بدليله.
- `IMPLEMENTED_UNVERIFIED`: الكود موجود لكن الاختبار المطلوب لم يكتمل.
- `NOT_RUN`: لم يُنفذ الاختبار.
- `BLOCKED`: يعتمد على خادم/جهاز/صلاحية غير متاحة.
- لا ترفع الحالة إلى PASS اعتماداً على وجود الكود أو نجاح اختبار مختلف.
