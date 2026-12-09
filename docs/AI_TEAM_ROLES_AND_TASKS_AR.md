# أدوار فريق SAMASSVOD وتوزيع المهام

**تاريخ اللقطة:** 2026-12-09
**المستودع:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)
**قناة التنسيق:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
**main:** `6dfe80a596744859dbf2abd08cd03e43a439f9fd`

## الصلاحيات

### سالم — قائد التكامل والمراجع النهائي
- يحدد نطاق كل مهمة ومعايير قبولها ويمنع تداخل الملفات والملكية.
- يراجع diff والاختبارات والتقارير وCI على exact HEAD.
- يصدر فقط قرارات UNDER_PRIMARY_REVIEW / ACCEPTED / CHANGES_REQUIRED / REJECTED.
- يملك قرار الدمج إلى main، ولا يعدّل فروع تنفيذ علي أو خالد.
- يتولى Prompt 17 QA الشامل والتسليم النهائي بعد اكتمال المتطلبات.

### علي — ChatGPT المنفذ
- ينفذ على الفروع المحددة، ويحافظ على تاريخ PR، ويحدّث تقريره تحت `docs/ai-reports/ali/`.
- يسلّم SHA وPR والملفات والاختبارات وCI/artifacts والقيود.
- لا يدمج ولا يعتمد عمله بنفسه.
- لا يبدأ مهمة متداخلة مع ملكية خالد قبل تكليف سالم.

### خالد — المنفذ المتتابع
- ينفذ طابور KH-003..KH-012 بالترتيب المعتمد أدناه.
- يرفع PR وتقريراً واختبارات وCI لكل مهمة، ولا يدمج أو يقبل عمله بنفسه.
- لا يبدأ المهمة التالية قبل اكتمال بوابة المهمة السابقة وقبول سالم.

## المهام الحالية

| المالك | المهمة | الحالة | المرجع |
|---|---|---|---|
| علي | AI-019 / Prompt 8 Backup & Restore | ACCEPTED ومُدمج | [PR #127](https://github.com/vbv83557-arch/SAMASSVOD/pull/127) |
| علي | AI-027 — Favorites & Recent DB tests | نشطة؛ تسليم مطلوب | [Issue #138](https://github.com/vbv83557-arch/SAMASSVOD/issues/138) · [PR #91](https://github.com/vbv83557-arch/SAMASSVOD/pull/91) |
| علي | AI-028 — Dashboard + More UI tests | نشطة؛ تسليم مطلوب | [Issue #139](https://github.com/vbv83557-arch/SAMASSVOD/issues/139) · [PR #99](https://github.com/vbv83557-arch/SAMASSVOD/pull/99) |
| خالد | KH-003 — Prompt 0 Logs extraction | CHANGES_REQUIRED؛ لا يبدأ KH-004 بعد | [PR #136](https://github.com/vbv83557-arch/SAMASSVOD/pull/136) |
| سالم | مراجعة KH-003 وAI-027 وAI-028 + تحديث الوثائق + الدمج | مستمرة | [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77) |

## طابور خالد بعد KH-003

1. KH-004 — Prompt 7: Offline Index.
2. KH-005 — Prompt 9: Movies & Series.
3. KH-008 — Prompt 10: Analytics (نقل SD-001).
4. KH-009 — Prompt 11: Account Comparison (نقل SD-002).
5. KH-006 — Prompt 12: Rules & Batch Operations.
6. KH-007 — Prompt 13: Transfer Integrity.
7. KH-010 — Prompt 14: Favorites & Recent UI (نقل SD-003).
8. KH-011 — Prompt 15: Help Center (نقل SD-004).
9. KH-012 — Prompt 16: Settings (نقل SD-005).

لا يبدأ KH-004 قبل قبول ودمج KH-003. KH-001 وKH-002 تقارير تدقيق مدمجة؛ هذا لا يعني إغلاق جميع findings، وتظل المعالجة حسب سجل المشكلات والتكليفات.

## حدود التكليفات الحالية لعلي

- AI-027 محصور في قاعدة البيانات والاختبارات في PR #91، ولا يتداخل مع KH-010 الذي يملك سلوك واجهة Favorites & Recent.
- AI-028 محصور في اختبار Dashboard/More في PR #99، ولا يتداخل مع مهام خالد الحالية.
- المهام القديمة AI-020..AI-026 التي تكرر نطاقات Prompt 9–16 المملوكة لخالد معلّقة/مستبدلة في هذا التوزيع؛ لا يبدأها علي دون تكليف جديد يحدد نطاقاً غير متداخل.

## بوابات التسليم والدمج

- كل CI يجب أن يكون على exact final HEAD؛ أي commit جديد يبطل الاستدلال بـ CI السابق.
- Draft/Open لا تعني ACCEPTED. نجاح CI وحده لا يغلق Prompt.
- لا rebase أو force-push ولا تعديل مباشر على main.
- لا أسرار أو tokens في التقارير.
- هاتف حقيقي وSAF provider حي وOpenList live واختبار install/update/restore تبقى NOT_RUN حتى Prompt 17.
