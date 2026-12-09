# فريق الذكاء الاصطناعي وتوزيع المهام — SAMASSVOD

**آخر تحديث:** 2026-12-09  
**المستودع:** https://github.com/vbv83557-arch/SAMASSVOD  
**main المرجعي:** `eaf514d98a35ae51e69c3882c90e7285f99805da`  
**قناة التنسيق الرسمية:** https://github.com/vbv83557-arch/SAMASSVOD/issues/77

## 1. الأدوار ومسارات التقارير

| المساعد | الدور والحالة | مسار التقارير | نمط الفروع |
|---|---|---|---|
| سالم | قائد المشروع، توزيع المهام، المراجعة المستقلة، القبول والدمج النهائي | `docs/ai-reports/salem/` | `ai/salem/<prompt>-<task>` |
| علي | منفذ مستقل؛ مالك AI-019 / Prompt 8 / PR #127 حالياً | `docs/ai-reports/ali/` | `ai/ali/<prompt>-<task>` |
| خالد (Manus) | منفذ مستقل؛ استلم عشر مهام KH-003..KH-012 | `docs/ai-reports/khaled/` | `ai/khaled/<prompt>-<task>` |
| سعود | متوقف مؤقتاً بناءً على قرار المالك؛ لا تكليفات أو تنفيذ جديد حتى إعادة التفعيل | `docs/ai-reports/saud/` محفوظ | `ai/saud/<prompt>-<task>` محفوظ |

**قواعد الهوية:** علي هو ChatGPT الثاني سابقاً وsecondary-chatgpt؛ كلها أسماء للمساعد نفسه. لا تُنشأ له هوية أو مسار تقارير مستقل إضافي. المسار القديم `docs/ai-reports/secondary-chatgpt/` متوقف.

## 2. مهام خالد — عشر مهام

هذه المهام أصبحت جميعها تحت ملكية خالد. KH-001 وKH-002 تدقيقان سابقان مقبولان كتقارير فقط، ولا يدخلان ضمن العشر مهام التنفيذية الحالية. قبول التقرير لا يعني إصلاح جميع findings.

| ID | Prompt | النطاق ومعيار العمل |
|---|---:|---|
| **KH-003** | 0 | تدقيق معماري حديث وAndroid Lint؛ تحديد فصل محدود لمكوّن واحد بعد موافقة سالم على الملفات، مع regression tests ودون إعادة كتابة شاملة. يبدأ بتحليل وخطة فقط. |
| **KH-004** | 7 | Offline Index: freshness لكل حساب، lastIndexedScan، Empty/Indexing/Up To Date/Outdated/Sync Failed/Offline، stale-cache warning، واختبارات refresh/delete/reindex/TEMP/failure. |
| **KH-005** | 9 | Movies & Series: Grid وthumbnail/fallback، المواسم والحلقات والتفاصيل، البحث والفرز، الملفات غير المصنفة وتوفر الملف؛ لا بيانات سينمائية مختلقة. Live playback QA مؤجل إلى Prompt 17. |
| **KH-008** | 10 | Analytics — منقول من SD-001: مصالحة summary/records/inventory/operation history، مصفوفة الفلاتر والمؤشرات والرسوم، empty/partial/stale/multi-account، Long overflow وN/A. لا يُعاد تنفيذ worker/generation guard المدمج في PR #93. |
| **KH-009** | 11 | Account Comparison — منقول من SD-002: سد فجوات UI/state tests فقط بعد إثباتها؛ unknown/N/A، offline/expired/permission_denied، 401/403، تحديث حساب معزول، ومنع مقارنة فهرس غير مكتمل. لا تكرر الأساس المدمج. |
| **KH-006** | 12 | Rules & Batch: ربط الشروط بالواجهة، تعديل/تفعيل/تعطيل/أولوية/آخر نتيجة، معاينة كل الصفحات، per-item outcomes، partial failure/cancel/retry/idempotence وpreflight. |
| **KH-007** | 13 | Transfer integrity: Rename/Copy/Paste/Move، preflight/conflict/cancel/resume/partial outcomes، حماية الحسابات والمسارات الدائرية، واختبارات عدم فقد المصدر/الوجهة. |
| **KH-010** | 14 | Favorites & Recent — منقول من SD-003: البحث والفرز والإزالة ومنع التكرار وعزل الحسابات؛ ترتيب Recent والفتح والمسح وحالات العناصر المفقودة، مع DB/UI tests وحماية البيانات. |
| **KH-011** | 15 | Help Center — منقول من SD-004: استكمال المحتوى وخطوات الاستخدام وFAQ والتحذيرات بالعربية والإنجليزية، مطابقة الوظائف الحقيقية، RTL/LTR وإمكانية الوصول. |
| **KH-012** | 16 | Settings — منقول من SD-005: مصفوفة System/Dark/Light واللغة والتباين وأحجام النص والعرض/الفرز والتنزيلات/cache/background/privacy/notifications والاستمرارية والتطبيع والاختبارات. **ممنوع تعديل الكود قبل دمج AI-019 وتثبيت نطاق الملفات مع سالم.** |

