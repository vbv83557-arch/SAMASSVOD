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
