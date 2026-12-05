# SAMAVOD 3.3 — حالة التنفيذ والتحقق

**تاريخ التحديث:** 2026-12-05  
**المستودع:** [SACM871/SAMASSVOD](https://github.com/SACM871/SAMASSVOD)

## الحالة الحالية

- آخر commit مدمج في `main` بعد PR #14: `26125130dbd7358a89b0201cc35bf2cd856cadca`.
- PR #14 — استخراج `AnalyticsSnapshotBuilder`: **مُدمج** بعد نجاح اختبارات الوحدة وبناء Debug في CI run [47550722444](https://github.com/SACM871/SAMASSVOD/actions/runs/47550722444).
- تشغيل CI على main بعد الدمج: [run 47551501853](https://github.com/SACM871/SAMASSVOD/actions/runs/47551501853) — **success**؛ نجحت اختبارات الوحدة وبناء Debug وبناء Release الموقّع ورفع artifact.
- أحدث إصدار Release تم التحقق من توقيعه: CI run [47547676557](https://github.com/SACM871/SAMASSVOD/actions/runs/47547676557)، artifact `samavod-release-533a21e2d3274fda3b172b5cee59b8245ee9240e`.
- شهادة الإصدار التي تم فحصها: SHA-1 `979A752450D994F7F75AD117EF4CBEA068C98D8F`، SHA-256 `3D8DD5EC0259A1F35471CC01D0F88DD1B295F5076D3C6D6F6100E2032EFD9FC7`.
- نجاح CI يثبت الاختبارات والبناء/التوقيع وفق الوظيفة فقط؛ لا يثبت التثبيت على هاتف المستخدم أو سلامة التحديث فوق نسخة قديمة أو الاتصال بخادم OpenList حي.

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

## المرحلة الحالية والخطوة التالية

المرحلة الحالية هي استخراج مسؤوليات `MainActivity` تدريجياً.

**الخطوة التالية المعتمدة:** المرحلة C — شاشات القراءة منخفضة المخاطر:
1. جرد اعتماديات Help Center وFavorites وRecent وOffline Index.
2. إضافة characterization tests قبل النقل.
3. استخراج Help Center أولاً، ثم Favorites/Recent، ثم Offline Index في تغييرات صغيرة منفصلة.
4. الحفاظ على callbacks والتنقل والرجوع والتحميل وRTL/LTR.
5. تشغيل CI ومراجعة diff، ثم QA يدوي على Android.

بعدها تأتي المرحلة D لمدير الملفات، ثم المرحلة E للعمليات والمسح والنسخ الاحتياطي وفق [الخطة التنفيذية الحالية](docs/PROJECT_ROADMAP_AR.md).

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
