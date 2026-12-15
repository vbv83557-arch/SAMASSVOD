# MAHER — Prompt 15 Help Center coverage (بندا 123 و127)

- المنفذ: ماهر — فرع `ai/maher/prompt-15-help-coverage` من main `a80c07b`
- النطاق: `HelpCenterCatalog.kt` واختباره فقط. `MainActivity.kt` لم يُلمس (denylist بتوجيه المالك).
- أضيف 8 مواضيع ثنائية اللغة: dashboard، upload-manage، scan، movies، analytics، compare، favorites، settings — مع related links وأيقونات، ورفع VERSION إلى 2026-12-15.
- اختبارات جديدة: اكتمال ثنائية اللغة لكل الحقول، اقتران التحذيرات، تفرّد ids، حل related/icon لكل دليل، وبحث عربي/إنجليزي للمواضيع الجديدة.
- لا ادعاء اختبار جهاز/RTL بصري؛ التحقق البصري على الهاتف يبقى ضمن Prompt 17 (NOT_RUN).
- القرار والدمج لسالم؛ لا دمج من المنفذ.
