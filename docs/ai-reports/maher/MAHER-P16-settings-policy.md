# MAHER-P16 — Prompt 16 Settings policy layer (بنود 134–138، شريحة سياسة/تخزين فقط)

- **الفرع:** `ai/maher/prompt-16-settings-policy`
- **الأساس:** `main` عند `a80c07b` (كما سلّمه المنسق)
- **النطاق المنفذ:** طبقة `SettingsRepository`/`SettingsPolicy` المستقلة والمستهلكون غير المرتبطين بالواجهة فقط.
- **قاعدة صارمة محترمة:** لم يُلمس `MainActivity.kt` نهائياً. لا دمج، لا rebase، لا force-push، لا أي كتابة GitHub في هذه الشريحة (المنسق ماهر يتولى push/PR).
- **الحالة:** `SUBMITTED` للمراجعة. هذا التقرير لا يدّعي اكتمال واجهة الإعدادات ولا تأثير الشاشات؛ بند 139 واختبار الجهاز/التأثير الفعلي يبقيان لـ Prompt 17.

## 1. ما وُجد أصلاً (لم يُعد بناؤه)

- بند 134: `ThemeMode.SYSTEM` موجود أصلاً مع خيار «النظام» في الواجهة، ومزامنة `uiMode`، ومفتاح `dark` القديم للتوافق الرجعي. لم يتغير سلوكه؛ أضيف فقط تطبيع المسافات/حالة الأحرف عند قراءة القيمة المخزنة.
- بند 135 جزئياً: List/Grid، الفرز (`name/date/size/type`) واتجاهه، إظهار الحجم وتاريخ التعديل، حجم الصفحة، أحجام النص/الأيقونات — كلها موجودة ومستمرة.
- بند 136 جزئياً: `CacheManager` منفصل في `samavod_cache` مع قياس الحجم ومسح مقصور عليه (لا يمس الحسابات/الإعدادات)، وTTL افتراضي 120 ثانية.
- بند 137 جزئياً: مفتاح رئيسي `operation_notifications`، جدولة نسخ احتياطي يومية/أسبوعية (`scheduled_backup_interval`)، و`auto_backup_after_full`.
- بند 138 جزئياً: الرموز في `SecureStore` المشفر، وتنقيح الأسرار في `AppLog.redact`، وعدم عرض كلمات المرور/الرموز.

## 2. الفجوات المثبتة التي عولجت في طبقة السياسة/التخزين

| البند | الفجوة المثبتة | المعالجة |
|---|---|---|
| 135 | لا سياسة لصيغة التاريخ؛ «المجلدات أولاً» مثبتة في `RemoteEntrySorter` دون إعداد؛ قيم مخزنة مثل `" DATE "` تسقط للافتراضي | `DateFormatPreference` (`system/iso/relative`، افتراضي `system`) + مفتاح `file_date_format`؛ `file_folders_first` (افتراضي `true` = السلوك الحالي) ومدخل `foldersFirst` في `RemoteEntrySorter.sort`؛ تطبيع trim/lowercase للثيم/اللغة/الفرز |
| 136 | لا مفتاح تفعيل/تعطيل Cache ولا TTL قابل للضبط؛ TTL صريح سالب/ضخم يسبب انتهاءً فورياً أو overflow في `expires`؛ لا سياسة شبكة للتنزيلات | `cache_enabled` (افتراضي `true`) و`cache_ttl_minutes` (افتراضي 2 = 120 ثانية الحالية، محصور 1..1440) ويربطهما `CacheManager` فعلياً: التعطيل تجاوز قراءة/كتابة دون حذف الإدخالات؛ حصر أي TTL صريح بين دقيقة و24 ساعة؛ `DownloadNetworkPolicy` (`any/unmetered_only`، افتراضي `any`) + مفتاح `download_network_policy` كسياسة مخزنة فقط (المستهلك في مسار التنزيل داخل `MainActivity` مؤجل) |
| 137 | إشعارات العمليات مفتاح واحد فقط (لا فصل تقدم/اكتمال/فشل)؛ فترتا الخلفية والنسخ بعد الفحص خارج المستودع وبقيم خام | مفاتيح `operation_notification_progress/completion/failure` (افتراضي `true` = السلوك الحالي عند تفعيل الرئيسي) وسياسة `SettingsPolicy.shouldNotifyOperation` يستهلكها `OperationNotifications` فعلياً؛ إظهار `scheduled_backup_interval` و`auto_backup_after_full` عبر المستودع دون تغيير المفتاح/الافتراضي، مع تحقق أن الفترة إما 0 أو يومية أو أسبوعية فقط، وsetter الفترة يفوّض إلى `BackupScheduler.setInterval` حتى لا تنفصل التفضيلات عن تسجيل `JobScheduler` |
| 138 | لا مفاتيح خصوصية/سلوك مخزنة (سجل حديث، سجلات تشخيصية، تأكيد قبل الحذف) | مفاتيح `recent_history_enabled` و`diagnostic_logging_enabled` و`confirm_before_delete` (كلها افتراضي `true` = السلوك الحالي) مع getters/setters آمنة؛ ربط المستهلكين (Recent في `ScanDatabase`/`MainActivity`، `AppLog`، حوارات الحذف) مؤجل وموثق أدناه — لا تُعرض أي واجهة لها في هذه الشريحة حتى لا تكون خيارات شكلية |
| 134–138 | قراءات `SharedPreferences` المكتوبة النوع ترمي `ClassCastException` إذا خُزن نوع خاطئ (تلف/استعادة)، فتسقط قراءة كل الإعدادات | قراءات آمنة عبر فحص نوع صريح: النوع الخاطئ يعود للافتراضي الآمن، والأرقام المخزنة بنوع رقمي آخر تُحوّل (`Number`) |
| 136–138 | المفاتيح الجديدة لن تدخل النسخ الاحتياطي/الاستعادة | أضيفت إلى whitelist في `BackupManager` (تصدير واستعادة وrollback) مع تطبيع كل قيمة عبر `SettingsPolicy` عند الاستعادة؛ النسخ القديمة دون المفاتيح تستعيد الافتراضيات كما قبل |

