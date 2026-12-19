package com.samavod.vod

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.Locale

// Item 13 section 9 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.automationRules() {
    val ar = LanguageManager.rtl(this)
    val page = page(
        if (ar) "قواعد التنظيم" else "Automation rules",
        if (ar) "حدد الحساب وشروط الملفات، ثم عاين النتائج قبل أي نسخ أو نقل." else "Choose an account and file conditions, then preview every match before copying or moving."
    )
    page.addView(UiKit.button(this, if (ar) "＋ إنشاء قاعدة" else "＋ Create rule", true) {
        editAutomationRule(null)
    })
    fun dateLabel(value: Long?) = value?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString() }.orEmpty()
    val tasksById = db.tasks().associateBy { it.id }
    val rules = OrganizationRuleEngine.ordered(db.automationRules())
    if (rules.isEmpty()) {
        page.addView(UiKit.text(this, if (ar) "لا توجد قواعد محفوظة." else "No saved rules.", 14f, Ds.muted()))
    }
    rules.forEach { rule ->
        val card = UiKit.card(this)
        card.addView(UiKit.text(this, rule.name, 17f, Ds.ink(), true))
        val conditions = mutableListOf<String>()
        if (rule.extension.isNotBlank()) conditions += "ext=" + rule.extension
        if (rule.containsText.isNotBlank()) conditions += "name~" + rule.containsText
        if (rule.minSizeBytes != null) conditions += "min=" + rule.minSizeBytes + "B"
        if (rule.maxSizeBytes != null) conditions += "max=" + rule.maxSizeBytes + "B"
        if (rule.modifiedAfterMillis != null) conditions += "after=" + dateLabel(rule.modifiedAfterMillis)
        if (rule.modifiedBeforeMillis != null) conditions += "before=" + dateLabel(rule.modifiedBeforeMillis)
        if (rule.pathPrefix.isNotBlank()) conditions += "path=" + rule.pathPrefix
        val accountName = accountsRepo.all().firstOrNull { it.baseUrl == rule.accountUrl }?.name ?: rule.accountUrl
        card.addView(UiKit.text(this, conditions.joinToString(" • ") + " → " + (if (rule.move) "MOVE " else "COPY ") + rule.targetPath, 12f, Ds.muted()))
        card.addView(UiKit.text(this, accountName + " • " + (if (rule.enabled) "Enabled" else "Disabled") + " • Priority " + rule.priority, 12f, Ds.muted()))
        val lastRun = rule.lastRunAtMillis?.let { java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it)) } ?: (if (ar) "لم تنفذ بعد" else "Never run")
        val operationId = rule.lastResult.takeIf { it.startsWith("operation:") }?.substringAfter("operation:")?.substringBefore("|")?.toLongOrNull()
        val task = operationId?.let { tasksById[it] }
        val resultLabel = if (task != null && operationId != null) {
            val result = when (task.status) {
                "Completed" -> "Completed: " + task.completed + "/" + task.total
                "Failed" -> "Failed"
                "Cancelled" -> "Cancelled"
                "Paused" -> "Paused: " + task.completed + "/" + task.total
                "Waiting" -> "Queued"
                else -> "Running: " + task.completed + "/" + task.total
            }
            db.updateAutomationRuleRun(rule.id, "operation:" + operationId + "|" + result, rule.lastRunAtMillis ?: System.currentTimeMillis())
            result
        } else if (rule.lastResult.startsWith("operation:")) rule.lastResult.substringAfter("|", "Queued") else rule.lastResult
        val itemResults = operationId?.let { db.automationRuleItemResults(it) }.orEmpty()
        val itemSummary = if (itemResults.isEmpty()) "" else {
            val succeeded = itemResults.count { it.status == "Completed" }
            val failed = itemResults.count { it.status == "Failed" }
            val notAttempted = itemResults.count { it.status == "Not attempted" }
            " • Items: $succeeded completed, $failed failed, $notAttempted not attempted"
        }
        card.addView(UiKit.text(this, (if (ar) "آخر تشغيل: " else "Last run: ") + lastRun + if (resultLabel.isBlank()) "" else " • " + resultLabel + itemSummary, 12f, Ds.muted()))
        if (itemResults.isNotEmpty()) {
            card.addView(UiKit.button(this, if (ar) "عرض نتيجة كل ملف" else "View each item result") {
                val details = itemResults.take(100).joinToString("\n") { result ->
                    result.status + " • " + result.itemPath + if (result.error.isBlank()) "" else "\n" + result.error
                } + if (itemResults.size > 100) "\n… " + (itemResults.size - 100) + " more" else ""
                DialogThemes.builder(this).setTitle(if (ar) "نتائج عناصر القاعدة" else "Rule item results")
                    .setMessage(details).setPositiveButton(Tr.text(this, "done"), null).show()
            })
        }
        val ruleIsRunning = task?.status in setOf("Waiting", "Running", "Paused")
        val previewButton = UiKit.button(this, if (ruleIsRunning) if (ar) "قيد التنفيذ" else "Running" else if (ar) "معاينة وتشغيل" else "Preview & run", true) { previewAutomationRule(rule) }
        previewButton.isEnabled = !ruleIsRunning
        previewButton.alpha = if (ruleIsRunning) 0.55f else 1f
        card.addView(UiKit.row(this,
            previewButton,
            UiKit.button(this, if (ar) "تعديل" else "Edit") { editAutomationRule(rule) }
        ))
        card.addView(UiKit.row(this,
            UiKit.button(this, if (rule.enabled) if (ar) "تعطيل" else "Disable" else if (ar) "تفعيل" else "Enable") {
                db.updateAutomationRule(rule.copy(enabled = !rule.enabled))
                renderSection()
            },
            UiKit.button(this, "↑") {
                db.updateAutomationRule(rule.copy(priority = rule.priority + 1))
                renderSection()
            }
        ))
        card.addView(UiKit.row(this,
            UiKit.button(this, "↓") {
                db.updateAutomationRule(rule.copy(priority = rule.priority - 1))
                renderSection()
            },
            UiKit.button(this, if (ar) "حذف" else "Delete") {
                deleteWithConfirmation(DeleteKind.SAVED_ITEM, if (ar) "حذف القاعدة المحفوظة؟" else "Delete this saved rule?") {
                    db.removeAutomationRule(rule.id)
                    renderSection()
                }
            }
        ))
        addCard(page, card)
    }
    batchWorkflowSection(page)
    scroll(page)
}


