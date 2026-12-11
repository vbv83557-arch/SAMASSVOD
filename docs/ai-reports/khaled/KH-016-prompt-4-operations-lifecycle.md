# KH-016 — Prompt 4 — Operations Lifecycle

## Status
IMPLEMENTED_UNVERIFIED / SUBMITTED pending CI and Salem review

## Reviewed revision
- Base SHA: `254bf64a7c0ba1ed18023f1cf63bfbbf4a673d23`
- Branch: `ai/khaled/prompt-4-operations-lifecycle`
- Scope: `OperationQueue.kt` and `OperationQueueTest.kt`

## Executive summary
كان `OperationQueue` يملك حالات تشغيل واستمرارية وإلغاء وإعادة محاولة، لكنه لم يمنع إدراج عمليتين نشطتين متطابقتين قبل بدء الأولى أو بعد استعادة التطبيق. أضيف مفتاح عملية حتمي مبني على النوع والمصدر والوجهة وبيانات الاستئناف ونطاق الحساب، مع فحص المهام المحفوظة في حالات Waiting/Running/Paused. العملية المطابقة تعيد معرف المهمة الموجودة بدلاً من إنشاء عملية ثانية، بينما يسمح اختلاف الوجهة بعملية مستقلة.

## Changes
- إضافة `activeKeys` وإزالة المفتاح عند الإكمال أو الفشل أو الإلغاء.
- فحص العمليات النشطة المحفوظة عند enqueue لدعم منع التكرار بعد إعادة فتح التطبيق.
- تنظيف المفتاح في مسار إلغاء العملية المنتظرة، حيث لا يمر التنفيذ عبر `finally`.
- اختبار concurrency/dedup للعملية المتطابقة، واختبار أن اختلاف الوجهة لا يُحجب.

لم تُعدّل قاعدة البيانات أو schema أو MainActivity أو واجهة العرض؛ يعتمد الإصلاح على واجهات ScanDatabase الحالية فقط.

## Tests
- Added: `identicalActiveOperationsReuseExistingTaskButDifferentTargetIsQueued`.
- Not Tested locally: لا يوجد Gradle wrapper أو executable Gradle في Sandbox.
- CI exact-head: pending until relay run completes.
- Device/live network tests: NOT_RUN، ومؤجلة حسب سياسة Prompt 17.

## Handoff
- Coordination issue: #77
- Draft PR: سيُضاف بعد أول commit
- Decision owner: Salem
- الحالة: SUBMITTED فقط، ولا يوجد قبول أو دمج ذاتي.