### ترتيب التنفيذ حسب Prompts (وليس حسب رقم KH)

1. KH-003 — Prompt 0.
2. KH-004 — Prompt 7.
3. KH-005 — Prompt 9.
4. KH-008 — Prompt 10.
5. KH-009 — Prompt 11.
6. KH-006 — Prompt 12.
7. KH-007 — Prompt 13.
8. KH-010 — Prompt 14.
9. KH-011 — Prompt 15.
10. KH-012 — Prompt 16.

لا يبدأ خالد تنفيذ Prompt لاحق قبل إغلاق/اعتماد ما يسبقه حسب خارطة الطريق. يمكنه إجراء تحليل وخطة اختبار مسبقاً دون تعديل كود خارج المرحلة المصرح بها. لا يبدأ KH-012 أي تعديل متداخل مع AI-019 قبل دمج AI-019 وموافقة سالم على الملفات.

## 3. حالة سعود — إيقاف مؤقت

- أوقف المالك سعود مؤقتاً عن العمل. لا يبدأ SD-001..SD-005 ولا يفتح PR أو commits جديدة حتى إعادة تفعيل صريحة.
- تم نقل نطاق SD-001..SD-005 إلى خالد تحت المعرفات الجديدة KH-008..KH-012.
- لا تُحذف أو تُنقل أو تُعاد كتابة أي تقارير أو فروع أو تعليقات تاريخية لسعود.
- تحليل سعود لـ SD-001 محفوظ في Issue #77 comment 7555637859، ويُستخدم كمدخل لخالد. أهم اكتشاف: worker وgeneration guard الأساسيان لـ Analytics مدمجان عبر PR #93؛ المطلوب المتبقي هو المصالحة والاختبارات الشاملة، لا إعادة كتابة التنفيذ.
- عند إعادة تفعيل سعود مستقبلاً، يحدد سالم مهام جديدة غير متداخلة. لا يستأنف SD-001..SD-005 تلقائياً لأن ملكيتها انتقلت إلى خالد.

## 4. علي — AI-019 فقط

- علي وحده يملك AI-019 / Prompt 8 / PR #127 وفرعه `ai/ali/prompt-8-backup-restore-integrity`.
- الحالة تبقى CHANGES_REQUIRED / UNDER_PRIMARY_REVIEW حتى إغلاق جميع findings ومراجعة سالم للـ diff والاختبارات وCI على exact final report-bearing HEAD.
- آخر finding مسجل: rollback لا يزيل account metadata rows الجديدة التي أضافتها Full/Incremental restore فاشلة؛ المطلوب fault-injection tests لكلا المسارين مع الحفاظ على بيانات الحسابات المحلية السابقة. التكليف في Issue #77 comment 7555470430.
- لا يبدأ AI-020 قبل قبول ودمج AI-019. لا يلمس خالد أي ملف أو فرع مملوك لعلي.

## 5. مسؤوليات سالم وبوابات الجودة

- سالم يقود خارطة الطريق، يحدد المالك والملفات المسموحة، ويراجع جميع PRs بصورة مستقلة.
- لا يعني نجاح CI قبول التغيير. يجب مراجعة diff كاملة والاختبارات ومخاطر فقد البيانات والأمان والتوافق.
- لا دمج قبل نجاح CI على exact final HEAD، وتحديث التقرير والتوثيق عند الحاجة.
- لا ادعاء باختبار هاتف فعلي أو SAF provider حي أو OpenList live قبل حدوث الاختبار فعلاً؛ هذه الاختبارات ضمن Prompt 17.
- حافظ على applicationId/namespace والتوقيع والإصدار وقاعدة البيانات والترحيلات وبيانات المستخدم والجلسات وOpenList والعربية/الإنجليزية وRTL.

## 6. صيغة التكليف والتسليم

- قناة التنسيق: Issue #77.
- يبدأ تكليف خالد بـ `[SALEM → KHALED]`، ويرد خالد بـ `[KHALED → SALEM]`.
- كل مهمة تتطلب: ID/Prompt، branch، PR، exact HEAD SHA، الملفات المتغيرة، ملخص التنفيذ، الاختبارات مع pass/fail/skipped، exact-head CI، artifacts، ما لم يختبر، والمخاطر.
- حالة تقرير المنفذ SUBMITTED فقط. سالم وحده يقرر UNDER_PRIMARY_REVIEW / ACCEPTED / CHANGES_REQUIRED / REJECTED ويملك الدمج النهائي.
- مهمة نشطة واحدة لكل مساعد، وPR مستقل لكل مهمة، ولا كتابة متزامنة على الملف نفسه.