internal fun MainActivity.editAutomationRule(existing: AutomationRule?) {
    val ar = LanguageManager.rtl(this)
    val profiles = accountsRepo.all()
    if (profiles.isEmpty()) {
        Toast.makeText(this, if (ar) "أضف حساب OpenList أولاً." else "Add an OpenList account first.", Toast.LENGTH_LONG).show()
        return
    }
    if (existing != null && existing.accountUrl.isNotBlank() && profiles.none { it.baseUrl == existing.accountUrl }) {
        Toast.makeText(this, if (ar) "الحساب المرتبط بهذه القاعدة غير موجود. أعد إضافة الحساب أولاً." else "The rule's account is unavailable. Restore the account first.", Toast.LENGTH_LONG).show()
        return
    }
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(8))
    }
    fun field(hint: String, value: String = "", numeric: Boolean = false) = EditText(this).apply {
        this.hint = hint
        setSingleLine()
        setText(value)
        if (numeric) inputType = android.text.InputType.TYPE_CLASS_NUMBER
        UiKit.styleInput(this)
    }
    fun dateText(value: Long?) = value?.let {
        java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
    }.orEmpty()
    val name = field(if (ar) "اسم القاعدة" else "Rule name", existing?.name.orEmpty())
    val extension = field(if (ar) "الامتداد (مثال mkv)" else "Extension (e.g. mkv)", existing?.extension.orEmpty())
    val contains = field(if (ar) "الاسم يحتوي (اختياري)" else "Name contains (optional)", existing?.containsText.orEmpty())
    val minSize = field(if (ar) "أقل حجم بالبايت (اختياري)" else "Minimum size in bytes (optional)", existing?.minSizeBytes?.toString().orEmpty(), true)
    val maxSize = field(if (ar) "أكبر حجم بالبايت (اختياري)" else "Maximum size in bytes (optional)", existing?.maxSizeBytes?.toString().orEmpty(), true)
    val afterDate = field(if (ar) "تاريخ التعديل من yyyy-MM-dd (اختياري)" else "Modified after yyyy-MM-dd (optional)", dateText(existing?.modifiedAfterMillis))
    val beforeDate = field(if (ar) "تاريخ التعديل إلى yyyy-MM-dd (اختياري)" else "Modified before yyyy-MM-dd (optional)", dateText(existing?.modifiedBeforeMillis))
    val pathPrefix = field(if (ar) "مسار المجلد المطلوب فحصه (اختياري)" else "Folder path scope (optional)", existing?.pathPrefix.orEmpty())
    val target = field(if (ar) "مسار الوجهة" else "Destination path", existing?.targetPath ?: "/Movies")
    val account = Spinner(this).apply {
        adapter = ArrayAdapter(this@editAutomationRule, android.R.layout.simple_spinner_dropdown_item, profiles.map { it.name + " • " + it.baseUrl })
        val selected = profiles.indexOfFirst { it.baseUrl == (existing?.accountUrl?.takeIf { url -> url.isNotBlank() } ?: activeUrl) }
        setSelection(if (selected >= 0) selected else 0)
    }
    val action = Spinner(this).apply {
        adapter = ArrayAdapter(this@editAutomationRule, android.R.layout.simple_spinner_dropdown_item, if (ar) arrayOf("نسخ", "نقل") else arrayOf("Copy", "Move"))
        setSelection(if (existing?.move == true) 1 else 0)
    }
    val priority = field(if (ar) "الأولوية (الأعلى أولاً)" else "Priority (higher first)", (existing?.priority ?: 0).toString(), true)
    val enabled = CheckBox(this).apply {
        text = if (ar) "القاعدة مفعّلة" else "Rule enabled"
        isChecked = existing?.enabled ?: true
    }
    listOf(name, extension, contains, minSize, maxSize, afterDate, beforeDate, pathPrefix, target, account, action, priority, enabled).forEach(box::addView)
    val formScroll = ScrollView(this).apply { addView(box) }
    DialogThemes.builder(this)
        .setTitle(if (existing == null) if (ar) "إنشاء قاعدة تنظيم" else "Create organization rule" else if (ar) "تعديل قاعدة التنظيم" else "Edit organization rule")
        .setView(formScroll)
        .setNegativeButton(Tr.text(this, "cancel"), null)
        .setPositiveButton(if (ar) "حفظ" else "Save") { _, _ ->
            val minText = minSize.text.toString().trim()
            val maxText = maxSize.text.toString().trim()
            val min = if (minText.isBlank()) null else minText.toLongOrNull()
            val max = if (maxText.isBlank()) null else maxText.toLongOrNull()
            val priorityValue = priority.text.toString().trim().toIntOrNull()
            fun parseDate(text: String, endOfDay: Boolean): Long? = if (text.isBlank()) null else runCatching {
                val date = java.time.LocalDate.parse(text.trim())
                val day = if (endOfDay) date.plusDays(1) else date
                val start = day.atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
                if (endOfDay) start - 1L else start
            }.getOrNull()
            val afterText = afterDate.text.toString().trim()
            val beforeText = beforeDate.text.toString().trim()
            val after = parseDate(afterText, false)
            val before = parseDate(beforeText, true)
            if ((minText.isNotBlank() && min == null) || (maxText.isNotBlank() && max == null) || priorityValue == null ||
                (afterText.isNotBlank() && after == null) || (beforeText.isNotBlank() && before == null)
            ) {
                Toast.makeText(this, if (ar) "تحقق من الحجم والأولوية والتاريخ بصيغة yyyy-MM-dd." else "Check sizes, priority, and dates in yyyy-MM-dd format.", Toast.LENGTH_LONG).show()
                return@setPositiveButton
            }
            val selectedAccount = profiles.getOrNull(account.selectedItemPosition) ?: return@setPositiveButton
            val rule = AutomationRule(
                id = existing?.id ?: 0L,
                name = name.text.toString().trim(),
                extension = extension.text.toString().trim().removePrefix(".").lowercase(Locale.ROOT),
                containsText = contains.text.toString().trim(),
                targetPath = target.text.toString().trim(),
                move = action.selectedItemPosition == 1,
                enabled = enabled.isChecked,
                priority = priorityValue,
                minSizeBytes = min,
                maxSizeBytes = max,
                modifiedBeforeMillis = before,
                modifiedAfterMillis = after,
                pathPrefix = pathPrefix.text.toString().trim(),
                accountUrl = selectedAccount.baseUrl,
                lastRunAtMillis = existing?.lastRunAtMillis,
                lastResult = existing?.lastResult.orEmpty()
            )
            val errors = OrganizationRuleEngine.validate(rule)
            if (errors.isNotEmpty()) {
                Toast.makeText(this, errors.first(), Toast.LENGTH_LONG).show()
                return@setPositiveButton
            }
            if (existing == null) db.saveAutomationRule(rule) else db.updateAutomationRule(rule)
            Toast.makeText(this, if (ar) "تم حفظ القاعدة" else "Rule saved", Toast.LENGTH_SHORT).show()
            renderSection()
        }.show()
}


