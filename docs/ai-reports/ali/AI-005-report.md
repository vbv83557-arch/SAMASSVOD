# AI-005 — تقرير تنفيذ Prompt 16: Settings

- **رقم المهمة:** AI-005
- **التكليف:** Prompt 16 — Settings، التعليق الأصلي [7475981284](https://github.com/SACM871/SAMASSVOD/issues/77#issuecomment-7475981284)
- **قناة التنسيق:** [Issue #77](https://github.com/SACM871/SAMASSVOD/issues/77)
- **المنفذ:** علي
- **المراجع:** سالم
- **الحالة:** `SUBMITTED`
- **الفرع:** `ai/ali/prompt-16-settings`
- **Commit التنفيذ الذي اجتاز CI:** `c1af6b4089ff799a960a355afdfba3355f31df7b`
- **Pull Request:** [#80 — Feature: application settings](https://github.com/SACM871/SAMASSVOD/pull/80)
- **Base main:** `66889b2deef652128bfe326e567bee42e2ffbc18`

## 1. ما الذي فُحص قبل التنفيذ؟

- تمت قراءة أحدث `main` بعد دمج PR #78 والتحقق من دمج PR #79 قبل بدء أي تعديل.
- تمت قراءة `AGENTS.md` و`docs/AI_AGENT_START_HERE_AR.md` و`docs/AI_WORK_ASSIGNMENTS.md` و`PROJECT_EXECUTION_STATUS.md` ومواصفات Prompt 16 وسجل Issue #77.
- فُحصت شاشة Settings الحالية وSharedPreferences وLanguageManager وContrast وMotionPolicy وAccountRepository وSecureStore وCacheManager وScanDatabase وOperationsCenter وعمليات الفحص والنسخ الاحتياطي.
- تبيّن أن التطبيق يستخدم Android Activity + Views وSharedPreferences، وأن إعدادات العرض/الفرز لم تكن كلها مستمرة، بينما اللغة والتباين وتقليل الحركة والإشعارات والنسخ الاحتياطي كانت موجودة جزئياً.
- لم يكن هناك إعداد تنزيل عام أو قفل تطبيق أو شاشة تعديل حساب/تسجيل خروج منفصلة؛ لم تتم إضافة عناصر وهمية لهذه الوظائف.

## 2. ما الذي نُفذ؟ — المراحل العشر

1. **Audit — DONE:** فحص البنية والملفات والقدرات القائمة وتوثيق حدود الميزات غير المدعومة.
2. **Settings foundation — DONE:** إضافة `SettingsRepository` و`AppSettings` و`ThemeMode` و`SettingsPolicy`، مع defaults وتحقق من القيم وتوافق رجعي مع مفتاح `dark` القديم.
3. **Appearance — DONE:** إضافة System / Light / Dark، تحديث الواجهة بالكامل عند تغير المظهر، ومزامنة System مع Android `uiMode`.
4. **Accessibility/display — DONE:** توحيد حفظ حجم النص والأيقونات وحجم الصفحة والتباين العالي وتقليل الحركة، مع استمرار الإعدادات الموجودة.
5. **Language/RTL — DONE:** تمرير اللغة عبر المستودع المركزي، حصرها بالعربية والإنجليزية، تطبيق RTL/LTR، وحفظ قسم الشاشة عند إعادة الإنشاء.
6. **Files preferences — DONE:** حفظ List/Grid والترتيب والاتجاه وإظهار الحجم وتاريخ التعديل، وإضافة روابط خيارات الفهرسة الحالية وOffline Index.
7. **Operations — DONE WITH SCOPE LIMIT:** توحيد تفضيل إشعارات العمليات، وإظهار جدولة النسخ الاحتياطي الموجودة وربط مركز العمليات والتنزيلات وسجل العمليات. لم يُعرض خيار النسخ التلقائي بعد الفحص لأنه غير منفذ في مسار اكتمال الفحص. إدارة التنزيل تبقى لكل مهمة داخل OperationsCenter؛ لا توجد تفضيلات تنزيل عامة مستقلة.
8. **Accounts/privacy/security — DONE:** عرض الحسابات والحساب الافتراضي وإمكانية تعيين الافتراضي، وإظهار معلومات حماية البيانات. رموز الدخول لا تعرض في الواجهة وتبقى في SecureStore المشفر بـ Android Keystore. السلوك الحالي يدعم الاتصال والإضافة والإزالة؛ لا توجد شاشة تعديل أو تسجيل خروج مستقلة، ولم يتم اختراعها. أُظهر أن قفل التطبيق غير مدعوم.
9. **Storage/cache — DONE:** عرض حجم قاعدة SQLite وملفات WAL/SHM وعدد عناصر الفهرس وحجم metadata تقديرياً وحجم Cache. حساب حجم metadata يجري في خلفية منفصلة عن UI. مسح Cache محمي بتأكيد ويقتصر على `samavod_cache`، دون حذف الحسابات أو الفهارس أو ملفات المستخدم أو النسخ الاحتياطية.
10. **Verification/delivery — DONE:** إضافة الاختبارات، تنفيذ self-review، تشغيل Android Lint وUnit Tests وبناء Debug APK عبر CI، وفتح PR #80.

## 3. الملفات المتأثرة

### ملفات التطبيق
- `app/src/main/java/com/samavod/vod/SettingsRepository.kt` — جديد.
- `app/src/main/java/com/samavod/vod/MainActivity.kt` — شاشة الإعدادات وتطبيق التفضيلات والروابط.
- `app/src/main/java/com/samavod/vod/LanguageManager.kt` — توحيد اللغة مع SettingsRepository.
- `app/src/main/java/com/samavod/vod/CacheManager.kt` — قياس تقريبي لحجم Cache.
- `app/src/main/java/com/samavod/vod/ScanDatabase.kt` — تقدير حجم metadata للفهرس دون تغيير المخطط.

### الاختبارات الجديدة
- `app/src/test/java/com/samavod/vod/SettingsPolicyTest.kt`
- `app/src/test/java/com/samavod/vod/SettingsRepositoryTest.kt`
- `app/src/test/java/com/samavod/vod/LanguageManagerTest.kt`
- `app/src/test/java/com/samavod/vod/CacheManagerTest.kt`
- `app/src/test/java/com/samavod/vod/AccountDefaultSelectionTest.kt`
- `app/src/test/java/com/samavod/vod/IndexStorageEstimateTest.kt`

**إجمالي الاختبارات الجديدة: 14 اختباراً** موزعة على السياسات والقيم الافتراضية والتوافق الرجعي والاستمرارية والثيم واللغة وRTL وCache والحسابات المتعددة وتقدير حجم الفهرس.

## 4. نتائج الاختبارات وCI

- **Android Lint:** PASS.
- **Unit Tests:** PASS عبر `testDebugUnitTest`.
- **Debug APK:** PASS عبر `assembleDebug`.
- **Artifact:** [samavod-debug-9606912093ac945c454f515be48cc22879191685.zip](https://github.com/SACM871/SAMASSVOD/actions/runs/47785356510).
- **Artifact ID:** `16045310370` — الحجم 3,710,444 bytes.
- **CI run:** [47785356510](https://github.com/SACM871/SAMASSVOD/actions/runs/47785356510) — success على commit `c1af6b4089ff799a960a355afdfba3355f31df7b`.
- **Signed Release APK:** skipped في PR workflow؛ لم يُبنَ Release ضمن Prompt 16.
- **Gradle محلياً:** لم يتم تشغيله في جلسة التنفيذ؛ التحقق البنائي تم عبر GitHub Actions.

## 5. المراجعة الذاتية والمخاطر

- لا يوجد تغيير على OpenList API أو بروتوكول المصادقة.
- لا يوجد تغيير على إعدادات الخادم أو مفاتيح التوقيع.
- لا يوجد تغيير على SQLite schema أو migration.
- مفتاح `dark` القديم محفوظ للتوافق مع الإصدارات السابقة.
- مسح Cache محصور في مخزن Cache المنفصل.
- حجم index metadata تقديري ويستند إلى حقول metadata المخزنة، ولا يمثل أحجام الملفات البعيدة.
- حجم قاعدة البيانات المحلية يشمل ملف SQLite وWAL وSHM، ولا يعني حجم ملفات الوسائط الأصلية.
- لا توجد روابط دعم أو معلومات مطور مضبوطة في موارد التطبيق الحالية؛ لم تتم إضافة بيانات تخمينية.
- لا يوجد اختبار جهاز Android فعلي أو خادم OpenList حي أو اختبار ترقية ميداني. هذه الاختبارات خارج Prompt 16 ومخصصة لـ Prompt 17.

## 6. حالة PR والخطوة التالية

- PR #80 مفتوح للمراجعة ولم يتم دمجه.
- لم يتم تعديل `main` أو دمج أي فرع.
- لم يبدأ Prompt 17.
- **الحالة النهائية لتقرير علي: `SUBMITTED` فقط.**
- **الخطوة التالية:** مراجعة سالم للـ diff والاختبارات ونتائج CI، ثم يقرر القبول أو طلب التعديل أو الرفض.


## 7. متابعة تكليف إصلاح CI — 2026-12-07

**التكليف:** إصلاح فشل CI على PR #80 بعد إزالة إعداد النسخ التلقائي بعد الفحص الكامل، دون تغيير جدولة النسخ اليومية/الأسبوعية.

- **الفرع:** `ai/ali/prompt-16-settings`
- **Commit الإصلاح البرمجي:** `6bdc09b0c1f296333d7c9c8059c1c00cb0958720`
- **الملف البرمجي المعدل:** `app/src/main/java/com/samavod/vod/MainActivity.kt` فقط.
- أزيل سطر خيار النسخ التلقائي من شاشة الإعدادات.
- أزيل مستهلك التفضيل القديم من مراقبة اكتمال الفحص؛ لم يعد هناك إنشاء تلقائي بعد Full Scan.
- فُحصت مراجع `autoBackupAfterFull` و`setAutoBackupAfterFull` و`auto_backup_after_full` في MainActivity، ولم تبقَ أي مطابقة.
- قورنت التغييرات مع commit السابق `babeca10b1636a78ea620c078934e9f52eecbd47`؛ اقتصر الفرق على MainActivity.
- تمت مراجعة مواضع الجدولة في MainActivity: بقي `BackupScheduler.ensure()` وخيارا Daily وWeekly كما هما؛ لم تُعدّل آلية الجدولة.
- **الاختبارات الإضافية:** لم يُضف اختبار جديد؛ التغيير حذف واجهة وربطاً ومستهلكاً غير مدعومين، ولم يضف سلوكاً جديداً. التحقق النهائي للبناء والاختبارات مطلوب عبر CI.
- **CI على commit الإصلاح البرمجي:** [47789984911](https://github.com/SACM871/SAMASSVOD/actions/runs/47789984911) — IN_PROGRESS وقت تحديث هذا التقرير؛ Android Lint جارٍ، ولم تبدأ خطوة Unit Tests/Debug APK بعد.
- **Gradle محلياً:** لم يتم تشغيله في هذه الجلسة.
- **الجهاز الحقيقي وOpenList الحي:** لم يتم اختبارهما، ولا يدخلان في نطاق هذا الإصلاح.
- **الحالة:** `SUBMITTED` — بانتظار اكتمال CI على أحدث رأس ومراجعة سالم. لا دمج ولا بدء Prompt 17.


## 8. متابعة AI-007 — إغلاق فجوات Prompt 16 والتحقق النهائي — 2026-12-07

**التكليف:** AI-007 — مراجعة فجوات بنود 134–139 في Prompt 16، واستكمال تغطية Settings واختبار حفظ الإعدادات واستعادتها وتأثيرها بعد إعادة إنشاء Activity. المالك: علي؛ المراجع: سالم. لا تعديل على MainActivity أو إعادة هيكلتها ضمن هذه المتابعة.

### 8.1 التغييرات الإضافية

اقتصر التغيير بعد تسليم AI-005 على اختبارات Settings:

- `app/src/test/java/com/samavod/vod/SettingsRepositoryTest.kt`
  - توسعة اختبار القيم الافتراضية لجميع مفاتيح AppSettings.
  - التحقق من قراءة القيم بعد إنشاء SettingsRepository جديد.
  - اختبار تطبيع قيم مخزنة غير مدعومة أو غير منتهية: Theme وLanguage وText/Icon Scale وPage Size وSort Order.
  - التحقق من بقاء مفتاح `dark` القديم متزامناً مع Theme Mode.
- `app/src/test/java/com/samavod/vod/SettingsActivityLifecycleTest.kt` — ملف اختبار جديد:
  - يكتب إعدادات المظهر وحجم النص والأيقونات وحجم الصفحة وتقليل الحركة والتباين العالي.
  - ينشئ MainActivity ثم يدمرها ويعيد إنشائها، ويتحقق من تطبيق القيم المحفوظة بعد إعادة الإنشاء.
  - يحدد Robolectric SDK 35 عبر `@Config(sdk = [35])` لتشغيل Activity على مستوى API يدعم `Context.getSystemService(Class)` الذي يستدعيه MainActivity.
  - لم يُعطّل الاختبار ولم يُتجاهل، ولم تُحدّث نسخة Robolectric أو compileSdk أو اعتماديات المشروع.

### 8.2 التشخيص والإصلاح

- CI السابق [47809337737](https://github.com/SACM871/SAMASSVOD/actions/runs/47809337737) أظهر 196 اختباراً مع فشل واحد في `SettingsActivityLifecycleTest`.
- تمت مراجعة HTML test report داخل Artifact السابق، وأظهر stack trace:
  `NoSuchMethodError: MainActivity.getSystemService(java.lang.Class)` في `MainActivity.registerNetworkCallback(MainActivity.kt:67)` أثناء `onCreate`.
- السبب كان تشغيل Robolectric Activity على SDK افتراضي أقدم لا يوفر API المستخدم؛ لم يكن خللاً في SettingsRepository أو تفضيلات التطبيق.
- الإصلاح اقتصر على ضبط SDK للاختبار إلى API 35، دون تغيير كود الإنتاج أو الاعتماديات.

### 8.3 Commits وCI النهائي

- `c5f204ae51dd1aa1dfea233d6bf62320c8ef1690` — توسعة اختبارات SettingsRepository.
- `3efb4d3c871e3247ab4d2b7a298ee820dea5b53b` — إضافة اختبار Settings Activity lifecycle.
- `6f5d09f68244ddd8191769347ca1158af47712f9` — ضبط Robolectric SDK للاختبار إلى API 35.
- **آخر HEAD للكود الذي اجتاز CI:** `6f5d09f68244ddd8191769347ca1158af47712f9`.
- بعد commit الكود الذي اجتاز CI، أُجريت تحديثات توثيقية فقط على التقرير؛ لم يتغير كود التطبيق أو الاختبارات بعد CI الناجح.
- **CI النهائي:** [47811284034](https://github.com/SACM871/SAMASSVOD/actions/runs/47811284034) — `success`.
- **Android Lint:** PASS.
- **Unit Tests:** 196 tests completed, 0 failures, 0 skipped.
- **SettingsActivityLifecycleTest:** PASS في التقرير النهائي.
- **Debug APK:** PASS، وتم رفع Artifact.
- **Artifact:** `samavod-debug-a6f238633eda90052e4e6b8f9244e27bddb49984`.
- **Artifact ID:** `16055434805` — الحجم 3,709,687 bytes.
- **Signed Release APK:** skipped في PR workflow؛ لم يُنفذ بناء Release.

### 8.4 المراجعة الذاتية والحالة

- تمت مراجعة ملفي الاختبار بعد التعديل والتأكد من وجود `@Config(sdk = [35])` على اختبار دورة الحياة.
- قائمة ملفات PR #80 المتغيرة تتضمن ملفي الاختبار الجديد/الموسع وهذا التقرير، إلى جانب ملفات Prompt 16 الأصلية؛ لم يتغير أي ملف إنتاج في متابعة AI-007.
- لا يوجد اختبار جهاز Android حقيقي أو OpenList حي أو اختبار ترقية ميداني؛ تبقى هذه أعمال QA النهائية ولا يدعي هذا التقرير إنجازها.
- PR #80 لا يزال OPEN وغير مدمج، ولم يتم تعديل main أو دمج أي فرع.
- **حالة التقرير: `SUBMITTED` فقط** — بانتظار مراجعة سالم وقراره. لا يبدأ Prompt 17 ولا تُعتمد المهمة ذاتياً من علي.


## ملحق مطابقة main الحالي — 2026-12-08 (Current-main reconciliation addendum — 2026-12-08)

The current-main integration branch is based on `37cc5d06b3c53fda67fa376aaf438b93b57763ed`, not the older PR #80 base. During reconciliation, current main was found to contain an existing automatic-backup-after-full-scan flow and its user-facing control in the Backup & restore screen. That behavior is preserved in the integration; the Settings page does not duplicate the control. No removal of the existing automatic-backup flow is included in the current-main port.

The current-main port also preserves later Movies/Series, Help Center, Analytics request-gating, scan recovery, and background backup work. Final acceptance is pending exact-head CI and independent review.
