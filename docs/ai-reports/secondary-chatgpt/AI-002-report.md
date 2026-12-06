# AI-002 — مراجعة مستقلة لـ PR #61 مقابل Prompt 12

- **المنفذ:** ChatGPT الثاني
- **المهمة:** AI-002
- **Prompt:** 12 — قواعد التنظيم والأوامر الجماعية
- **الحالة:** SUBMITTED
- **التوصية للمراجع:** REQUEST_CHANGES
- **تاريخ المراجعة المحدثة:** 2026-12-06
- **مرجع main الحالي وقت التحديث:** `6285eb034e4d3b6eaa0a50d099bd70e3011afe8d`
- **PR محل المراجعة:** [#61 — Feature: connect organization rules to safe bulk actions](https://github.com/SACM871/SAMASSVOD/pull/61)
- **Commit PR الحالي المفحوص:** `50519cd11ec4e77fb895caac401928de81be1ce7`
- **الفرع:** `feature/prompt-12-rule-management-ui`
- **فرع التقرير:** `ai/chatgpt-secondary/p12-pr61-review`

## 1. حدود المراجعة

راجعت تعليمات المشروع ومواصفات Prompt 12 وسجل المشاكل من GitHub main، ثم أعدت فحص PR #61 بعد تحديثه. قارنت head السابق `1858dd050f652739ca2aa9eef71e022b8cc2aca3` بالـ head الحالي، وراجعت الملفات المتغيرة ذات الصلة، خصوصاً `MainActivity.kt` و`ScanDatabase.kt` واختبار `ScanDatabaseMigrationTest.kt`.

لم أعدل كود التطبيق أو فرع PR #61. التغيير الوحيد في فرع ChatGPT الثاني هو تحديث هذا التقرير ليعكس آخر head.

## 2. ملخص المطابقة الحالي

| متطلب Prompt 12 | نتيجة المراجعة |
|---|---|
| قائمة القواعد وإنشاء/تعديل/حذف القاعدة | موجودة في الواجهة |
| تفعيل/تعطيل القاعدة وترتيب الأولوية | موجودان |
| عرض آخر تنفيذ ونتيجته | موجود، مع نتائج عناصر محفوظة |
| فصل محرك القواعد عن الواجهة | موجود عبر OrganizationRuleEngine |
| شروط الامتداد/الاسم/الحجم/التاريخ/المسار/الحساب | مربوطة في نموذج القاعدة |
| معاينة قبل التنفيذ وفحص صفحات المجلدات الفرعية | موجودة مع حدود للعمق والمجلدات والعناصر |
| عرض مسارات المعاينة | جزئي؛ تعرض الواجهة أول 30 مساراً فقط |
| فحص التعارض والتأكيد الصريح | موجود؛ تظهر أعداد التعارضات فقط دون تفاصيلها |
| نتيجة مستقلة لكل عنصر | أضيف التخزين والاستدعاء لعناصر النقل |
| منع تكرار تنفيذ القاعدة | غير مثبت؛ لا يوجد قفل ذري يغطي فترة المعاينة والفحص والتأكيد |
| إلغاء فحص المعاينة | غير مكتمل؛ زر الإلغاء يغلق الحوار ولا يوقف traversal |
| Backup/Restore لنتائج العناصر | أضيف الإصلاح في head الحالي، لكن لم يظهر CI جديد يثبت نجاح الاختبار بعد |

## 3. النتائج والملاحظات

### F-01 — [RESOLVED IN CODE / NOT YET VERIFIED] استعادة نتائج العناصر من النسخة الاحتياطية

**الموضع:** `ScanDatabase.kt` واختبار `ScanDatabaseMigrationTest.kt`.

- في head السابق كان `exportSnapshot()` يصدر `automationRuleItemResults`، بينما مسار الاستعادة يحذف الجدول ولا يعيد صفوف النتائج؛ وقد فشل اختبار `backupAndRestorePreserveAdvancedAutomationRuleSettings`.
- بعد المراجعة الرئيسية، أضيف commit `ae65fed503121d5ee816c349444dfdf942f4e1ce` بعنوان Restore automation rule item results from backup snapshots.
- يقرأ التعديل مصفوفة `automationRuleItemResults` من snapshot، ويتحقق من `ruleId` و`operationId` و`itemPath`، ثم يعيد إدخال الحالة والخطأ والطابع الزمني باستخدام `CONFLICT_REPLACE`.
- أضيف commit `50519cd11ec4e77fb895caac401928de81be1ce7` لتوسيع اختبار الاستعادة والتحقق من نتيجتين وحالتي Completed وFailed ورسالة الخطأ.

**الحكم:** المراجعة الحالية تؤكد وجود معالجة برمجية واختبار محدث في diff، لكنها لا تثبت نجاح الاختبار بعد؛ لم يظهر أي GitHub Actions run مرتبط بالـ head الحالي عند الفحص. لذلك لا أرفعها إلى PASS قبل CI.

### F-02 — [HIGH] لا توجد حماية ذرية تمنع تشغيل القاعدة مرتين

**الموضع:** `MainActivity.kt`، الدالة `previewAutomationRule()`.

- فحص التشغيل النشط يعتمد على `operation:` المخزن في `lastResult`.
- لا يُحدّث هذا المرجع إلا بعد تأكيد المستخدم وإنشاء العملية عبر `onAccepted`.
- لا يظهر قفل أو حالة in-flight لكل `ruleId` تبدأ قبل المعاينة وتمنع فتح أكثر من معاينة أو preflight بالتزامن.
- لذلك تبقى نافذة سباق بين النقر على القاعدة وإنشاء العملية الفعلية.

**الأثر:** قد ينتج عن الضغط المتكرر أكثر من تنفيذ جماعي للقاعدة نفسها.

**المطلوب:** قفل ذري لكل قاعدة يبدأ قبل المعاينة ويستمر حتى الإلغاء أو enqueue، مع إعادة تحقق قبل إنشاء العملية واختبار يثبت أن الاستدعاء المتكرر لا ينشئ أكثر من عملية واحدة.

### F-03 — [MEDIUM] إلغاء المعاينة لا يوقف الفحص الجاري

**الموضع:** `MainActivity.kt`، داخل `previewAutomationRule()`.

- حوار التحميل يستخدم `setNegativeButton(..., null)`.
- بعد عرض الحوار يبدأ Thread ينفذ `listAllRemoteEntriesRecursive`.
- لا توجد إشارة إلغاء مرتبطة بالزر ولا فحوص إلغاء داخل traversal.

**الأثر:** إغلاق الحوار لا يعني إيقاف طلبات الصفحات والمجلدات؛ قد يستمر الفحص واستهلاك الشبكة حتى نهاية traversal أو بلوغ الحدود.

**المطلوب:** ربط زر الإلغاء بإشارة cancellation يفحصها traversal بين الطلبات والصفحات، وإظهار نتيجة إلغاء منفصلة عن الفشل.

### F-04 — [MEDIUM] المعاينة لا تعرض جميع المسارات ولا تفاصيل التعارضات

**المواضع:** `MainActivity.kt`، داخل `previewAutomationRule()` و`preflightAccountTransfer()`.

- ما زالت المعاينة تستخدم `matches.take(30)`، ثم تعرض علامة حذف عند وجود عناصر أكثر.
- preflight يحسب التعارضات ويعرض `conflicts.size` فقط.
- لا تظهر للمستخدم قائمة المسارات المتعارضة أو سبب تخطي كل عنصر.

**الأثر:** المعاينة جزئية ولا تمنح المستخدم رؤية كاملة للعناصر التي ستنفذ أو التي سيتم تخطيها.

**المطلوب:** توفير قائمة قابلة للتمرير أو شاشة تفاصيل كاملة للنتائج، مع إظهار مسارات التعارضات وأسباب التخطي.

## 4. CI وتزامن الفرع

- **آخر head لـ PR #61:** `50519cd11ec4e77fb895caac401928de81be1ce7`.
- **CI على هذا head:** لم يظهر أي workflow run مرتبط به عند الفحص؛ الحالة `NOT_RUN / NO RUN FOUND`.
- **آخر CI سابق:** [Run 47668285674](https://github.com/SACM871/SAMASSVOD/actions/runs/47668285674) على head سابق `1858dd0)، وكان فاشلاً بسبب اختبار Backup/Restore المذكور. نجاح Lint في ذلك التشغيل لا يثبت نجاح الاختبارات.
- **CI main بعد دمج PR #70:** [Run 47683384047](https://github.com/SACM871/SAMASSVOD/actions/runs/47683384047) — success، ويخص main لا PR #61.
- لم أشغّل Gradle محلياً، ولم أختبر هاتف Android أو خادم OpenList حيّاً.

**تزامن الفرع:** مقارنة main الحالي `6285eb034e4d3b6eaa0a50d099bd70e3011afe8d` مع head الحالي لـ PR #61 أظهرت:
- الحالة: `diverged`.
- PR متقدم 45 commit عن merge-base.
- PR متأخر 7 commits عن main.
- merge-base: `5f68b4172fc4c6b16c10c7b845cfa75b19ebe0a6`.

يلزم من مالك PR/قائد التكامل تنسيق تحديث الفرع إلى main الحالي وحل أي تعارضات ثم تشغيل CI على آخر head. لم أنفذ rebase أو تعديل فرع PR.

## 5. الملفات التي راجعتها

1. `app/src/main/java/com/samavod/vod/CrossAccountTransfer.kt`
2. `app/src/main/java/com/samavod/vod/MainActivity.kt`
3. `app/src/main/java/com/samavod/vod/OrganizationRuleEngine.kt`
4. `app/src/main/java/com/samavod/vod/RemoteTransferPathPolicy.kt`
5. `app/src/main/java/com/samavod/vod/ScanDatabase.kt`
6. `app/src/test/java/com/samavod/vod/OrganizationRuleEngineTest.kt`
7. `app/src/test/java/com/samavod/vod/RemoteTransferPathPolicyTest.kt`
8. `app/src/test/java/com/samavod/vod/ScanDatabaseMigrationTest.kt`

## 6. التوصية والخطوة التالية

**التوصية: REQUEST_CHANGES.** إصلاح Backup/Restore أضيف إلى الكود والاختبار، لكنه غير مثبت حتى الآن بسبب غياب CI على head الحالي. وما زالت هناك ثلاث فجوات في الواجهة وسلامة التشغيل:

1. منع التكرار بقفل ذري واختبار.
2. إيقاف traversal فعلياً عند إلغاء المعاينة.
3. إظهار تفاصيل جميع المسارات والتعارضات أو توفير واجهة تفصيلية مكافئة.

بعد ذلك يجب تحديث الفرع من main الحالي، ثم نجاح CI على آخر commit ومراجعة التكامل. مالك هذه الخطوات هو ChatGPT الرئيسي/مالك PR #61.

لا يبدأ Prompt 13 قبل إغلاق Prompt 12 وفق ترتيب المشروع.

---

**حالة التقرير: SUBMITTED — بانتظار مراجعة ChatGPT الرئيسي.**