internal fun MainActivity.previewAutomationRule(rule: AutomationRule) {
    val operationId = rule.lastResult.takeIf { it.startsWith("operation:") }?.substringAfter("operation:")?.substringBefore("|")?.toLongOrNull()
    val activeTask = operationId?.let { id -> db.tasks().firstOrNull { it.id == id } }
    if (activeTask?.status in setOf("Waiting", "Running", "Paused")) {
        Toast.makeText(this, if (LanguageManager.rtl(this)) "هناك تنفيذ سابق لهذه القاعدة قيد العمل." else "A previous run of this rule is still active.", Toast.LENGTH_LONG).show()
        return
    }
    if (!rulePreviewExecutionGate.tryAcquire(rule.id)) {
        Toast.makeText(this, if (LanguageManager.rtl(this)) "فحص هذه القاعدة أو تأكيدها جارٍ بالفعل." else "A preview or confirmation for this rule is already in progress.", Toast.LENGTH_LONG).show()
        return
    }
    val releaseGate = { rulePreviewExecutionGate.release(rule.id) }
    val errors = OrganizationRuleEngine.validate(rule)
    if (errors.isNotEmpty()) {
        releaseGate()
        Toast.makeText(this, errors.first(), Toast.LENGTH_LONG).show()
        return
    }
    val account = accountsRepo.all().firstOrNull { it.baseUrl == rule.accountUrl }
    if (account == null) {
        releaseGate()
        Toast.makeText(this, if (LanguageManager.rtl(this)) "الحساب المرتبط بالقاعدة غير متاح." else "The rule account is unavailable.", Toast.LENGTH_LONG).show()
        return
    }
    val token = accountsRepo.token(account)
    if (token.isBlank()) {
        releaseGate()
        Toast.makeText(this, if (LanguageManager.rtl(this)) "بيانات اعتماد الحساب غير متاحة. أعد تسجيل الدخول." else "Account credentials are unavailable. Sign in again.", Toast.LENGTH_LONG).show()
        return
    }
    val scopePath = rule.pathPrefix.ifBlank { "/" }
    val ruleRepo = OpenListRepository(OpenListApi(ConnectionConfig(account.baseUrl, token)), cache, account.baseUrl)
    val cancellation = RulePreviewCancellation()
    val progress = ProgressBar(this)
    val loading = DialogThemes.builder(this)
        .setTitle(if (LanguageManager.rtl(this)) "فحص كل عناصر المسار" else "Scanning all pages and subfolders")
        .setView(progress)
        .setNegativeButton(Tr.text(this, "cancel")) { _, _ -> cancellation.cancel() }
        .create()
    loading.setOnCancelListener { cancellation.cancel() }
    loading.show()
    Thread {
        try {
            val entries = listAllRemoteEntriesRecursive(ruleRepo, scopePath, cancellation)
            cancellation.checkpoint()
            val candidates = entries.map { FileItem(it.name, it.path, it.isDir, it.size, it.modified, it.type, it.hash, it.url.ifBlank { null }) }
            val matchedFiles = OrganizationRuleEngine.matchingFiles(rule, account.baseUrl, candidates)
            val matchedPaths = matchedFiles.map { it.path }.toSet()
            val matches = entries.filter { it.path in matchedPaths && !it.isDir }
            runOnUiThread {
                loading.dismiss()
                if (cancellation.isCancelled) {
                    db.updateAutomationRulePreview(rule.id, "Preview cancelled")
                    releaseGate()
                    return@runOnUiThread
                }
                if (matches.isEmpty()) {
                    db.updateAutomationRulePreview(rule.id, "No matches")
                    releaseGate()
                    Toast.makeText(this, if (LanguageManager.rtl(this)) "لا توجد ملفات مطابقة." else "No matching files.", Toast.LENGTH_LONG).show()
                    renderSection()
                    return@runOnUiThread
                }
                db.updateAutomationRulePreview(rule.id, "Previewed " + matches.size + " files; not executed")
                val bytes = matches.sumOf { it.size.coerceAtLeast(0L) }
                val summary = "${matches.size} files • ${insights.readable(bytes)}\n${account.name}: $scopePath → ${rule.targetPath}\n\n${RulePreviewDetails.allPaths(matches.map { it.path })}"
                val previewScroll = ScrollView(this).apply { isFillViewport = true }
                val previewText = UiKit.text(this, summary, 13f, Ds.ink()).apply { setPadding(dp(12), dp(8), dp(12), dp(8)) }
                previewScroll.addView(previewText)
                val previewDialog = DialogThemes.builder(this)
                    .setTitle(rule.name)
                    .setView(previewScroll)
                    .setNegativeButton(Tr.text(this, "cancel")) { _, _ -> releaseGate() }
                    .setPositiveButton(if (rule.move) if (LanguageManager.rtl(this)) "متابعة النقل" else "Continue move" else if (LanguageManager.rtl(this)) "متابعة النسخ" else "Continue copy") { _, _ ->
                        preflightAccountTransfer(
                            matches, account, scopePath, account, rule.targetPath, rule.move,
                            onAccepted = { acceptedOperationId ->
                                db.updateAutomationRuleRun(rule.id, "operation:" + acceptedOperationId + "|Queued " + matches.size + " files")
                                releaseGate()
                            },
                            onItemResult = { itemOperationId, item, success, error ->
                                val status = if (success) "Completed" else if (error?.startsWith("Not attempted") == true) "Not attempted" else "Failed"
                                db.recordAutomationRuleItemResult(rule.id, itemOperationId, item.path, status, error.orEmpty())
                            },
                            onCancelled = releaseGate
                        )
                    }.create()
                previewDialog.setOnCancelListener { releaseGate() }
                previewDialog.show()
            }
        } catch (error: Exception) {
            runOnUiThread {
                loading.dismiss()
                if (cancellation.isCancelled || error is InterruptedException) {
                    db.updateAutomationRulePreview(rule.id, "Preview cancelled")
                } else {
                    db.updateAutomationRulePreview(rule.id, "Preview failed")
                    showError(error)
                }
                releaseGate()
            }
        }
    }.start()
}


