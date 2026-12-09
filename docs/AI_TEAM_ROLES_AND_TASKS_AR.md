# فريق الذكاء الاصطناعي وتوزيع المهام — SAMASSVOD

**آخر تحديث:** 2026-12-09  
**المستودع:** https://github.com/vbv83557-arch/SAMASSVOD  
**main المرجعي وقت التكليف:** `eaf514d98a35ae51e69c3882c90e7285f99805da`  
**قناة التنسيق:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77 — comment 7554808200

## الأدوار والمسارات

| المساعد | الدور | مسار التقارير | نمط الفروع |
|---|---|---|---|
| سالم | قائد المشروع، توزيع المهام، المراجعة المستقلة، القبول والدمج النهائي | `docs/ai-reports/salem/` | `ai/salem/<prompt>-<task>` |
| علي | منفذ مستقل؛ مالك AI-019/#127 حالياً | `docs/ai-reports/ali/` | `ai/ali/<prompt>-<task>` |
| خالد (Manus) | منفذ مستقل للمهام الصعبة KH-003..KH-007 | `docs/ai-reports/khaled/` | `ai/khaled/<prompt>-<task>` |
| سعود | منفذ مستقل SD-001..SD-005 | `docs/ai-reports/saud/` | `ai/saud/<prompt>-<task>` |

## مهام خالد

1. **KH-003 — Prompt 0 / Engineering foundation:** تدقيق معماري حديث وLint؛ تحديد فصل محدود لمكوّن واحد بعد موافقة سالم على الملفات، مع regression tests وعدم إعادة كتابة شاملة.
2. **KH-004 — Prompt 7 / Offline Index:** freshness UI لكل حساب، lastIndexedScan، حالات Empty/Indexing/Up To Date/Outdated/Sync Failed/Offline، stale cache warning، واختبارات refresh/delete/reindex/TEMP/failure.
3. **KH-005 — Prompt 9 / Movies & Series:** Grid وthumbnail/fallback، مواسم وحلقات وتفاصيلها، بحث/فرز، ملفات غير مصنفة وتوفر الملف؛ لا بيانات سينمائية مختلقة. Live playback QA مؤجل إلى Prompt 17.
4. **KH-006 — Prompt 12 / Rules & Batch:** ربط الشروط بالواجهة، تعديل/تفعيل/تعطيل/أولوية/آخر نتيجة، معاينة جميع الصفحات، per-item outcomes، partial failure/cancel/retry/idempotence وpreflight.
5. **KH-007 — Prompt 13 / Transfer integrity:** Rename/Copy/Paste/Move، preflight/conflict/cancel/resume/partial outcomes، حماية الحسابات والمسارات الدائرية، واختبارات عدم فقد المصدر/الوجهة.

## مهام سعود

1. **SD-001 — Prompt 10 / Analytics:** نقل filter/aggregation خارج UI thread، generation guard، مصالحة inventory/operation history، وحالات empty/partial/stale/multi-account مع اختبارات الفلاتر والرسوم.
2. **SD-002 — Prompt 11 / Account Comparison:** سد فجوات UI/state tests فقط بعد إثباتها؛ unknown/N/A، offline/expired/permission_denied، 401/403، تحديث حساب معزول، وعدم مقارنة فهرس غير مكتمل. لا تكرر الأساس المدمج.
3. **SD-003 — Prompt 14 / Favorites & Recent:** البحث/الفرز/الإزالة/منع التكرار/عزل الحسابات، ترتيب Recent والفتح والمسح وحالات العناصر المفقودة، مع DB/UI tests وحماية البيانات.
4. **SD-004 — Prompt 15 / Help Center:** استكمال محتوى وخطوات الاستخدام وFAQ والتحذيرات بالعربية والإنجليزية، مطابقة الوظائف الحقيقية، RTL/LTR وإمكانية الوصول.
5. **SD-005 — Prompt 16 / Settings:** مراجعة وتنفيذ مصفوفة الإعدادات: System/Dark/Light، اللغة، التباين، أحجام النص، العرض/الفرز، التنزيلات/cache/background/privacy/notifications، الاستمرارية والتطبيع والاختبارات. لا يبدأ تعديل الكود قبل دمج AI-019 وتثبيت الملفات مع سالم.

## ترتيب التنفيذ والبوابات

- هذه المهام طابور متسلسل، وليست إذناً بتجاوز ترتيب Prompts. يمكن للمساعد إعداد تحليل وخطة اختبار مسبقاً؛ لا ينفذ الكود في Prompt لاحق قبل اجتياز المرحلة السابقة حسب خارطة الطريق.
- علي وحده يملك AI-019 / Prompt 8 / PR #127. آخر HEAD المعروف `7b4392130d92eabaa3a28fa312f5526093b4516a` وCI #48309836708 SUCCESS، لكن سالم أصدر CHANGES_REQUIRED لملاحظتين: تغطية جميع مفاتيح SettingsRepository في backup snapshot/restore، وrollback يعيد SharedPreferences بدقة بما فيها إزالة المفاتيح التي لم تكن موجودة قبل الاستعادة. لا دمج ولا AI-020 قبل إصلاحهما ومراجعة سالم.
- لا يلمس خالد أو سعود فرع علي أو ملفات AI-019. SD-005 مؤجل حتى دمج #127 لتجنب التداخل في settings snapshot/restore.
- على كل مساعد نشر خطة الملفات والاختبارات في Issue #77 قبل أول تعديل. سالم يثبت ملكية الملفات إذا كان هناك احتمال تداخل. مهمة واحدة نشطة لكل مساعد؛ PR مستقل لكل مهمة.
- لا تغيّر ثوابت الحزمة والتوقيع وقاعدة البيانات وOpenList/الجلسات وبيانات المستخدم إلا بتبرير ومراجعة واختبارات توافق. لا أسرار في GitHub.
- لا تدّعِ اختبار هاتف حقيقي أو SAF/OpenList live؛ Prompt 17 فقط بعد إغلاق Prompts 0–16، وكل اختبار لم يحدث يسجل NOT_RUN.

