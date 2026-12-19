package com.samavod.vod

import android.content.Intent
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

// Item 13 section 13: local library, organizing and duplicates, extracted
// verbatim from MainActivity as extension functions (no behavior, text or
// ordering change). Members they use were widened private -> internal;
// flattenItems stays an internal extension on List<RemoteDuplicateGroup>,
// and document launches go through startActivityForResultInternal.

internal fun MainActivity.library(){val p=page(if(section==Sections.SCAN)Tr.text(this,"scan") else Tr.text(this,"library"),"${db.count()} ${Tr.text(this,"scanProgress")}");space(p,12);val controls=UiKit.card(this);controls.addView(UiKit.button(this,"＋   ${Tr.text(this,"choose")}",true){pickFolder()});if(scanning){space(controls,8);controls.addView(UiKit.text(this,"${Tr.text(this,"loading")} $scanCount ${Tr.text(this,"scanProgress")}",14f,Ds.BRAND,true).apply{tag="scan_progress"});controls.addView(UiKit.row(this,UiKit.button(this,if(scanPaused)"▶  ${if(LanguageManager.rtl(this))"متابعة" else "Resume"}" else "Ⅱ  ${if(LanguageManager.rtl(this))"إيقاف مؤقت" else "Pause"}"){scanPaused=!scanPaused;engine.pause(scanPaused);renderSection()},UiKit.button(this,"■  ${if(LanguageManager.rtl(this))"إلغاء" else "Cancel"}"){engine.cancel();scanning=false;scanPaused=false;renderSection()}))};addCard(p,controls)
    val search=EditText(this).apply{hint=Tr.text(this@library,"search");textSize=15f;UiKit.styleInput(this);setSingleLine();setText(query);addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){query=s?.toString().orEmpty();renderList(p)};override fun afterTextChanged(s:Editable?){}})};p.addView(search,LinearLayout.LayoutParams(-1,dp(48)));val chips=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf("all","video","audio").forEach{k->chips.addView(UiKit.button(this,Tr.text(this,k),filter==k){filter=k;renderSection()},LinearLayout.LayoutParams(0,dp(48),1f))};p.addView(chips);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="items"};p.addView(list);fillItems(list);scroll(p)}
private fun MainActivity.renderList(page:LinearLayout){(page.findViewWithTag<LinearLayout>("items"))?.let(::fillItems)}
private fun MainActivity.fillItems(list:LinearLayout){list.removeAllViews();val items=db.items(query,filter);if(items.isEmpty()){addCard(list,UiKit.card(this).apply{addView(UiKit.text(this@fillItems,Tr.text(this@fillItems,"empty"),14f,Ds.muted()))});return};if(selected.isNotEmpty())list.addView(UiKit.row(this,UiKit.button(this,"✎  ${if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename"}"){renameSelected()},UiKit.button(this,"⇄  ${if(LanguageManager.rtl(this))"تنظيم" else "Organize"}"){organizeSelected()},UiKit.button(this,"⌫  ${Tr.text(this,"delete")} (${selected.size})",true){confirmDelete(selected.toSet())}))
    items.forEach{item->val c=UiKit.card(this);val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val box=CheckBox(this).apply{isChecked=selected.contains(item.uri);buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(checked)selected.add(item.uri)else selected.remove(item.uri);if(body.childCount>0)renderSection()}};row.addView(box);val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};details.addView(UiKit.text(this@fillItems,item.name,15f,Ds.ink(),true));details.addView(UiKit.text(this@fillItems,"${item.mime}  ·  ${insights.readable(item.size)}",12f,Ds.muted()));row.addView(details,LinearLayout.LayoutParams(0,-2,1f));c.addView(row);addCard(list,c)}}