internal fun MainActivity.batchWorkflowSection(page:LinearLayout){
    val ar=LanguageManager.rtl(this)
    page.addView(UiKit.text(this,if(ar)"الأوامر الجماعية المحفوظة" else "Saved batch workflows",20f,Ds.ink(),true))
    page.addView(UiKit.text(this,if(ar)"تصفية حسب الامتداد أو الاسم، ثم إعادة تسمية اختيارية ونسخ أو نقل. كل تشغيل يبدأ بمعاينة." else "Filter by extension or name, optionally rename, then copy or move. Every run starts with a preview.",13f,Ds.muted()))
    page.addView(UiKit.button(this,if(ar)"＋ إنشاء أمر جماعي" else "＋ Create workflow",true){editWorkflow(null)})
    val rows=db.workflows()
    if(rows.isEmpty())page.addView(UiKit.text(this,if(ar)"لا توجد أوامر جماعية محفوظة." else "No saved workflows yet.",13f,Ds.muted()))
    rows.forEach{workflow->
        val card=UiKit.card(this)
        card.addView(UiKit.text(this,workflow.name,17f,Ds.ink(),true))
        val renameLabel=when(workflow.renameMode){0->"prefix ${workflow.first}";1->"suffix ${workflow.first}";2->"replace ${workflow.first} → ${workflow.second}";else->"keep names"}
        card.addView(UiKit.text(this,"${workflow.extension.ifBlank{"*"}} • ${workflow.containsText.ifBlank{"any name"}} • $renameLabel • ${workflow.action}${if(workflow.action!="NONE")" → ${workflow.targetPath}" else ""}",12f,Ds.muted()))
        card.addView(UiKit.row(this,UiKit.button(this,if(ar)"معاينة وتشغيل" else "Preview & run",true){previewWorkflow(workflow)},UiKit.button(this,if(ar)"تعديل" else "Edit"){editWorkflow(workflow)}))
        card.addView(UiKit.button(this,if(ar)"حذف" else "Delete"){deleteWithConfirmation(DeleteKind.SAVED_ITEM,if(ar)"حذف الأمر المحفوظ؟" else "Delete this saved workflow?"){db.removeWorkflow(workflow.id);renderSection()}})
        addCard(page,card)
    }
}

