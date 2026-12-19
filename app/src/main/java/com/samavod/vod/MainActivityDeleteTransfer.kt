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

// Item 13 section 6 of 14: extracted verbatim from MainActivity (no behavior change).

internal var transferDialog:AlertDialog?=null

internal fun MainActivity.confirmAccountDestructiveAction(account:AccountProfile,action:String,onCancelled:(()->Unit)?=null,proceed:()->Unit){
    val ar=LanguageManager.rtl(this)
    when {
        AccountSafety.isCompleted(account.name)->{
            val input=EditText(this).apply{hint=if(ar)"اكتب اسم الحساب كما هو للمتابعة" else "Type the exact account name to continue";setSingleLine();UiKit.styleInput(this)}
            val message=if(ar)"هذا العنصر موجود داخل حساب مكتمل. حذفه أو نقله قد يؤدي إلى فقدان نسخة أرشيفية مهمة. تابع فقط إذا كنت متأكداً.\n\nاكتب اسم الحساب: ${account.name}" else "This item belongs to a completed account. Deleting or moving it may remove an important archive copy. Continue only if certain.\n\nType account name: ${account.name}"
            val dialog=DialogThemes.builder(this).setTitle(if(ar)"تحذير: حساب مكتمل" else "Warning: completed account").setMessage(message).setView(input).setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}.setPositiveButton(if(ar)"تأكيد $action" else "Confirm $action",null).create()
            dialog.setOnCancelListener{onCancelled?.invoke()}
            dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                if(input.text.toString().trim()!=account.name.trim())input.error=if(ar)"اسم الحساب غير مطابق" else "Account name does not match"
                else{dialog.dismiss();proceed()}
            }}
            dialog.show()
        }
        AccountSafety.isTemporary(account.name)->{
            val dialog=DialogThemes.builder(this).setTitle(if(ar)"تنبيه: حساب مؤقت" else "Notice: temporary account")
                .setMessage(if(ar)"هذا العنصر موجود داخل حساب مؤقت. تأكد من عدم الحاجة إليه قبل $action." else "This item belongs to a temporary account. Make sure it is no longer needed before $action.")
                .setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}
                .setPositiveButton(if(ar)"متابعة" else "Continue"){_,_->proceed()}.create()
            dialog.setOnCancelListener{onCancelled?.invoke()}
            dialog.show()
        }
        account.protected->{
            val dialog=DialogThemes.builder(this).setTitle(if(ar)"حساب محمي" else "Protected account")
                .setMessage(if(ar)"هذا الحساب معلّم كمحمي. تأكد من رغبتك في المتابعة." else "This account is marked as protected. Confirm that you want to continue.")
                .setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}
                .setPositiveButton(if(ar)"متابعة" else "Continue"){_,_->proceed()}.create()
            dialog.setOnCancelListener{onCancelled?.invoke()}
            dialog.show()
        }
        else->proceed()
    }
}


internal fun MainActivity.confirmAccountsForDestructiveAction(accounts:List<AccountProfile>,action:String,proceed:()->Unit){
    val unique=accounts.distinctBy{it.baseUrl}
    fun next(index:Int){if(index>=unique.size){proceed();return};confirmAccountDestructiveAction(unique[index],action){next(index+1)}}
    next(0)
}