internal fun MainActivity.pickFolder(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResultInternal(i,41)}
private fun MainActivity.organizeSelected(){DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تنظيم الملفات" else "Organize files").setItems(arrayOf(if(LanguageManager.rtl(this))"نسخ إلى مجلد" else "Copy to folder",if(LanguageManager.rtl(this))"نقل إلى مجلد" else "Move to folder")){_,which->organizingMove=which==1;val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResultInternal(i,42)}.setNegativeButton(Tr.text(this,"cancel"),null).show()}
internal fun MainActivity.organize(target:Uri){val items=db.items().filter{it.uri in selected};Thread{val done=items.count{files.copy(it,target,organizingMove)};runOnUiThread{selected.clear();Toast.makeText(this,"$done ${Tr.text(this,"done")}",Toast.LENGTH_SHORT).show();renderSection()}}.start()}
internal fun MainActivity.startScan(uri:Uri){scanning=true;scanPaused=false;scanCount=0;scanLastUiUpdate=0L;section=Sections.SCAN;renderSection();engine.scan(uri,{n,name->scanCount=n;val now=android.os.SystemClock.elapsedRealtime();if(now-scanLastUiUpdate>=300L||n==1){scanLastUiUpdate=now;runOnUiThread{body.findViewWithTag<TextView>("scan_progress")?.text="$n • $name"}}},{result->runOnUiThread{scanning=false;scanPaused=false;val ar=LanguageManager.rtl(this);val message=LocalScanResultPresenter.present(result,ar).message;Toast.makeText(this,message,Toast.LENGTH_LONG).show();renderSection()}})}
private fun MainActivity.confirmDelete(uris:Set<String>){deleteWithConfirmation(DeleteKind.LOCAL_FILES,Tr.text(this,"confirmDelete")){val safe=DuplicateCleanupPolicy.safeSelection(cleanup.groups(),uris);val protectedCount=uris.size-safe.size;val n=cleanup.remove(uris);selected.clear();val detail=if(protectedCount>0)" • $protectedCount kept" else "";Toast.makeText(this,"$n ${Tr.text(this,"done")}$detail",Toast.LENGTH_SHORT).show();renderSection()}}
private fun MainActivity.confirmDuplicateDelete(uris:Set<String>){
    if(uris.isEmpty())return
    val ar=LanguageManager.rtl(this)
    val plan=cleanup.previewDuplicates(uris)
    val current=db.items().associateBy{it.uri}
    val deleting=plan.deletableUris.mapNotNull{current[it]}
    val retained=plan.retainedUris.mapNotNull{current[it]}
    if(deleting.isEmpty()){
        Toast.makeText(this,if(ar)"لم تعد العناصر المحددة ضمن مجموعة مكررات قابلة للحذف." else "The selection is no longer part of a deletable duplicate group.",Toast.LENGTH_LONG).show()
        return
    }
    val paths=deleting.joinToString("\n"){ "${it.name}\n${it.uri}" }
    val kept=retained.joinToString("\n"){ "${it.name}\n${it.uri}" }
    val stale=plan.staleUris.joinToString("\n")
    val message=if(ar)
        "سيتم حذف ${deleting.size} عنصر بعد إعادة التحقق من وجوده ومن بقاء نسخة أخرى.\n\nالعناصر المحددة:\n$paths\n\nالنسخ التي ستبقى:\n$kept\n\nالعناصر القديمة/غير الموجودة في مجموعات المكررات الحالية:\n$stale"
    else
        "${deleting.size} item(s) will be deleted only after rechecking each document and retaining a verified copy.\n\nSelected items:\n$paths\n\nCopies to retain:\n$kept\n\nStale/non-duplicate selections skipped:\n$stale"
    DialogThemes.builder(this).setTitle(if(ar)"تأكيد تنظيف المكررات" else "Confirm duplicate cleanup")
        .setMessage(message).setNegativeButton(Tr.text(this,"cancel"),null)
        .setPositiveButton(Tr.text(this,"delete")){_,_->
            Thread{
                val result=cleanup.removeDuplicates(uris)
                runOnUiThread{
                    dupeSelected.clear()
                    fun describe(uris:Set<String>)=uris.sorted().joinToString("\n\n"){uri->current[uri]?.let{"${it.name}\n${it.uri}"}?:uri}
                    val deleted=describe(result.deletedUris)
                    val failed=describe(result.failedUris)
                    val skipped=describe(result.skippedUris)
                    val retained=describe(result.retainedUris)
                    val summary=if(ar)
                        "حُذف: ${result.deletedUris.size}\nفشل: ${result.failedUris.size}\nتم التجاوز/تعذر التحقق: ${result.skippedUris.size}\nنسخ محفوظة: ${result.retainedUris.size}"+
                            (if(deleted.isNotBlank())"\n\nالعناصر المحذوفة:\n$deleted" else "")+
                            (if(failed.isNotBlank())"\n\nالعناصر التي فشل حذفها:\n$failed" else "")+
                            (if(skipped.isNotBlank())"\n\nالعناصر التي تم تجاوزها:\n$skipped" else "")+
                            (if(retained.isNotBlank())"\n\nالنسخ التي بقيت محفوظة:\n$retained" else "")
                    else
                        "Deleted: ${result.deletedUris.size}\nFailed: ${result.failedUris.size}\nSkipped/unverified: ${result.skippedUris.size}\nCopies retained: ${result.retainedUris.size}"+
                            (if(deleted.isNotBlank())"\n\nDeleted items:\n$deleted" else "")+
                            (if(failed.isNotBlank())"\n\nFailed items:\n$failed" else "")+
                            (if(skipped.isNotBlank())"\n\nSkipped items:\n$skipped" else "")+
                            (if(retained.isNotBlank())"\n\nRetained copies:\n$retained" else "")
                    DialogThemes.builder(this).setTitle(if(ar)"نتيجة تنظيف المكررات" else "Duplicate cleanup result")
                        .setMessage(summary).setPositiveButton(Tr.text(this,"done"),null).show()
                    renderSection()
                }
            }.start()
        }.show()
}
private fun MainActivity.renameSelected(){val item=db.items().find{it.uri in selected}?:return;val input=EditText(this).apply{setText(item.name);UiKit.styleInput(this)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename").setView(input).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->if(files.rename(item,input.text.toString())){selected.clear();renderSection()}}.show()}
internal fun MainActivity.duplicates(){
    val ar=LanguageManager.rtl(this);val p=page(Tr.text(this,"duplicates"),if(ar)"لن يحذف التطبيق شيئًا إلا بعد تحديدك وتأكيدك." else "Nothing is deleted until you select it and confirm.")
    val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};content.addView(ProgressBar(this));content.addView(UiKit.text(this,if(ar)"جارٍ تحليل فهارس التكرار…" else "Analyzing duplicate indexes…",14f,Ds.muted()));p.addView(content);scroll(p)
    Thread{val local=cleanup.groups();val cloud=accountsRepo.all().flatMap{account->db.remoteInventory(account.baseUrl).map{account to it}};cloud.groupBy{it.first}.forEach{(account,rows)->cacheIndexedSizes(account,rows.map{it.second})};val groups=DuplicateManager().remoteGroups(cloud);runOnUiThread{
        content.removeAllViews();content.addView(UiKit.text(this,if(ar)"الملفات المحلية المتطابقة" else "Exact local duplicates",17f,Ds.ink(),true))
        if(local.isEmpty())content.addView(UiKit.text(this,Tr.text(this,"noDupes"),14f,Ds.muted()))
        local.forEach{group->val card=UiKit.card(this);card.addView(UiKit.text(this,"${group.size} × ${group.first().name}",15f,Ds.ink(),true));card.addView(UiKit.text(this,"${insights.readable(cleanup.reclaimable(group))} recoverable",12f,Ds.teal()));group.forEach{item->val line=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val box=CheckBox(this).apply{isChecked=item.uri in dupeSelected;buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(checked)dupeSelected.add(item.uri)else dupeSelected.remove(item.uri)}};line.addView(box);line.addView(UiKit.text(this@duplicates,"${item.name}  •  ${insights.readable(item.size)}\n${item.uri}",12f,Ds.muted()).apply{setTextIsSelectable(true)});card.addView(line)};addCard(content,card)}
        if(local.isNotEmpty()){content.addView(UiKit.button(this,Tr.text(this,"select")){dupeSelected.clear();local.forEach{dupeSelected.addAll(cleanup.autoSelect(it))};renderSection()});content.addView(UiKit.button(this,"⌫  ${Tr.text(this,"clean")} (${dupeSelected.size})",true){confirmDuplicateDelete(dupeSelected.toSet())})}
        space(content,16);content.addView(UiKit.text(this,if(ar)"التكرارات السحابية • ملفات ومجلدات" else "Cloud duplicates • files and folders",17f,Ds.ink(),true))
        if(cloud.isEmpty())content.addView(UiKit.text(this,if(ar)"افحص مكتبات الحسابات لاكتشاف الملفات." else "Scan account libraries to find duplicates.",13f,Ds.muted()))
        groups.forEach{group->val card=UiKit.card(this);card.addView(UiKit.text(this,"${if(group.folder)"📁" else "${group.items.size} ×"}  ${group.signature}",15f,Ds.ink(),true));val confidenceLabel=when{group.folder->if(ar)"مجلدات • تطابق اسم فقط؛ لا حذف من اقتراحات المكررات" else "Folders • name-only match; cleanup disabled";group.confidence=="hash match"->if(ar)"تطابق مؤكد • بصمة المحتوى" else "Confirmed match • content hash";group.confidence=="normalized name + size"->if(ar)"تطابق محتمل • الاسم والحجم فقط" else "Possible match • normalized name + size";else->if(ar)"تطابق محتمل • يلزم فحص المحتوى" else "Possible match • inspect contents"};card.addView(UiKit.text(this,"$confidenceLabel • ${if(group.folder)if(ar)"قارن المحتويات يدوياً" else "compare contents manually" else insights.readable(group.items.firstOrNull()?.let{indexedSize(it.account,it.file)}?:0)}",12f,Ds.teal()));group.items.forEach{candidate->val key=candidate.account.baseUrl+"::"+candidate.file.path;val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val protected=AccountSafety.isProtected(candidate.account);val box=CheckBox(this).apply{isEnabled=!group.folder;isChecked=!group.folder&&key in cloudDuplicateSelected;buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(group.folder){isChecked=false;cloudDuplicateSelected.remove(key)}else if(checked)cloudDuplicateSelected.add(key)else cloudDuplicateSelected.remove(key)}};row.addView(box);row.addView(UiKit.text(this@duplicates,"${candidate.account.name}${if(protected)" 🔒" else ""}\n${candidate.file.path}  •  ${insights.readable(indexedSize(candidate.account,candidate.file))}  •  ${candidate.file.modified}",12f,Ds.muted()),LinearLayout.LayoutParams(0,-2,1f));card.addView(row)};card.addView(UiKit.button(this,if(ar)"مراجعة آمنة للمجموعة" else "Review group safely"){showDuplicateGroupReview(group)});addCard(content,card)}
        if(groups.isNotEmpty()){content.addView(UiKit.button(this,if(ar)"تحديد النسخ الأقدم" else "Select older copies"){cloudDuplicateSelected.clear();cloudDuplicateSelected.addAll(CloudDuplicateCleanupPolicy.olderKeys(groups));renderSection()});content.addView(UiKit.button(this,if(ar)"حذف المحدد (${cloudDuplicateSelected.size})" else "Delete selected (${cloudDuplicateSelected.size})",true){confirmCloudDuplicateDelete(groups,cloudDuplicateSelected.toSet())})}
    }}.start()
}
private fun MainActivity.showDuplicateGroupReview(group:RemoteDuplicateGroup){
    val ar=LanguageManager.rtl(this)
    val rows=group.items.joinToString("\n\n"){candidate->
        val tier=AccountSafety.tierFor(candidate.account.name,candidate.account.tier)
        val kind=if(AccountSafety.isCompleted(candidate.account.name))if(ar)"حساب مكتمل • محمي" else "Completed • protected" else if(AccountSafety.isTemporary(candidate.account.name))if(ar)"حساب مؤقت" else "Temporary" else tier
        "${candidate.account.name} • $kind\n${candidate.file.path}\n${insights.readable(indexedSize(candidate.account,candidate.file))} • ${candidate.file.modified}"
    }
    DialogThemes.builder(this).setTitle(if(ar)"مراجعة آمنة للمجموعة" else "Safe group review")
        .setMessage("${group.signature}\n${if(ar)"عدد النسخ" else "Copies"}: ${group.items.size}\n\n$rows\n\n${if(group.folder)if(ar)"هذا اقتراح مبني على تطابق الاسم فقط؛ لم تتم مقارنة محتويات المجلدات، لذلك لا يمكن حذفها من اقتراحات المكررات. افتح كل مجلد وقارن محتوياته يدوياً." else "This is a name-only suggestion; folder contents were not compared, so deletion from duplicate suggestions is disabled. Open and compare each folder manually." else if(ar)"الفحص لا يحذف أو يعدل أي ملف. راجع المسارات واختر الملفات يدوياً ثم أكد الحذف." else "Scanning never deletes or changes files. Review full paths, select files manually, then confirm deletion."}")
        .setPositiveButton(Tr.text(this,"done"),null).show()
}