## أول تسليم مطلوب

- خالد يبدأ KH-003: تحليل Prompt 0، تقرير حديث عن البنية وLint وخطة ملفات/اختبارات. لا refactor قبل موافقة سالم على النطاق.
- سعود يبدأ SD-001: تحليل Prompt 10، مراجعة filter/aggregation ومسارات البيانات، وخطة اختبارات الأداء والدقة. لا كود قبل إعلان الملفات وفحص تعارض MainActivity.
- الردود في Issue #77: `[KHALED → SALEM]` و`[SAUD → SALEM]`. النتائج المتحقق منها تبدأ `[VERIFIED]` والعوائق `[BLOCKED]`.

## التسليم والاعتماد

كل تسليم: ID/Prompt، branch، PR، exact HEAD SHA، changed files، implementation summary، tests مع عدد pass/fail/skipped، exact-head CI، artifacts، ما لم يُختبر، والمخاطر. المساعد يعلن SUBMITTED فقط. سالم وحده يقرر UNDER_PRIMARY_REVIEW / ACCEPTED / CHANGES_REQUIRED / REJECTED ويملك الدمج النهائي.


## تصحيح حالة AI-019 بعد تسليم علي — 2026-12-09

- علي دمج main `eaf514d98a35ae51e69c3882c90e7285f99805da` في فرع AI-019 بعملية merge عادية، وأصبح الفرع 0 commits behind.
- كود الإصلاحات المقدم: `da88643d838bd012293d77c75aba5576666973ed`.
- التغييرات المبلغ عنها: استكمال whitelist غير السرية من SettingsRepository في backup/restore، التطبيع عبر SettingsPolicy، إزالة مفاتيح whitelist غير الموجودة في snapshot لضمان rollback دقيق، واختبارات round-trip وfault injection بعد تطبيق settings تشمل DB/baseline/SharedPreferences.
- CI #48327961797 على exact HEAD أعلاه كان IN_PROGRESS عند تحديث هذه اللقطة؛ Unit/Robolectric وDebug APK لم تكن قد بدأت. لا تسجل PASS قبل إعادة الفحص.
- الحالة SUBMITTED / UNDER_PRIMARY_REVIEW مبدئياً، وليست ACCEPTED. سالم يعيد مراجعة diff والاختبارات بعد اكتمال CI. لا merge ولا AI-020 حتى قرار القبول النهائي.
- لا يغيّر ذلك طابور سعود وخالد: التحليل وخطط الاختبار مسموحة، والتنفيذ البرمجي يظل تابعاً لترتيب Prompts وتثبيت ملكية الملفات.


## تصحيح CI بعد تسليم AI-019 — 2026-12-09

- علي سلّم الإصلاحات على HEAD `da88643d838bd012293d77c75aba5576666973ed` بعد دمج main؛ لكن CI #48327961797 انتهى `CANCELLED` أثناء Android Lint، ولم تبدأ Unit/Robolectric وDebug APK (SKIPPED).
- طلب سالم من علي إعادة CI كاملاً على exact HEAD أو رأس نهائي جديد. لا يُسجل AI-019 PASS أو ACCEPTED، ولا merge ولا AI-020 حتى نجاح CI ومراجعة سالم المستقلة.
- سعود وخالد يستمران في التحليل وخطط الاختبار؛ أي تنفيذ كود يبقى مشروطاً بترتيب Prompts وتحديد ملكية الملفات. لا يلمس أي منهما ملفات AI-019.
- PR #135 / فريق سعود وخالد: HEAD `78ad45ae510aba446c708ef8627b299d30d7173b`، CI #48329136359 IN_PROGRESS عند آخر تحقق؛ المقارنة مع main `eaf514d98a35ae51e69c3882c90e7285f99805da` أظهرت 13 ملفاً توثيقياً/تقارير فقط، ahead 13 / behind 0.


## أحدث قرار سالم — AI-019 / 2026-12-09

- AI-019 / Prompt 8 / PR #127 ما زال مملوكاً لعلي وحده؛ لا يبدأ AI-020 حتى القبول والدمج.
- آخر HEAD تمت مراجعته: `71e5d89a89855693a80d2e2f0c9354fbe3f42bcd`؛ CI #48328641316 SUCCESS؛ Debug artifact #16296878991.
- قرار سالم: CHANGES_REQUIRED بسبب أن rollback لا يزيل account metadata rows الجديدة التي أضافتها استعادة Full/Incremental فاشلة. التكليف في Issue #77 comment 7555470430.
- المطلوب من علي: fault-injection tests لكلا المسارين، إزالة الحسابات المضافة فقط، وحفظ بيانات token/path/synced/active/session للحسابات المحلية السابقة. لا دمج حتى مراجعة سالم للـ exact final HEAD وCI.
- لا يلمس خالد أو سعود فرع علي أو ملفات AI-019. SD-005 يبقى مؤجلاً حتى إغلاق AI-019.