كل المفاتيح الموجودة سابقاً بقيت بأسمائها وافتراضياتها دون تغيير؛ الإضافات مفاتيح جديدة فقط، فالتوافق الرجعي محفوظ عند الترقية والرجوع لإصدار أقدم (المفاتيح غير المعروفة تُتجاهل).

## 3. الملفات المعدلة

- `app/src/main/java/com/samavod/vod/SettingsRepository.kt` — enums وسياسات تحقق/حصر، حقول `AppSettings` الجديدة بافتراضيات حافظة للسلوك، قراءات آمنة النوع، getters/setters.
- `app/src/main/java/com/samavod/vod/CacheManager.kt` — احترام `cache_enabled` وTTL المضبوط، حصر TTL الصريح.
- `app/src/main/java/com/samavod/vod/OperationNotifications.kt` — بوابة فئات الإشعارات عبر المستودع/السياسة بدل قراءة خام.
- `app/src/main/java/com/samavod/vod/RemoteEntrySorter.kt` — مدخل `foldersFirst` (افتراضي `true`).
- `app/src/main/java/com/samavod/vod/BackupManager.kt` — whitelist واستعادة مطبّعة للمفاتيح الجديدة.
- اختبارات: `SettingsPolicyTest.kt`، `SettingsRepositoryTest.kt`، `CacheManagerTest.kt`، `RemoteEntrySorterTest.kt`.
- هذا التقرير: `docs/ai-reports/maher/MAHER-P16-settings-policy.md`.
- `MainActivity.kt`: **غير معدّل**.

## 4. الاختبارات

أضيفت/وُسعت اختبارات وحدة تغطي: تطبيع المسافات/الأحرف، رفض قيم التاريخ/شبكة التنزيل غير المدعومة، حصر TTL وفترات الخلفية، فئات الإشعارات مع المفتاح الرئيسي، الافتراضيات الحافظة للسلوك، استمرار كل المفاتيح الجديدة عبر إعادة إنشاء المستودع، القيم غير الصالحة، القيم خاطئة النوع دون استثناء، تحويل الأرقام، تجاوز Cache عند التعطيل دون حذف، حصر TTL الصريح دون overflow، وإيقاف «المجلدات أولاً» دون تغيير الافتراضي.

- **التشغيل المحلي: `NOT_RUN`.** بيئة التنفيذ لا تحتوي JDK ولا Android SDK ولا `gradlew` (`java: command not found`)، فلم تُشغّل `testDebugUnitTest` محلياً ولا يُدّعى نجاحها.
- المنفذ محلياً فقط: `git diff --check` نظيف، ومراجعة ثابتة للـdiff والمراجع (لا مراجع مكسورة ظاهرة، ولا تعديل على `MainActivity.kt`).
- المطلوب من المنسق: CI على exact HEAD (Lint + Unit/Robolectric + Debug APK) قبل أي قبول.

## 5. المؤجل صراحة (بسبب قاعدة عدم لمس MainActivity وبند 139)

1. واجهة الإعدادات لأي مفتاح جديد (صيغة التاريخ، المجلدات أولاً، Cache/TTL، شبكة التنزيل، فئات الإشعارات، الخصوصية/السلوك) — الشاشة داخل `MainActivity.kt`.
2. تمرير `foldersFirst` و`dateFormat` من الإعدادات إلى عارض الملفات فعلياً.
3. إنفاذ `download_network_policy` في مسار التنزيل، وربط `recent_history_enabled` بتسجيل Recent، و`diagnostic_logging_enabled` بـ `AppLog`، و`confirm_before_delete` بحوارات الحذف.
4. بند 139: اختبار حفظ/استعادة/تأثير الإعدادات على الشاشات وجهاز فعلي وOpenList حي — Prompt 17، `NOT_RUN`.
5. لا يُعلن اكتمال بنود 135–138 كميزات مستخدم؛ المنجز هو طبقة السياسة/التخزين والربط غير الواجهي المذكور فقط.

## 6. مخاطر وملاحظات مراجعة

- تعطيل Cache تجاوز فقط ولا يمسح الإدخالات؛ إعادة التفعيل تعيد قراءتها إن لم تنتهِ صلاحيتها. المسح الصريح يبقى وظيفة `CacheManager.clear()` الحالية.
- فئات الإشعارات لا تعمل إلا مع المفتاح الرئيسي؛ الافتراضيات تحفظ السلوك الحالي تماماً.
- setter فترة النسخ المجدول قد يعيد `false` من `BackupScheduler` عند غياب `JobScheduler`؛ القيمة المطبّعة تُحفظ رغم ذلك وفق سلوك `BackupScheduler.setInterval` الحالي.
- لا تغيير على OpenList API أو المصادقة أو مخطط SQLite أو التوقيع أو `applicationId`.
