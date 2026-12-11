# SA-PARALLEL-002 — التوازي الكامل وتحديث طابور سعود

**التاريخ:** 2026-12-11  
**المستودع:** vbv83557-arch/SAMASSVOD  
**المرجع الرسمي:** GitHub Issue #77 comment 7621591125  
**الحالة:** POLICY RECORDED / EXECUTION PENDING

## قرار المالك

اعتمد المالك تشغيل علي وخالد وسعود بالتوازي. لا ينتظر أي منفذ الآخر أو أمراً/ACK جديداً من سالم لبدء المهام المستقلة المصرح بها. يمكن لكل مالك فتح فروع متعددة عند عدم تداخل الملفات. عند اعتماد حقيقي على contract غير جاهز، يتوقف الربط المعني فقط وتستمر الأجزاء المستقلة باستخدام fixtures/fakes اختبارية موثقة.

## توزيع العمل

### علي
- إغلاق AI-032 / PR #171 مع تحديث التقرير وCI على exact HEAD الحالي.
- إكمال AI-029 وAI-030 وAI-031 إذا كانت لا تزال غير مكتملة بعد التحقق من PRs والفروع؛ لا يعاد تنفيذ عمل مدمج.
- يسمح بالعمل المستقل على UI/presentation/tests بfixtures دون انتظار عقود خالد، مع عدم لمس backend أو ملفات KH-014..KH-017.
- Prompt 17 لا يبدأ قبل اكتمال Prompts 0–16.

### خالد
- إكمال KH-014 وKH-015 وKH-016 وKH-017 بالتوازي على فروع مستقلة مع حظر الكتابة المتزامنة على الملفات المشتركة.
- KH-014 يلتزم allowlist/denylist المسجل في Issue #77 comment 7620214799.
- عند تداخل MainActivity/Sections/SideDrawer أو OperationQueue أو ScanEngine، يعزل الجزء المتداخل أو يسجل BLOCKED فقط، ويواصل باقي العمل.
- لا يكرر أو يضعف حماية SA-002 المدمجة.

### سعود — ثلاث مهام فقط
القائمة السابقة SD-006..SD-010 ذات الخمس مهام superseded. القائمة الجديدة:
1. SD-006 / Prompt 6 — Scan Engine correctness & failure semantics. تقرير: docs/ai-reports/saud/SD-006-prompt-6-scan-correctness.md.
2. SD-007 / Prompt 6 — Backup execution, atomicity & scheduling. تقرير: docs/ai-reports/saud/SD-007-prompt-6-backup-execution.md.
3. SD-008 / Prompt 8 — Backup/Restore integrity, privacy & compatibility، ويجمع النطاقات السابقة الخاصة بالخصوصية والذرية والتراجع والتوافق. تقرير: docs/ai-reports/saud/SD-008-prompt-8-backup-restore-integrity.md.

المهام الثلاث READ-ONLY audit، لكل مهمة branch/PR مستقل، ويبدأ سعود المهمة التالية دون انتظار مراجعة السابقة. لا تعديل كود التطبيق أو الاختبارات في هذه المرحلة. SD-009 وSD-010 لم تعودا مهمتين منفصلتين.

## سياسة دفعة الدمج

سالم يؤجل بدء الدمج النهائي حتى يعلن علي وخالد وسعود اكتمال جميع مهامهم المسندة وتسليم PRs والتقارير وCI. أثناء التنفيذ يجوز لسالم متابعة الفروع، إجراء مراجعات مبكرة، إرسال ملاحظات وتحديث الوثائق، دون دمج. بعد اكتمال الدفعة يراجع سالم كل diff والاختبارات وCI على exact HEAD ومخاطر البيانات والأمان والتوافق، ثم يدمج PR واحداً في كل مرة بدمج عادي، وينتظر Main CI SUCCESS على merge SHA قبل التالي.

## الحالة عند إصدار القرار

- main: 254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23.
- Ali PR #171: Draft، report-bearing HEAD 27c91545e06645a45cfa4f970393e5410642b597؛ CI predecessor 48782354560 لا يغطي الاختبار الأخير، ويجب CI جديد على exact HEAD.
- Khaled KH-014: التكليف موجود في Issue #77 comment 7620214799؛ لم يظهر فرعه عند آخر فحص. بقية KH-015..KH-017 تحتاج إعلان الفروع/الـallowlists.
- Saud: لا يوجد فرع ai/saud ظاهر عند آخر فحص؛ يبدأ من main بعد قراءة الوثائق الحالية.
- Salem PR #160: توثيق فقط؛ يتطلب CI جديداً على آخر HEAD بعد هذه الإضافات. لم يبدأ الدمج النهائي.

## الجودة والثوابت

لا self-approval أو self-merge. لا حذف لتاريخ الفروع/التقارير ولا force-push/rebase. الحفاظ على applicationId/namespace/signing/version وDB/migrations وبيانات المستخدم وOpenList/auth/session والعربية والإنجليزية وRTL. لا ادعاء لاختبارات جهاز أو SAF/OpenList حي أو playback أو install/upgrade/restore لم تُنفذ؛ Prompt 17 يظل بوابة الاختبارات الواقعية.