internal fun MainActivity.editWorkflow(existing:SavedWorkflow?){
    val ar=LanguageManager.rtl(this);val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(8))}
    fun field(hint:String,value:String="")=EditText(this).apply{this.hint=hint;setSingleLine();setText(value);UiKit.styleInput(this)}
    val name=field(if(ar)"اسم الأمر" else "Workflow name",existing?.name.orEmpty())
    val ext=field(if(ar)"الامتداد (اختياري)" else "Extension (optional)",existing?.extension.orEmpty())
    val contains=field(if(ar)"الاسم يحتوي (اختياري)" else "Name contains (optional)",existing?.containsText.orEmpty())
    val rename=Spinner(this).apply{adapter=ArrayAdapter(this@editWorkflow,android.R.layout.simple_spinner_dropdown_item,if(ar)arrayOf("بدون إعادة تسمية","إضافة بادئة","إضافة لاحقة","استبدال نص")else arrayOf("Keep names","Add prefix","Add suffix","Find and replace"));setSelection((existing?.renameMode?:-1)+1)}
    val first=field(if(ar)"بادئة / لاحقة / النص المطلوب" else "Prefix / suffix / text to find",existing?.first.orEmpty())
    val second=field(if(ar)"النص البديل (للاستبدال)" else "Replacement text (for replace)",existing?.second.orEmpty())
    val action=Spinner(this).apply{adapter=ArrayAdapter(this@editWorkflow,android.R.layout.simple_spinner_dropdown_item,if(ar)arrayOf("بدون نقل أو نسخ","نسخ إلى الوجهة","نقل إلى الوجهة")else arrayOf("No transfer","Copy to destination","Move to destination"));setSelection(when(existing?.action){"COPY"->1;"MOVE"->2;else->0})}
    val target=field(if(ar)"مسار الوجهة المطلوب للنسخ أو النقل" else "Destination path for copy or move",existing?.targetPath?:"/Movies")
    listOf(name,ext,contains,rename,first,second,action,target).forEach(box::addView)
    DialogThemes.builder(this).setTitle(if(ar)"إعداد الأمر الجماعي" else "Configure workflow").setView(box).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"حفظ" else "Save"){_,_->
        val n=name.text.toString().trim();val e=ext.text.toString().trim().removePrefix(".").lowercase(Locale.ROOT);val c=contains.text.toString().trim();val mode=rename.selectedItemPosition-1;val a=first.text.toString();val b=second.text.toString();val op=arrayOf("NONE","COPY","MOVE")[action.selectedItemPosition];val dst=target.text.toString().trim()
        if(n.isBlank()||(e.isBlank()&&c.isBlank())){Toast.makeText(this,if(ar)"أدخل اسم الأمر وشرطًا واحدًا على الأقل." else "Enter a name and at least one filter.",Toast.LENGTH_LONG).show();return@setPositiveButton}
        if(mode>=0&&a.isBlank()){Toast.makeText(this,if(ar)"أدخل نص إعادة التسمية." else "Enter a rename value.",Toast.LENGTH_LONG).show();return@setPositiveButton}
        if(op!="NONE"&&(!dst.startsWith('/')||dst.contains(".."))){Toast.makeText(this,if(ar)"مسار الوجهة غير صالح." else "Enter a valid absolute destination path.",Toast.LENGTH_LONG).show();return@setPositiveButton}
        val workflow=SavedWorkflow(existing?.id?:0L,n,e,c,mode,a,b,op,if(op=="NONE")"" else dst);if(existing==null)db.saveWorkflow(workflow)else db.updateWorkflow(workflow);renderSection()
    }.show()
}

