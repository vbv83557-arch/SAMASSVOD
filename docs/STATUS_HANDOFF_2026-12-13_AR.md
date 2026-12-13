# التسليم التشغيلي الموحد — 2026-12-13

- المستودع: `vbv83557-arch/SAMASSVOD`
- الفرع المرجعي: `main`
- آخر SHA تم التحقق منه: `b7b1e70d73ba2af383fd479cef593a0d83f70a2a`
- Main Android CI: [#49112947576](https://github.com/vbv83557-arch/SAMASSVOD/actions/runs/49112947576) — SUCCESS على exact SHA.
- قناة التنسيق: [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)
- حالة الدفعة: **BATCH_MERGE_BLOCKED**. لا ACCEPTED جديد ولا MERGE قبل إغلاق findings ومراجعة diff كاملة لكل PR.

## 1. حالة الفريق

| المنفذ | الحالة المثبتة | ما تبقى |
|---|---|---|
| علي | أعلن QUEUE_COMPLETE؛ AI-032 / PR #171 ما زال OPEN/DRAFT/SUBMITTED. | مراجعة سالم النهائية؛ لا نقل لملكيته. |
| خالد | سلّم KH-014..KH-017؛ PRs #172/#176/#177/#178 مفتوحة. | مراجعة سالم لكل رأس نهائي وإغلاق findings والتكامل. |
| سعود | أعلن QUEUE_COMPLETE لـSD-006..SD-008؛ PRs #182/#183/#184 مفتوحة READ-ONLY. | مراجعة سالم للتقارير؛ لا إعادة فتح PRs التنفيذ التاريخية #179/#180/#181. |
| Buffy | يعمل على إصلاحات مستقلة SD-006..SD-008 عبر #199/#200/#201. | #199 finding lifecycle وفشل Push CI؛ #200 تابع لـ#199؛ #201 ينتظر مراجعة سالم. |
| صالح | انضم رسمياً وكُلّف SAH-001. | تدقيق شامل READ-ONLY للدفعة المفتوحة؛ لا يملك إصلاحات المالكين ولا يغيّر فروعهم. |
| سالم | قائد المشروع وصاحب قرار ACCEPTED / CHANGES_REQUIRED / REJECTED والدمج. | إغلاق المراجعات ثم الدمج المتسلسل بعد فتح البوابة. |

## 2. رؤوس PRs ونتائج Android CI

| PR | المهمة | Exact HEAD | Android PR CI | Push CI | الحالة الإدارية |
|---|---|---|---|---|---|
| #171 | AI-032 More Hub UI | `f1921c160bea8b82476cb53796b53d2b3149125a` | #49123442865 SUCCESS | #49123436997 SUCCESS | OPEN/DRAFT؛ CodeQL #49123436842 SUCCESS وفق تسليم Buffy. |
| #172 | KH-014 File Manager | `ac6d3ee69e9cc914490059eff46562932dc8f42f` | #49123362072 SUCCESS | #49123356816 SUCCESS | OPEN/DRAFT؛ CodeQL #49123356801 SUCCESS وفق تسليم Buffy. |
| #176 | KH-015 Duplicate Detection | `3ef1b53d66de390c9f0f2920f15e610d601e5242` | #49126909979 SUCCESS | #49126904929 SUCCESS | OPEN/DRAFT؛ أعد مراجعة هوية الحساب والتقرير على الرأس الجديد؛ CodeQL لهذا الرأس غير مثبت هنا. |
| #177 | KH-016 Operations | `3f10ca1d3970d505999bd1517be72a4fc91738f0` | #49123273672 SUCCESS | #49123269168 SUCCESS | OPEN/DRAFT؛ CodeQL #49123269282 SUCCESS وفق تسليم Buffy. |
| #178 | KH-017 More Hub routes | `3c2f9e25233c25c5cfa7719f4d0592abcab07eee` | #49128998653 SUCCESS | #49128993621 SUCCESS | OPEN/DRAFT؛ راجع تكامل routes مع renderer؛ CodeQL لهذا الرأس غير مثبت هنا. |
| #182 | SD-006 audit | `36b6a1856724063bc8659c48b3e92c753013b6c9` | #49098062706 SUCCESS | غير مثبت هنا | READ-ONLY audit؛ QUEUE_COMPLETE معلن. |
| #183 | SD-007 audit | `38620302c670c921579e6352517ecee8a3cf6d2a` | #49098062233 SUCCESS | غير مثبت هنا | READ-ONLY audit؛ QUEUE_COMPLETE معلن. |
| #184 | SD-008 audit | `55840fe3bfcf52f31fcf95ae396a61d3e02421fd` | #49098062248 SUCCESS | غير مثبت هنا | READ-ONLY audit؛ QUEUE_COMPLETE معلن. |
| #199 | SD-007 implementation fix | `88c6cb86b8953b40706ec8280e28b3e343a1eb0d` | #49130059504 SUCCESS | #49130053551 FAILURE | OPEN؛ Push فشل في unit tests عبر IOException داخل MavenArtifactFetcher.java:129؛ لا نجزم بسبب خارجي قبل إعادة التحقق. Artifact #16682687859 رُفع رغم فشل الاختبارات. finding lifecycle ما زال مفتوحاً. |
| #200 | SD-008 pre-restore atomic | `211df7a8e107396d9a5ac7c816fb572f846c7416` | #49117534523 SUCCESS | #49116708495 SUCCESS | OPEN؛ تابع لـ#199، ولا يدمج قبل #199 ثم مزامنة main وCI جديد. |
| #201 | SD-006 scan correctness fix | `85028770c286bad23c61ef4364262882af29e9e9` | #49134260641 SUCCESS | #49134255601 SUCCESS | OPEN؛ إصلاح cancel/reset وتغطية scan/publish موثقان؛ ينتظر مراجعة سالم. |

نتائج CI مرتبطة بالـSHA المحدد فقط. PR CI لـ#199 ناجح على exact HEAD، لكن Push CI على SHA نفسه فشل. لا يُلغى فشل أحد الحدثين بنجاح الآخر. Signed Release APK يكون SKIPPED في workflows الخاصة بالـPR وليس PASS.

## 3. Findings وترتيب الاعتماد

1. **#176 / KH-015:** التأكد من بقاء هوية remote duplicate مركبة من account identity + path، ومطابقة التقرير والوصف للرأس الحالي.
2. **#178 / KH-017:** حسم تكامل routes مع renderer لتجنب renderer مكرر أو غير مستهلك.
3. **#199 / SD-007:** حسم دلالة `onStopJob()` مقابل `jobFinished()` باختبار lifecycle حتمي، وتحليل فشل Push CI على MavenArtifactFetcher.
4. **#200 / SD-008:** يعتمد على #199؛ الترتيب: قبول/دمج #199 بعد المراجعة، انتظار Main CI، مزامنة #200 بدمج عادي، ثم Android CI/CodeQL على رأسه الجديد.
5. **#201 / SD-006:** مستقل عن #199/#200؛ اختبارات scan/publish والإلغاء على exact HEAD ناجحة بحسب CI والتسليم، لكنه يحتاج مراجعة diff كاملة.
6. **#171/#172/#177:** رؤوسها الحالية وAndroid CI موثقة أعلاه؛ لا يعني ذلك القبول.

## 4. تكليف صالح — SAH-001

سجل Issue #77 التعليق [#7677404438](https://github.com/vbv83557-arch/SAMASSVOD/issues/77#issuecomment-7677404438) تكليف صالح بمراجعة READ-ONLY شاملة للـPRs المفتوحة ذات الصلة بالدفعة، مع diff كامل وexact HEAD وCI/CodeQL والتبعيات والتوصية بترتيب المراجعة.

- الفرع: `ai/saleh/SAH-001-batch-readiness-audit`
- التقرير الوحيد: `docs/ai-reports/saleh/SAH-001-batch-readiness-audit.md`
- صالح لا يعدّل فروع/تقارير علي أو خالد أو سعود أو Buffy، ولا ينفذ إصلاحاتهم، ولا يعتمد أو يدمج.
- لا تُنقل إليه مهام نشطة؛ كل مالك يعالج findings نطاقه بنفسه.

## 5. الحوكمة والاختبارات

- تحديث الحالة append-only؛ لا تحذف السجلات التاريخية.
- PR #197 هو PR سالم لتحديث وثائق Prompts 0–5؛ هذا التسليم يحدّث الوثائق المرجعية ويحتاج CI جديداً على exact report-bearing HEAD.
- PR #198 تقرير متابعة إداري فقط؛ قبوله السابق لا يعني قبول أي feature PR.
- لا دمج لمجرد أن CI أخضر. راجع diff كاملاً والأمان وسلامة البيانات والتوافق وثوابت applicationId/namespace/signing/version/database/migrations/OpenList/auth/sessions/Arabic-English/RTL.
- الدمج PR واحداً في كل مرة، وانتظر Main CI على SHA الناتج قبل التالي.
- لا حذف لفروع أو تقارير أو PRs تاريخية، ولا force-push أو rebase لفروع المالكين.
- Prompt 17 **NOT STARTED**. اختبارات الجهاز الحقيقي وSAF provider الحي وOpenList live وplayback وinstall/upgrade وbackup/restore وحفظ بيانات المستخدم تبقى **NOT_RUN** حتى تنفيذها فعلياً.