internal fun MainActivity.deleteRemoteSelected(){
    val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return
    val account=accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return
    val folders=items.count{it.isDir};val ar=LanguageManager.rtl(this)
    val prompt=if(ar)"حذف ${items.size} عنصر؟ ${if(folders>0)"سيحذف OpenList محتوى $folders مجلدات أيضاً." else ""}" else "Delete ${items.size} item(s)? ${if(folders>0)"OpenList will remove the contents of $folders folder(s) too." else ""}"
    // Item 138 consumer: confirm-before-delete off skips only this
    // ordinary dialog; the completed-account safety review inside
    // confirmAccountDestructiveAction always asks.
    val doDelete:()->Unit={
            confirmAccountDestructiveAction(account,if(ar)"الحذف" else "delete"){
                val names=items.map{it.name};val repo=repository?:return@confirmAccountDestructiveAction;val inventoryAccount=activeUrl
                val resume=org.json.JSONObject().put("kind","same_delete").put("account",inventoryAccount).put("path",remotePath).put("safeRetryAfterProgress",true).put("start",0).put("names",org.json.JSONArray(names))
                operationQueue.enqueue("Delete",remotePath,"",names.size,retrySafeAfterProgress=true,resumePayload=resume.toString(),accountUrls=setOf(inventoryAccount)){ctx->names.forEachIndexed{index,name->ctx.checkpoint();when(val r=repo.deleteIfPresent(remotePath,name)){is ApiResult.Success->{items.getOrNull(index)?.let{if(it.isDir)db.removeRemoteInventoryTree(inventoryAccount,it.path)else db.removeRemoteInventory(inventoryAccount,it.path)};ctx.progress(index+1)};is ApiResult.Failure->throw IllegalStateException(r.message);ApiResult.Cancelled->throw InterruptedException();ApiResult.Loading->throw IllegalStateException("Delete did not finish")}}}
                remoteSelected.clear();section=Sections.OPERATIONS;renderSection()
            }
    }
    if(DeleteConfirmationPolicy.requiresConfirmation(SettingsRepository(this).confirmBeforeDelete(),DeleteKind.REMOTE_FILES)){
        DialogThemes.builder(this).setTitle(Tr.text(this,"delete")).setMessage(prompt)
            .setNegativeButton(Tr.text(this,"cancel"),null)
            .setPositiveButton(Tr.text(this,"delete")){_,_->doDelete()}.show()
    }else doDelete()
}

internal fun MainActivity.transferDialog(move:Boolean){val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;chooseTransferTarget(items,accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return,remotePath,move)}

internal fun MainActivity.saveSelectionToClipboard(cut:Boolean){val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;fileClipboard.put(activeUrl,remotePath,items,cut);syncClipboard();Toast.makeText(this,if(LanguageManager.rtl(this))"${items.size} عناصر جاهزة للصق" else "${items.size} items ready to paste",Toast.LENGTH_LONG).show();renderSection()}

internal fun MainActivity.syncClipboard(){val clip=fileClipboard.current();remoteClipboard=clip?.items.orEmpty();clipboardAccount=clip?.sourceAccount.orEmpty();clipboardPath=clip?.sourcePath?:"/";clipboardMove=clip?.operation=="MOVE"}

internal fun MainActivity.pasteClipboard(){val clip=fileClipboard.current()?:return;val source=accountsRepo.all().firstOrNull{it.baseUrl==clip.sourceAccount}?:run{Toast.makeText(this,if(LanguageManager.rtl(this))"أعد إضافة الحساب المصدر قبل اللصق." else "Reconnect the source account before pasting.",Toast.LENGTH_LONG).show();return};chooseTransferTarget(clip.items,source,clip.sourcePath,clip.operation=="MOVE",true)}

internal fun MainActivity.browseRemoteFolder(account:AccountProfile,initialPath:String,onSelected:(String)->Unit){
    val repo=OpenListRepository(OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account))),cache,account.baseUrl)
    val ar=LanguageManager.rtl(this)
    fun show(pathValue:String,page:Int=1){
        val path=pathValue.trim().trimEnd('/').ifBlank{"/"}
        Thread{try{
            val listing=when(val result=repo.list(path,page,100,true)){
                is ApiResult.Success->result.value
                is ApiResult.Failure->throw IllegalStateException(result.message)
                else->throw IllegalStateException("Folder listing did not finish")
            }
            val folders=listing.items.filter{it.isDirectory}
            runOnUiThread{
                val labels=mutableListOf<String>()
                val actions=mutableListOf<Pair<String,String>>()
                labels.add(if(ar)"استخدم هذا المجلد: $path" else "Use this folder: $path")
                actions.add("use" to path)
                if(path!="/"){labels.add(if(ar)"رجوع للمجلد الأعلى" else "Parent folder");actions.add("parent" to path.substringBeforeLast('/').ifBlank{"/"})}
                folders.forEach{folder->labels.add("📁 ${folder.name}");actions.add("open" to folder.path)}
                if(page>1){labels.add(if(ar)"الصفحة السابقة" else "Previous page");actions.add("page" to (page-1).toString())}
                if(page*100<listing.total){labels.add(if(ar)"الصفحة التالية" else "Next page");actions.add("page" to (page+1).toString())}
                DialogThemes.builder(this).setTitle(if(ar)"اختر مجلد الوجهة" else "Choose destination folder")
                    .setItems(labels.toTypedArray()){_,index->
                        val action=actions[index]
                        when(action.first){
                            "use"->onSelected(action.second)
                            "parent","open"->show(action.second)
                            "page"->show(path,action.second.toInt())
                        }
                    }.setNegativeButton(Tr.text(this,"cancel"),null).show()
            }
        }catch(error:Exception){runOnUiThread{showError(error)}}
        }.start()
    }
    show(initialPath)
}