internal fun List<RemoteDuplicateGroup>.flattenItems(keys:Set<String>):List<CloudDuplicateItem> = flatMap{it.items}.filter{it.account.baseUrl+"::"+it.file.path in keys}
private fun MainActivity.confirmCloudDuplicateDelete(groups:List<RemoteDuplicateGroup>,requestedKeys:Set<String>){
    val plan=CloudDuplicateCleanupPolicy.plan(groups,requestedKeys)
    val candidates=groups.flatMap{it.items}.associateBy{CloudDuplicateCleanupPolicy.key(it)}
    val items=plan.deletableKeys.mapNotNull{candidates[it]}
    val retained=plan.retainedKeys.mapNotNull{candidates[it]}
    if(items.isEmpty()){
        if(plan.reviewOnlyKeys.isNotEmpty())Toast.makeText(this,if(LanguageManager.rtl(this))"مجموعات المجلدات للمراجعة فقط؛ لا يمكن حذفها من اقتراحات المكررات." else "Folder groups are review-only and cannot be deleted from duplicate suggestions.",Toast.LENGTH_LONG).show()
        return
    }
    val ar=LanguageManager.rtl(this)
    val confidenceByKey=groups.flatMap{group->group.items.map{CloudDuplicateCleanupPolicy.key(it) to group.confidence}}.toMap()
    val paths=items.joinToString("\n\n"){item->
        val confidence=confidenceByKey[CloudDuplicateCleanupPolicy.key(item)]
        val note=when(confidence){
            "hash match"->if(ar)"تطابق مؤكد ببصمة المحتوى" else "Confirmed content-hash match"
            "normalized name + size"->if(ar)"تطابق محتمل: الاسم والحجم فقط؛ المحتوى غير مثبت" else "Possible match: name + size only; content is not verified"
            else->if(ar)"تطابق يحتاج مراجعة" else "Match requires review"
        }
        "${item.account.name}\n${item.file.path}".let{"$note\n$it"}
    }
    val kept=retained.joinToString("\n\n"){ "${it.account.name}\n${it.file.path}" }
    val message="${items.size} items • ${insights.readable(items.sumOf{indexedSize(it.account,it.file)})}\n"+
        "${if(ar)"نسخ محفوظة" else "Copies retained"}: ${retained.size}\n\n"+
        "${if(ar)"المسارات التي ستُحذف بعد إعادة التحقق:" else "Paths to delete after revalidation:"}\n$paths\n\n"+
        "${if(ar)"المسارات التي ستبقى:" else "Paths to retain:"}\n$kept\n\n"+
        "${if(ar)"الحسابات المكتملة تتطلب تأكيداً إضافياً بكتابة اسم الحساب قبل الحذف." else "Completed accounts require typing the account name before deletion."}"
    DialogThemes.builder(this).setTitle(if(ar)"مراجعة حذف النسخ المحددة" else "Review selected duplicate deletion")
        .setMessage(message).setNegativeButton(Tr.text(this,"cancel"),null)
        .setPositiveButton(Tr.text(this,"delete")){_,_->
            confirmAccountsForDestructiveAction(items.map{it.account},if(ar)"الحذف" else "delete"){
                val profiles=accountsRepo.all().associateBy{it.baseUrl}
                operationQueue.enqueue("Delete cloud duplicates","${items.size} selected","",items.size,accountUrls=items.map{it.account.baseUrl}.toSet()){ctx->
                    val repositories=mutableMapOf<String,OpenListRepository>()
                    fun repositoryFor(candidate:CloudDuplicateItem):OpenListRepository{
                        val profile=profiles[candidate.account.baseUrl]?:throw IllegalStateException("Account is no longer saved: ${candidate.account.baseUrl}")
                        return repositories.getOrPut(profile.baseUrl){OpenListRepository(OpenListApi(ConnectionConfig(profile.baseUrl,accountsRepo.token(profile))),cache,profile.baseUrl)}
                    }
                    fun verifyCandidate(candidate:CloudDuplicateItem){
                        ctx.checkpoint()
                        val detail = repositoryFor(candidate).details(candidate.file.path)
                        CloudDuplicateCleanupPolicy.throwIfCancelled(detail)
                        when(detail){
                            is ApiResult.Success->if(!CloudDuplicateCleanupPolicy.matchesSnapshot(candidate,detail.value.item))throw IllegalStateException("Duplicate changed since the scan: ${candidate.file.path}")
                            is ApiResult.Failure->throw IllegalStateException("Could not revalidate ${candidate.file.path}: ${detail.message}")
                            ApiResult.Loading->throw IllegalStateException("Could not revalidate ${candidate.file.path}: request is still loading")
                            ApiResult.Cancelled->throw InterruptedException("Cloud duplicate verification cancelled")
                        }
                    }
                    val failures = mutableListOf<String>()
                    var deletedCount = 0
                    CloudDuplicateCleanupExecutor.execute(
                        candidates = items,
                        attempt = { candidate ->
                            ctx.checkpoint()
                            val candidateKey = CloudDuplicateCleanupPolicy.key(candidate)
                            val group = groups.firstOrNull {
                                !it.folder && it.items.any { CloudDuplicateCleanupPolicy.key(it) == candidateKey }
                            } ?: throw IllegalStateException("Duplicate group is no longer available: ${candidate.file.path}")
                            val survivor = group.items.firstOrNull {
                                CloudDuplicateCleanupPolicy.key(it) in plan.retainedKeys
                            } ?: throw IllegalStateException("No retained copy is recorded for duplicate group: ${candidate.file.path}")
                            val repo = repositoryFor(candidate)
                            val parent = candidate.file.path.substringBeforeLast('/').ifBlank { "/" }
                            CloudDuplicateCleanupExecutor.executeAfterVerification(
                                verify = {
                                    verifyCandidate(survivor)
                                    verifyCandidate(candidate)
                                },
                                checkpoint = { ctx.checkpoint() },
                                delete = {
                                    when (val result = repo.deleteIfPresent(parent, candidate.file.name)) {
                                        is ApiResult.Success -> {
                                            db.removeRemoteInventory(candidate.account.baseUrl, candidate.file.path)
                                            deletedCount++
                                            null
                                        }
                                        is ApiResult.Failure -> result.message
                                        ApiResult.Cancelled -> throw InterruptedException("Cancelled by user")
                                        ApiResult.Loading -> "Delete did not finish"
                                    }
                                }
                            )
                        },
                        onFailure = { candidate, failure ->
                            failures += "${candidate.account.name} • ${candidate.file.path}: $failure"
                        },
                        onProgress = { completed -> ctx.progress(completed) }
                    )
                    if (failures.isNotEmpty()) {
                        throw IllegalStateException(
                            "Deleted $deletedCount of ${items.size}; failed ${failures.size}:\n${failures.joinToString("\n")}"
                        )
                    }
                }
                cloudDuplicateSelected.clear();section=Sections.OPERATIONS;renderSection()
            }
        }.show()
}