internal fun MainActivity.previewWorkflow(workflow:SavedWorkflow){
    val repo=repository?:return
    val account=accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return
    val ar=LanguageManager.rtl(this)
    val dest=if(workflow.action=="NONE")remotePath else workflow.targetPath.trim().trimEnd('/').ifBlank{"/"}
    if(workflow.action!="NONE"&&!dest.startsWith('/')){
        Toast.makeText(this,if(ar)"مسار الوجهة غير صالح." else "Destination path must be absolute.",Toast.LENGTH_LONG).show();return
    }
    val progress=ProgressBar(this)
    val checking=DialogThemes.builder(this).setTitle(if(ar)"تحميل العناصر وفحص التعارضات" else "Loading entries and checking conflicts").setView(progress)
        .setNegativeButton(Tr.text(this,"cancel"),null).create()
    checking.show()
    Thread{try{
        val allEntries=listAllRemoteEntries(repo,remotePath)
        val matched=allEntries.filter{(workflow.extension.isBlank()||it.name.substringAfterLast('.').equals(workflow.extension,true))&&(workflow.containsText.isBlank()||it.name.contains(workflow.containsText,true))}
        if(matched.isEmpty())throw IllegalStateException(if(ar)"لا توجد عناصر مطابقة في المجلد المفتوح." else "No matching entries in the open folder.")
        val unsafe=matched.firstOrNull{item->
            !RemoteRenamePolicy.isSafeSegment(item.name)||!item.path.startsWith('/')||
                item.path.split('/').drop(1).any{segment->segment.isNotEmpty()&&!RemoteRenamePolicy.isSafeSegment(segment)}
        }
        if(unsafe!=null)throw IllegalStateException("Unsafe source path: ${unsafe.path}")
        if(workflow.renameMode==2&&workflow.first.isBlank())throw IllegalStateException(if(ar)"أدخل النص المطلوب استبداله." else "The text to find cannot be blank.")
        val changes=matched.map{item->
            val extension=item.name.substringAfterLast('.',"").takeIf{!item.isDir&&item.name.lastIndexOf('.')>0&&item.name.lastIndexOf('.')<item.name.lastIndex}
            val base=if(extension==null)item.name else item.name.removeSuffix(".$extension")
            val next=when(workflow.renameMode){0->workflow.first+base;1->base+workflow.first;2->base.replace(workflow.first,workflow.second,true);else->base}
            val newName=if(extension!=null&&!next.endsWith(".$extension",true))"$next.$extension" else next
            item to newName
        }
        val transformed=changes.filter{it.first.name!=it.second}
        transformed.forEach{(item,newName)->
            val validation=RemoteRenamePolicy.validate(item.name,newName,item.isDir)
            if(validation.name!=newName)throw IllegalStateException(if(ar)"أحد أسماء إعادة التسمية غير صالح." else "A generated rename is invalid.")
        }
        val sourceGroups=matched.groupBy{it.path.substringBeforeLast('/').ifBlank{"/"}}
        val sourceNamesByParent=mutableMapOf<String,Set<String>>()
        sourceGroups.forEach{(parent,group)->
            val listing=when(val result=repo.list(parent,1,200,true)){
                is ApiResult.Success->result.value
                is ApiResult.Failure->throw IllegalStateException("Cannot access source folder $parent: ${result.message}")
                else->throw IllegalStateException("Source folder check did not finish")
            }
            if((transformed.isNotEmpty()||workflow.action=="MOVE")&&!listing.writable)throw IllegalStateException("Source folder is not writable: $parent")
            val names=listAllRemoteNames(repo,parent)
            val missing=group.firstOrNull{it.name.lowercase(Locale.ROOT) !in names}
            if(missing!=null)throw IllegalStateException("Source item is missing: ${missing.path}")
            sourceNamesByParent[parent]=names
        }
        val duplicateRenameTargets=transformed.groupBy{it.first.path.substringBeforeLast('/').ifBlank{"/"}}.values.any{group->
            group.map{it.second.lowercase(Locale.ROOT)}.distinct().size!=group.size
        }
        val renameConflict=duplicateRenameTargets||transformed.any{(item,newName)->
            val parent=item.path.substringBeforeLast('/').ifBlank{"/"}
            newName.lowercase(Locale.ROOT) in sourceNamesByParent[parent].orEmpty()&&newName.lowercase(Locale.ROOT)!=item.name.lowercase(Locale.ROOT)
        }
        var transferConflict=false
        if(workflow.action!="NONE"){
            val pathProblem=RemoteTransferPathPolicy.validate(activeUrl,remotePath,matched.map{RemoteEntry(it.name,it.path,it.isDir,it.size,it.modified,it.url,it.type,it.hash)},activeUrl,dest)
            if(pathProblem!=null)throw IllegalStateException(pathProblem)
            val targetListing=when(val result=repo.list(dest,1,200,true)){
                is ApiResult.Success->result.value
                is ApiResult.Failure->throw IllegalStateException("Cannot inspect destination: ${result.message}")
                else->throw IllegalStateException("Destination listing did not finish")
            }
            if(!targetListing.writable)throw IllegalStateException("Destination folder is not writable: $dest")
            val destNames=listAllRemoteNames(repo,dest)
            val planned=changes.map{(item,newName)->RemoteEntry(newName,item.path.substringBeforeLast('/').ifBlank{"/"}+"/"+newName,item.isDir,item.size,item.modified,item.url,item.type,item.hash)}
            transferConflict=BulkTransferPreflightPolicy.evaluate(planned,destNames).conflicts.isNotEmpty()
        }
        val conflict=renameConflict||transferConflict
        val preview=changes.take(30).joinToString("\n"){(item,new)->if(item.name==new)item.name else "${item.name} → $new"}+(if(changes.size>30)"\n…" else "")+"\n\n${matched.size} entries • ${insights.readable(matched.sumOf{it.size})}"+(if(workflow.action!="NONE")"\n${account.name}: $remotePath → ${account.name}: $dest" else "")+(if(conflict)"\n\n${if(ar)"يوجد تعارض في الأسماء؛ لن يتغير شيء." else "A name conflict exists. Nothing will change."}" else "")
        runOnUiThread{
            checking.dismiss()
            val dialog=DialogThemes.builder(this).setTitle(workflow.name).setMessage(preview).setNegativeButton(Tr.text(this,"cancel"),null)
            if(!conflict)dialog.setPositiveButton(if(ar)"تأكيد التنفيذ" else "Confirm and run"){_,_->
                val taskTotal=(transformed.size+(if(workflow.action!="NONE")matched.size else 0)).coerceAtLeast(1)
                operationQueue.enqueue("Workflow: ${workflow.name}",remotePath,dest,taskTotal,accountUrls=setOf(activeUrl)){ctx->
                    val request=RequestCancellation();ctx.onCancel{request.cancel()}
                    transformed.forEachIndexed{index,(item,newName)->
                        ctx.checkpoint()
                        when(val result=repo.rename(item.path,newName,request)){
                            is ApiResult.Success->ctx.progress(index+1)
                            is ApiResult.Failure->throw IllegalStateException(result.message)
                            else->throw IllegalStateException("Rename step did not finish")
                        }
                    }
                    if(workflow.action!="NONE"){
                        changes.forEachIndexed{index,(item,newName)->
                            ctx.checkpoint()
                            val parent=item.path.substringBeforeLast('/').ifBlank{"/"}
                            val transfer=if(workflow.action=="MOVE")repo.move(parent,dest,listOf(newName),request)else repo.copy(parent,dest,listOf(newName),request)
                            when(transfer){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException(transfer.message);else->throw IllegalStateException("Transfer step did not finish")}
                            val verified=repo.details(dest.trimEnd('/')+"/"+newName,request)
                            if(verified !is ApiResult.Success)throw IllegalStateException("Verification failed: $newName")
                            if(!verified.value.item.isDirectory&&verified.value.item.size!=item.size)throw IllegalStateException("Size verification failed: $newName")
                            ctx.progress(transformed.size+index+1)
                        }
                    }else if(transformed.isEmpty())ctx.progress(1)
                    repo.invalidate(remotePath);if(dest!=remotePath)repo.invalidate(dest)
                }
                section=Sections.OPERATIONS;renderSection()
            }
            dialog.show()
        }
    }catch(error:Exception){runOnUiThread{if(checking.isShowing)checking.dismiss();showError(error)}}}.start()
}
// Item 79: first-seen stamps from the saved remote inventory,
// keyed by canonical path for VodLibraryPresentation sorting.