internal fun MainActivity.chooseTransferTarget(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,move:Boolean,clipboardPaste:Boolean=false){
    val ar=LanguageManager.rtl(this);val profiles=accountsRepo.all();if(profiles.isEmpty())return
    val picker=themedDialog(DialogThemes.builder(this).setTitle(if(ar)"حساب الوجهة" else "Destination account").setItems(profiles.map{"${it.name}  •  ${it.tier}"}.toTypedArray()){_,index->
        val target=profiles[index];val input=EditText(this).apply{hint="/Movies";setText(if(target.baseUrl==source.baseUrl)remotePath else "/");setSingleLine();UiKit.styleInput(this)}
        val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(6),dp(18),dp(4))}
        val sourceInfo=UiKit.text(this,"${if(ar)"المصدر" else "From"}  ${source.name}  •  ${source.tier}\n$sourcePath",13f,Ds.muted()).apply{maxLines=4}
        val targetInfo=UiKit.text(this,"${if(ar)"الوجهة" else "To"}  ${target.name}  •  ${target.tier}",13f,Ds.teal(),true)
        val summary=UiKit.text(this,"${items.size} ${if(ar)"عناصر" else "items"}  •  ${insights.readable(items.sumOf{it.size})}",15f,Ds.ink(),true)
        val pathRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        val browse=UiKit.button(this,if(ar)"تصفح" else "Browse"){browseRemoteFolder(target,input.text.toString().ifBlank{"/"}){selected->input.setText(selected)}}
        pathRow.addView(input,LinearLayout.LayoutParams(0,dp(48),1f));pathRow.addView(browse,LinearLayout.LayoutParams(dp(92),dp(44)))
        details.addView(summary);details.addView(sourceInfo);details.addView(targetInfo);details.addView(pathRow)
        themedDialog(DialogThemes.builder(this).setTitle(if(move)if(ar)"نقل إلى ${target.name}" else "Move to ${target.name}" else if(ar)"نسخ إلى ${target.name}" else "Copy to ${target.name}").setView(details).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(move)if(ar)"نقل" else "Move" else if(ar)"نسخ" else "Copy"){_,_->val path=input.text.toString().trim().ifBlank{"/"}.trimEnd('/').ifBlank{"/"};if(!path.startsWith('/')){input.error=if(ar)"يجب أن يبدأ المسار بـ /" else "Path must start with /";return@setPositiveButton};preflightAccountTransfer(items,source,sourcePath,target,path,move,clipboardPaste)}).show()
    });picker.show()
}

