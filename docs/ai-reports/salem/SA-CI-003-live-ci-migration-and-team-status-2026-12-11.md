# تقرير سالم — ترحيل CI وحالة دفعة الفريق

**التاريخ:** 2026-12-11  
**المستودع الخاص:** [vbv83557-arch/SAMASSVOD](https://github.com/vbv83557-arch/SAMASSVOD)  
**مرجع main عند التدقيق:** `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`  
**المستودع العام للـ CI:** [vbv83557-arch/SAMASSVOD_CI](https://github.com/vbv83557-arch/SAMASSVOD_CI)  
**Controller main:** `bcec37de018d8e8a35813431180cab046f8ff740`  
**قناة التنسيق:** [Issue #77](https://github.com/vbv83557-arch/SAMASSVOD/issues/77)

## 1. حالة مسار CI المعتمد

- Controller PR #4 الخاص بترحيل Cloudflare push webhook relay مدمج في `SAMASSVOD_CI/main` عند `3f58f46fb4f209643dcb61bf53ab8808aa0138dd`.
- Controller PR #5 الخاص بإظهار اسم فرع المصدر في عنوان التشغيل مدمج عند `bcec37de018d8e8a35813431180cab046f8ff740`.
- Workflow الحالي: `.github/workflows/private-source-android-ci.yml`. عنوان التشغيل يتضمن فرع المصدر وSHA عندما يمررهما relay.
- التشغيل المجدول الحالي في Controller main هو كل 10 دقائق (`*/10 * * * *`). Controller PR #3 الذي يقترح 5 دقائق ما زال مفتوحاً وغير مدمج؛ لذلك لا نصف 5 دقائق بأنها مفعلة.
- Webhook smoke test بعد تحديث عنوان التشغيل: run [48860172347](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48860172347) اكتمل بنجاح على source SHA `99145e2848003b0ae2a8a0f6375e23a623fb4a2b`. نجح discovery وAndroid job، ورُفع Debug artifact #16561639290 باسم `samavod-debug-99145e2848003b0ae2a8a0f6375e23a623fb4a2b` بحجم 3,625,263 bytes. هذا يثبت مسار push relay إلى exact-SHA build لذلك الاختبار، ولا يثبت نجاح أي SHA آخر.
- نطاق CI العام الحالي: checkout والتحقق من source SHA، Android Lint، Unit/Robolectric tests، Debug APK، ورفع Debug artifact. **لا يبني Signed Release APK ولا يستخدم مفاتيح التوقيع الخاصة.**
- يظل CI الخاص في المستودع المصدر مسؤولاً عن Signed Release. قرار المالك باستبعاد CI الخاص من فحص المهام اليومي لا يعني تعطيل workflow التوقيع أو حذف أسراره. لا توقف Signed Release قبل بديل آمن ومختبر.

### حدود ومخاطر معروفة

1. خطوة poller المسماة `Save last-seen branch heads` تحفظ رؤوس الفروع في cache قبل اكتمال Android matrix. إذا فشل بناء SHA بعد حفظه، فقد لا يعاد اختباره في دورة polling التالية ما دام SHA لم يتغير. هذه فجوة موثوقية مفتوحة تحتاج تغييراً مستقلاً واختباراً؛ لم تُعدّل هنا.
2. KV dedup في Worker best-effort وليس قفلاً transactionally exactly-once؛ قد ينتج تشغيل مكرر عند وصول deliveries متزامنة أو فشل حفظ delivery بعد dispatch. لا يُدّعى ضمان exactly-once.
3. لا نعتبر تشغيل polling كل 10 دقائق بديلاً عن webhook push؛ ولا نعتبر إعداد Worker وحده دليلاً على نجاح بناء فرع ما. الدليل هو run ناجح على exact source SHA.

## 2. حالة تسليمات الفريق عند التدقيق

### علي

- **AI-032 / Prompt 5 — PR #171**: Draft/Open، الفرع `ai/ali/prompt-5-more-hub-ui`، exact HEAD `4c7568a89902a7b3d53b28df609b053f50a932a3`.
- CI [48862562968](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48862562968) SUCCESS على exact HEAD؛ Android job ورفع artifact نجحا.
- Artifact #16565030214: `samavod-debug-4c7568a89902a7b3d53b28df609b053f50a932a3`، 3,636,879 bytes.
- الاختبارات المعلنة: 22 targeted tests (9 JVM + 13 Robolectric). لا production navigation wiring أو تعديل MainActivity ضمن PR. الحالة: SUBMITTED / UNDER_PRIMARY_REVIEW؛ لا قبول أو دمج.

### خالد

- **KH-014 / Prompt 2 — PR #172**: Draft/Open، `ai/khaled/prompt-2-file-manager-core`، GitHub PR HEAD `53d1d2d6fbd913c322d192d42a726978dc2fd5f3`. CI [48856373930](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48856373930) SUCCESS على exact HEAD؛ artifact #16560846598، 3,626,372 bytes. وصف PR ما زال يعرض HEAD أقدم؛ يجب على خالد تحديث الوصف ليتطابق مع الرأس النهائي.
- **KH-015 / Prompt 3 — PR #176**: Draft/Open، `ai/khaled/prompt-3-duplicate-detection`، HEAD `091dc5dc4e1b38730f16993cabb5df4830259034`. CI [48861917758](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48861917758) SUCCESS؛ artifact #16563083567، 3,632,421 bytes. لا توجد deletion logic؛ حماية SA-002 تبقى المرجع.
- **KH-016 / Prompt 4 — PR #177**: Draft/Open، `ai/khaled/prompt-4-operations-lifecycle`، GitHub PR HEAD `27e934e9e274d7e8b4c8a12ffa879c39fc1e7eb7`. CI [48863833599](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48863833599) SUCCESS؛ artifact #16562863702، 3,626,475 bytes. وصف PR ما زال يذكر HEAD أقدم؛ يجب على خالد تحديث الوصف إلى الرأس الحالي.
- **KH-017 / Prompt 5 — PR #178**: Draft/Open، `ai/khaled/prompt-5-more-hub`، HEAD `8365c7808626c953af28d481f5702cff809a9d2c`. CI [48865258039](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48865258039) SUCCESS؛ artifact #16564958314، 3,628,716 bytes. Route catalog فقط؛ host/UI wiring ما زال BLOCKED بسبب تداخل ملفات التنقل وملكية AI-032.
- جميع PRs أعلاه ما زالت مفتوحة وتحت مراجعة سالم؛ نجاح CI لا يساوي ACCEPTED.

### سعود

- **SD-006 / PR #180**: Open، `ai/saud/sd-006-scan-engine-implementation`، current HEAD `f9dd8764636b1555972f11ac805be96bbec9ad11`.
- **SD-007 / PR #181**: Open، `ai/saud/sd-007-backup-execution-implementation`، current HEAD `dd035186f9709f8c21f29ed7f40a02b9304c50a5`.
- **SD-008 / PR #179**: Open، `ai/saud/sd-008-backup-restore-implementation`، current HEAD `728f925043190aecdce6e62cf2a9746ab21c89d0`.
- **SD-006 / #180:** run [48865060834](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48865060834) SUCCESS على exact HEAD؛ artifact #16563254582، `samavod-debug-f9dd8764636b1555972f11ac805be96bbec9ad11`، 3,626,518 bytes.
- **SD-007 / #181:** run [48865059214](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48865059214) SUCCESS على exact HEAD؛ artifact #16563134575، `samavod-debug-dd035186f9709f8c21f29ed7f40a02b9304c50a5`، 3,625,685 bytes.
- **SD-008 / #179:** run [48865057796](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48865057796) SUCCESS على exact HEAD؛ artifact #16563743759، `samavod-debug-728f925043190aecdce6e62cf2a9746ab21c89d0`، 3,625,356 bytes.
- **بوابة النطاق:** توجيه المالك في Issue #77 comment 7621591125 يعرّف SD-006..SD-008 بأنها READ-ONLY audits ويمنع تعديل كود التطبيق والاختبارات. PRs #179/#180/#181 الحالية تتضمن تعديلات إنتاجية واختبارات؛ هذا SCOPE_MISMATCH يجب أن يوضحه سعود أو يصححه وفق التفويض قبل أي قرار قبول. لا يلغي ذلك نجاح CI ولا يوقف أعمال التدقيق المستقلة المصرح بها.
- أوصاف PR الثلاثة تحتاج تحديثاً لإضافة exact-head run وartifact. لا يوجد إعلان اكتمال لطابور سعود حتى هذه اللقطة.

## 3. قرار سالم وبوابة الدمج

- لا يوجد إعلان اكتمال لطوابير علي وخالد وسعود جميعاً؛ توجد PRs مفتوحة وقيود موثقة أعلاه.
- لذلك لا دمج لأي PR من دفعة الفريق الآن، ولا قبول نهائي لأي تسليم لمجرد نجاح CI.
- يستمر كل منفذ في مهامه المستقلة المصرح بها بالتوازي، دون انتظار مراجعة مهمة مستقلة، ودون تعديل ملفات أو فروع منفذ آخر.
- بعد إعلان اكتمال الطوابير وتسليم جميع PRs والتقارير ونتائج CI: يراجع سالم كل diff كاملاً واختباراته وCI على exact HEAD والتوافق وسلامة البيانات والأمان، ثم يصدر ACCEPTED / CHANGES_REQUIRED / REJECTED. إذا قُبلت دفعة الدمج، يتم دمج PR واحد في كل مرة مع انتظار Main CI بعد كل دمج.
- لا يثبت هذا التقرير اختبار هاتف فعلي أو SAF حي أو OpenList حي أو تشغيل وسائط أو install/upgrade/restore؛ تبقى هذه البنود NOT_RUN / DEFERRED إلى Prompt 17.
- هذا التحديث توثيقي فقط؛ لا يغير Android source أو schema/migrations أو signing أو applicationId/namespace/version أو أسرار CI أو فروع الفريق.

## 4. حالة توثيق هذا التحديث

هذا التقرير هو المرجع التفصيلي للّقطة الحالية. أُضيفت روابطه وملخصه إلى الوثائق التشغيلية ذات الصلة في فرع سالم. لا يُعتبر التحديث معتمداً في main حتى مراجعة PR #160 ونجاح CI على آخر commit توثيقي بالضبط.

### مرجع لوحة تقدم الفريق
راجع أيضاً [SA-PROGRESS-DASHBOARD-2026-12-11](SA-PROGRESS-DASHBOARD-2026-12-11.md) للملخص الإداري المجمع. تم التحقق من CI exact-head لتسليمات سعود الثلاثة: #48865060834 و#48865059214 و#48865057796؛ تبقى مشكلة النطاق READ-ONLY مستقلة عن نجاح CI.


## تحديث متابعة إداري نهائي — 2026-12-11 / 20:32 UTC

### exact-head CI لتوثيق سالم وSA-003
- PR #160 / status-reconcile branch: source HEAD `cf9885a4d5405801c47d14f02992a523bd8d1303` اجتاز run [48868990829](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48868990829) SUCCESS. الخطوات تضمنت checkout exact source revision، التحقق من SHA، Android Lint + unit/Robolectric + Debug APK، ورفع artifact #16566132832 (3,625,271 bytes). PR #160 ما زال مفتوحاً؛ تحديث التوثيق اللاحق ينشئ HEAD جديداً ويحتاج CI جديداً.
- SA-003 / PR #175: source HEAD `512f4e2916cb1ded9071f5753706d69e2d56db0c` اجتاز run [48869119319](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48869119319) SUCCESS؛ artifact #16565833221 (3,625,268 bytes). PR #175 ما زال مفتوحاً.
- Webhook E2E smoke run [48860172347](https://github.com/vbv83557-arch/SAMASSVOD_CI/actions/runs/48860172347) SUCCESS على smoke source SHA `99145e2848003b0ae2a8a0f6375e23a623fb4a2b`، artifact #16561639290. لا يُعمم هذا الإثبات على SHA آخر.

### تصحيح ملكية KH-017
التقرير/التوصيف السابق الذي ربط blocker بـAI-032 غير دقيق. PR #171/AI-032 يضيف فقط `MoreHubUiPresentation.kt` و`MoreHubUiRenderer.kt` واختباراتهما وتقرير علي. PR #178/KH-017 يضيف `MoreHubProductionRoutes.kt` واختباراته وتقرير خالد؛ لا يوجد تداخل مباشر بين قوائم الملفات. نقطة host wiring تحتاج `MainActivity.kt`، وهو ضمن PR #172/KH-014 وملكية خالد الحالية. يمنع التعديل المتزامن على MainActivity حتى انتهاء نطاق KH-014؛ لا حاجة لإيقاف AI-032.

### حالة مزامنة تقارير الفريق
- AI-032: PR body الحالي يطابق exact HEAD/run/artifact، لكن تقرير الفرع ما زال على predecessor SHA؛ طلب تحديث مباشر في PR #171.
- KH-014/#172 وKH-015/#176 وKH-016/#177: أوصاف PR والتقارير تعرض بيانات أقدم من exact current HEAD؛ طُلب من خالد تحديث الوصف والتقرير، ثم تشغيل relay على report-bearing HEAD.
- KH-017/#178: PR body يعرض exact HEAD/run/artifact الحالي؛ التقرير ما زال على predecessor؛ طُلب تحديثه وتصحيح blocker ownership.
- SD-006/#180 وSD-007/#181 وSD-008/#179: التقارير والأوصاف ما زالت تحمل CI BLOCKED/403 أو SHAs قديمة، رغم نجاح exact-head relay CI على الرؤوس الحالية. طُلب من سعود تحديث الدليل مع إبراز تعارض READ-ONLY.

### بوابة النطاق وسلامة القرار
Issue #77 comment 7621591125 يحدد مهام سعود الثلاث READ-ONLY audits، بينما PR #179/#180/#181 تغير كود التطبيق والاختبارات. لا قبول أو دمج لهذه التغييرات على التفويض الحالي. لا يوجد رد أحدث من سعود/المالك في Issue #77 حتى آخر فحص. لا يُعد CI الناجح تفويضاً.

لا يوجد إعلان اكتمال شامل لطوابير علي وخالد وسعود. لذلك لا تبدأ المراجعة النهائية/الدمج بعد؛ تستمر فقط الأعمال المستقلة المصرح بها. بعد اكتمال الدفعة، تتم مراجعة diff كامل وCI exact final HEAD وفحوص البيانات والأمان والتوافق، ثم دمج PR واحد في كل مرة وانتظار Main CI بعد كل دمج.