internal fun MainActivity.preflightAccountTransfer(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,target:AccountProfile,targetPath:String,move:Boolean,clipboardPaste:Boolean=false,onAccepted:((Long)->Unit)?=null,onItemResult:((Long,RemoteEntry,Boolean,String?)->Unit)?=null,onCancelled:(()->Unit)?=null){
    if(AccountSafety.isProtected(target)||(move&&AccountSafety.isProtected(source)))Toast.makeText(this,if(LanguageManager.rtl(this))"تنبيه: هذا الحساب محمي." else "Notice: this account is marked protected.",Toast.LENGTH_LONG).show()
    val pathProblem=RemoteTransferPathPolicy.validate(source.baseUrl,sourcePath,items,target.baseUrl,targetPath)
    if(pathProblem!=null){Toast.makeText(this,pathProblem,Toast.LENGTH_LONG).show();onCancelled?.invoke();return}
    if(clipboardPaste){val current=fileClipboard.current();if(current==null){onCancelled?.invoke();return};val problem=fileClipboard.validateTarget(current,target.baseUrl,targetPath);if(problem!=null){Toast.makeText(this,problem,Toast.LENGTH_LONG).show();onCancelled?.invoke();return}}
    val sourceRepo=OpenListRepository(OpenListApi(ConnectionConfig(source.baseUrl,accountsRepo.token(source))),cache,source.baseUrl)
    val targetRepo=OpenListRepository(OpenListApi(ConnectionConfig(target.baseUrl,accountsRepo.token(target))),cache,target.baseUrl)
    val cancellation=RequestCancellation()
    val checking=DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"التحقق من المصدر والوجهة" else "Checking source and destination")
        .setMessage(if(LanguageManager.rtl(this))"جارٍ فحص الوصول والصلاحيات والتعارضات…" else "Checking access, permissions and name conflicts…")
        .setNegativeButton(Tr.text(this,"cancel")){_,_->cancellation.cancel()}.create()
    checking.setOnCancelListener{cancellation.cancel()}
    checking.show()
    Thread{try{
        val sourceGroups=items.groupBy{it.path.substringBeforeLast('/').ifBlank{"/"}}
        sourceGroups.forEach{(parent,group)->
            val names=mutableSetOf<String>();var page=1;var total:Int;var writable=false
            do{
                cancellation.throwIfCancelled()
                val listing=when(val result=sourceRepo.list(parent,page,200,true,cancellation)){
                    is ApiResult.Success->result.value
                    is ApiResult.Failure->throw IllegalStateException("Cannot access source folder $parent: ${result.message}")
                    else->throw IllegalStateException("Source folder check did not finish")
                }
                if(page==1)writable=listing.writable
                names+=listing.items.map{it.name}
                total=listing.total;page++
                if(page>1000&&(page-1)*200<total)throw IllegalStateException("Source folder is too large to verify safely: $parent")
            }while((page-1)*200<total)
            if(move&&!writable)throw IllegalStateException("Source folder is not writable: $parent")
            val missing=group.filter{it.name !in names}
            if(missing.isNotEmpty())throw IllegalStateException("Source item is missing or no longer accessible: ${missing.first().path}")
        }
        val existing=mutableSetOf<String>();val existingKinds=mutableMapOf<String,Boolean>();var page=1;var total:Int;var targetWritable=false
        do{
            cancellation.throwIfCancelled()
            val listing=when(val result=targetRepo.list(targetPath,page,200,true,cancellation)){
                is ApiResult.Success->result.value
                is ApiResult.Failure->throw IllegalStateException("Cannot inspect destination: ${result.message}")
                else->throw IllegalStateException("Destination listing did not finish")
            }
            if(page==1)targetWritable=listing.writable
            existing+=listing.items.map{it.name.lowercase(Locale.ROOT)};listing.items.forEach{existingKinds[it.name.lowercase(Locale.ROOT)]=it.isDirectory}
            total=listing.total;page++
            if(page>1000&&(page-1)*200<total)throw IllegalStateException("Destination is too large to preflight safely; narrow the destination folder.")
        }while((page-1)*200<total)
        if(!targetWritable)throw IllegalStateException("Destination folder is not writable: $targetPath")
        cancellation.throwIfCancelled()
        val preflight=BulkTransferPreflightPolicy.evaluate(items,existing)
        val conflicts=preflight.conflicts
        val allowed=preflight.allowed
        val sourceInventory=db.remoteInventory(source.baseUrl);cacheIndexedSizes(source,sourceInventory)
        val bytes=allowed.sumOf{entry->indexedSize(source,FileItem(entry.name,entry.path,entry.isDir,entry.size,entry.modified,entry.type,entry.hash,entry.url.ifBlank{null}))}
        val ar=LanguageManager.rtl(this)
        val conflictDetails=RulePreviewDetails.conflictDetails(conflicts.map{conflict->
            val reason=when(conflict.reason){BulkTransferConflictReason.DESTINATION_EXISTS->if(ar)"الاسم موجود مسبقاً في الوجهة" else "Already exists at destination";BulkTransferConflictReason.DUPLICATE_SELECTION->if(ar)"اسم مكرر ضمن العناصر المحددة" else "Duplicate selected name"}
            conflict.item.path to reason
        })
        runOnUiThread{
            if(!checking.isShowing){onCancelled?.invoke();return@runOnUiThread}
            checking.dismiss()
            // Item 113 wiring: one bulk conflict choice (skip by default,
            // auto-rename, confirmed file-over-file replace, or cancel)
            // planned by BulkTransferConflictPolicy. Same-server transfers
            // stay declared-skip in this slice: rename/replace there are
            // not wired yet and are never implied by the dialog.
            val sameServer=source.baseUrl==target.baseUrl
            val proceed:(List<Pair<RemoteEntry,String>>,TransferConflictAction,Boolean)->Unit={exec,action,confirmed->
                if(exec.isEmpty()){
                    DialogThemes.builder(this).setMessage(if(ar)"كل الأسماء متعارضة أو مكررة. لم يتم استبدال أي ملف.\n\n$conflictDetails" else "All selected names conflict or are duplicated. Nothing was overwritten.\n\n$conflictDetails").setPositiveButton(Tr.text(this,"done"),null).show()
                    onCancelled?.invoke()
                }else{
                    val itemsLabel=if(ar)"عناصر" else "items"
                    val fromLabel=if(ar)"المصدر" else "From"
                    val toLabel=if(ar)"الوجهة" else "To"
                    val conflictLabel=if(ar)"تعارضات" else "Conflicts"
                    val conflictHeader=if(ar)"تفاصيل التعارضات" else "Conflict details"
                    val actionLabel=when(action){TransferConflictAction.RENAME->if(ar)"إعادة تسمية تلقائية للمتعارض" else "Auto-rename conflicts";TransferConflictAction.REPLACE->if(ar)"استبدال مؤكد ملف فوق ملف فقط" else "Confirmed file-over-file replace only";else->if(ar)"تخطي المتعارض" else "Skip conflicts"}
                    val message="${exec.size} $itemsLabel • ${insights.readable(bytes)}\n$fromLabel: ${source.name} • ${source.tier}\n$sourcePath\n$toLabel: ${target.name} • ${target.tier}\n$targetPath\n$conflictLabel: ${conflicts.size} • $actionLabel"+if(conflicts.isNotEmpty())"\n\n$conflictHeader:\n$conflictDetails" else ""
                    val confirmation=themedDialog(DialogThemes.builder(this).setTitle(if(ar)"تأكيد النقل السحابي" else "Confirm transfer").setMessage(message)
                        .setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}
                        .setPositiveButton(if(move)if(ar)"نقل" else "Move" else if(ar)"نسخ" else "Copy"){_,_->
                            val startTransfer:()->Unit={
                                try{
                                    val operationId=enqueueAccountTransfer(exec.map{it.first},source,sourcePath,target,targetPath,move,OpenListApi(ConnectionConfig(target.baseUrl,accountsRepo.token(target))),targetRepo,clipboardPaste&&move,onItemResult = onItemResult,targetNames=exec.associate{it.first.path to it.second},conflictAction=action,replaceConfirmed=confirmed,existingNames=existing)
                                    onAccepted?.invoke(operationId)
                                }catch(error:Exception){onCancelled?.invoke();showError(error)}
                            }
                            if(move)confirmAccountDestructiveAction(source,if(ar)"النقل" else "move",onCancelled,startTransfer)else startTransfer()
                        })
                    confirmation.setOnCancelListener{onCancelled?.invoke()}
                    confirmation.show()
                }
            }
            if(conflicts.isEmpty()){
                proceed(allowed.map{it to it.name},TransferConflictAction.SKIP,false)
            }else if(sameServer){
                val note=if(ar)"النقل داخل نفس الخادم: العناصر المتعارضة ستُتخطى في هذه الشريحة، دون إعادة تسمية أو استبدال.\n\n$conflictDetails" else "Same-server transfer: conflicting items will be skipped in this slice, with no rename or replace.\n\n$conflictDetails"
                val dialog=themedDialog(DialogThemes.builder(this).setTitle(if(ar)"تعارضات الأسماء" else "Name conflicts").setMessage(note)
                    .setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}
                    .setPositiveButton(if(ar)"متابعة مع التخطي" else "Continue skipping"){_,_->proceed(allowed.map{it to it.name},TransferConflictAction.SKIP,false)})
                dialog.setOnCancelListener{onCancelled?.invoke()}
                dialog.show()
            }else{
                val options=if(ar)arrayOf("تخطي المتعارض (افتراضي)","إعادة تسمية تلقائية للمتعارض","استبدال (ملف فوق ملف فقط، بتأكيد ثانٍ)","إلغاء العملية كلها")else arrayOf("Skip conflicts (default)","Auto-rename conflicts","Replace (file over file only, second confirmation)","Cancel the whole operation")
                val dialog=themedDialog(DialogThemes.builder(this).setTitle(if(ar)"تعارضات الأسماء (${conflicts.size})" else "Name conflicts (${conflicts.size})").setMessage(conflictDetails)
                    .setItems(options){_,which->
                        when(which){
                            1->{val plan=BulkTransferConflictPolicy.plan(conflicts,existing,allowed.map{it.name.lowercase(Locale.ROOT)}.toSet(),TransferConflictAction.RENAME);proceed(allowed.map{it to it.name}+plan.executable.map{it.conflict.item to (it.targetName?:it.conflict.item.name)},TransferConflictAction.RENAME,false)}
                            2->{
                                val eligible=conflicts.filter{it.reason==BulkTransferConflictReason.DESTINATION_EXISTS&&!it.item.isDir&&existingKinds[it.item.name.lowercase(Locale.ROOT)]!=true}
                                val names=eligible.joinToString("\n"){it.item.name}
                                val note=if(ar)"سيُستبدل ${eligible.size} ملفًا موجودًا في الوجهة:\n$names\n\nالمجلدات وأي تعارض نوعي مستثناة من الاستبدال وستُتخطى." else "${eligible.size} existing destination files will be replaced:\n$names\n\nFolders and any type conflict are excluded from replace and will be skipped."
                                val confirm=themedDialog(DialogThemes.builder(this).setTitle(if(ar)"تأكيد الاستبدال" else "Confirm replace").setMessage(note)
                                    .setNegativeButton(Tr.text(this,"cancel")){_,_->onCancelled?.invoke()}
                                    .setPositiveButton(if(ar)"استبدال" else "Replace"){_,_->
                                        val eligiblePaths=eligible.map{it.item.path}.toSet()
                                        val plan=BulkTransferConflictPolicy.plan(conflicts,existing,allowed.map{it.name.lowercase(Locale.ROOT)}.toSet(),TransferConflictAction.REPLACE,replaceConfirmed=true,destinationIsDirectory=existingKinds)
                                        proceed(allowed.map{it to it.name}+plan.executable.filter{it.conflict.item.path in eligiblePaths}.map{it.conflict.item to (it.targetName?:it.conflict.item.name)},TransferConflictAction.REPLACE,true)
                                    })
                                confirm.setOnCancelListener{onCancelled?.invoke()}
                                confirm.show()
                            }
                            3->onCancelled?.invoke()
                            else->proceed(allowed.map{it to it.name},TransferConflictAction.SKIP,false)
                        }
                    })
                dialog.setOnCancelListener{onCancelled?.invoke()}
                dialog.show()
            }
        }
    }catch(error:Exception){
        runOnUiThread{
            if(checking.isShowing)checking.dismiss()
            onCancelled?.invoke()
            if(error !is InterruptedException)showError(error)
        }
    }}.start()
}


internal fun MainActivity.enqueueAccountTransfer(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,target:AccountProfile,targetPath:String,move:Boolean,targetApi:OpenListApi,targetRepo:OpenListRepository,clearCutClipboard:Boolean=false,onItemResult:((Long,RemoteEntry,Boolean,String?)->Unit)?=null,targetNames:Map<String,String> = emptyMap(),conflictAction:TransferConflictAction=TransferConflictAction.SKIP,replaceConfirmed:Boolean=false,existingNames:Set<String> = emptySet()):Long{
    if(AccountSafety.isProtected(target)||(move&&AccountSafety.isProtected(source)))Toast.makeText(this,if(LanguageManager.rtl(this))"تنبيه: هذا الحساب محمي." else "Notice: this account is marked protected.",Toast.LENGTH_LONG).show()
    val sourceApi=OpenListApi(ConnectionConfig(source.baseUrl,accountsRepo.token(source)));val sourceRepo=OpenListRepository(sourceApi,cache,source.baseUrl)
    val entries=items.map{item->CrossAccountTransfer.PathEntry(FileItem(item.name,item.path,item.isDir,item.size,item.modified,item.type,item.hash,item.url.ifBlank{null}),item.path.substringBeforeLast("/").ifBlank{"/"},targetPath,targetNames[item.path]?:item.name)}
    val sameServer=source.baseUrl==target.baseUrl
    val operationType=if(sameServer){if(move)"Move" else "Copy"}else if(move)"Cross account move" else "Cross account copy"
    val taskId=operationQueue.enqueue(operationType,"${source.name}:$sourcePath","${target.name}:$targetPath",items.size,retrySafeAfterProgress=true,resumePayload=if(sameServer)transferPayload(source.baseUrl,target.baseUrl,move,entries,true,kind="same_${if(move)"move" else "copy"}")else transferPayload(source.baseUrl,target.baseUrl,move,entries,source.baseUrl!=target.baseUrl,conflictAction=conflictAction,replaceConfirmed=replaceConfirmed),accountUrls=setOf(source.baseUrl,target.baseUrl)){ctx->
        if(source.baseUrl==target.baseUrl){val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};items.forEachIndexed{index,item->try{ctx.checkpoint();val itemSourcePath=item.path.substringBeforeLast("/").ifBlank{"/"};val response=if(move)sourceRepo.move(itemSourcePath,targetPath,listOf(item.name),cancellation)else sourceRepo.copy(itemSourcePath,targetPath,listOf(item.name),cancellation);if(response !is ApiResult.Success)throw IllegalStateException((response as? ApiResult.Failure)?.message?:"OpenList transfer failed");val verified=targetRepo.details(targetPath.trimEnd('/')+"/"+item.name,cancellation);if(verified !is ApiResult.Success||(!item.isDir&&verified.value.item.size!=item.size))throw IllegalStateException("Transfer verification failed: ${item.name}");ctx.progress(index+1);onItemResult?.invoke(ctx.id,item,true,null)}catch(error:Throwable){onItemResult?.invoke(ctx.id,item,false,error.message?:error.javaClass.simpleName);items.drop(index+1).forEach{onItemResult?.invoke(ctx.id,it,false,"Not attempted: an earlier item failed or the operation was cancelled")};throw error}}}else{val sourceCancellation=RequestCancellation();val targetCancellation=RequestCancellation();ctx.onCancel{sourceCancellation.cancel();targetCancellation.cancel()};SafDownload.downloadBlockMessage(this)?.let{throw IllegalStateException(it)};CrossAccountTransfer(sourceRepo,sourceApi,targetRepo,targetApi).transferPaths(entries,move,{ctx.isCancelled},{ctx.progress(it)},onItemResult={file,success,error->val item=items.firstOrNull{it.path==file.path};if(item!=null)onItemResult?.invoke(ctx.id,item,success,error)},sourceCancellation=sourceCancellation,targetCancellation=targetCancellation,conflictResolver=BulkTransferConflictResolver(conflictAction,replaceConfirmed,existingNames+items.map{it.name.lowercase(Locale.ROOT)}).asFunction())}
        if(clearCutClipboard){fileClipboard.removePaths(items.map{it.path}.toSet());runOnUiThread{syncClipboard();if(section==Sections.FILE_MANAGER)renderSection()}}
    }
    runOnUiThread{section=Sections.FILE_MANAGER;remoteSelected.clear();renderSection();showTransferProgress(taskId,if(move)"نقل الملفات" else "نسخ الملفات")}
    return taskId
}
