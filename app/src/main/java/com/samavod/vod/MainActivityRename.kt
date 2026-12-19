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

// Item 13 section 5 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.renameRemoteSelected(){
    if(remoteSelected.size!=1){Toast.makeText(this,if(LanguageManager.rtl(this))"اختر ملفاً واحداً لإعادة تسميته." else "Select one item to rename.",Toast.LENGTH_SHORT).show();return}
    val item=remote.firstOrNull{it.path in remoteSelected}?:return
    val extension=item.name.substringAfterLast('.',"").takeIf{item.name.lastIndexOf('.')>0&&item.name.lastIndexOf('.')<item.name.lastIndex}
    val initial=if(extension==null)item.name else item.name.removeSuffix(".$extension")
    val input=EditText(this).apply{setText(initial);setSelection(initial.length);UiKit.styleInput(this)}
    DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename").setView(input)
        .setNegativeButton(Tr.text(this,"cancel"),null)
        .setPositiveButton(Tr.text(this,"done"),null).create().also{dialog->
            dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                if(!RemoteRenamePolicy.isSafeSegment(item.name)){input.error=if(LanguageManager.rtl(this))"اسم المصدر غير آمن لإعادة التسمية." else "Source name is not a safe filename segment";return@setOnClickListener}
                val validation=RemoteRenamePolicy.validate(item.name,input.text.toString(),item.isDir)
                val newName=validation.name
                if(newName==null){input.error=when(validation.error){
                    RemoteRenameError.EMPTY->if(LanguageManager.rtl(this))"الاسم لا يمكن أن يكون فارغاً" else "Name cannot be empty"
                    RemoteRenameError.INVALID_SEGMENT->"Invalid name"
                    RemoteRenameError.INVALID_SEPARATOR->if(LanguageManager.rtl(this))"لا تستخدم / أو \\" else "Do not use / or \\"
                    RemoteRenameError.INVALID_CONTROL_CHARACTER->if(LanguageManager.rtl(this))"الاسم يحتوي محارف غير مسموحة" else "Name contains control characters"
                    RemoteRenameError.UNCHANGED->if(LanguageManager.rtl(this))"الاسم لم يتغير" else "Name is unchanged"
                    null->"Invalid name"
                };return@setOnClickListener}
                val parent=item.path.substringBeforeLast('/').ifBlank{"/"}
                val repository=repository?:return@setOnClickListener
                dialog.dismiss()
                val cancellation=RequestCancellation()
                val checking=DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"التحقق من الاسم" else "Checking name").setMessage(if(LanguageManager.rtl(this))"جارٍ التحقق من تعارض الأسماء…" else "Checking for existing names…").setNegativeButton(Tr.text(this,"cancel")){_,_->cancellation.cancel()}.create()
                checking.setOnCancelListener{cancellation.cancel()}
                checking.show()
                Thread{try{
                    val existing=listAllRemoteNames(repository,parent,cancellation)
                    cancellation.throwIfCancelled()
                    if(RemoteRenamePolicy.isDuplicate(newName,item.name,existing)){
                        runOnUiThread{checking.dismiss();DialogThemes.builder(this).setMessage(if(LanguageManager.rtl(this))"يوجد عنصر آخر بهذا الاسم في المجلد. لم يتم استبدال أي ملف." else "Another item already has this name. Nothing was overwritten.").setPositiveButton(Tr.text(this,"done"),null).show()}
                        return@Thread
                    }
                    runOnUiThread{checking.dismiss();operationQueue.enqueue("Rename",item.path,newName,1,accountUrls=setOf(activeUrl)){ctx->
                        val request=RequestCancellation();ctx.onCancel{request.cancel()};ctx.checkpoint()
                        when(val result=repository.rename(item.path,newName,request)){
                            is ApiResult.Success->ctx.progress(1)
                            is ApiResult.Failure->throw IllegalStateException(result.message)
                            else->throw IllegalStateException("Rename did not finish")
                        }
                        remoteSelected.clear();if(section!=Sections.OPERATIONS)loadRemote(activeUrl,activeToken,true)
                    };section=Sections.OPERATIONS;renderSection()}
                }catch(error:Exception){runOnUiThread{checking.dismiss();if(error !is InterruptedException)showError(error)}}}.start()
            }}
        }.show()
}

internal fun MainActivity.bulkRenameRemote(){val ar=LanguageManager.rtl(this);val modes=arrayOf(if(ar)"بادئة" else "Prefix",if(ar)"لاحقة" else "Suffix",if(ar)"استبدال نص" else "Find and replace",if(ar)"ترقيم" else "Numbering",if(ar)"الأوامر المحفوظة" else "Saved commands");DialogThemes.builder(this).setTitle(if(ar)"إعادة تسمية جماعية" else "Bulk rename").setItems(modes){_,which->if(which==4)chooseSavedBatchCommand()else bulkRenameForm(which)}.show()}

internal fun MainActivity.bulkRenameForm(mode:Int,defaults:SavedBatchCommand?=null){val fields=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(8))};val commandName=EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=if(LanguageManager.rtl(this@bulkRenameForm))"اسم الأمر (اختياري للحفظ)" else "Command name (optional)";setText(defaults?.name.orEmpty())};val first=EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=when(mode){0->"Prefix";1->"Suffix";2->"Find";else->"Prefix e.g. S01E"};setText(defaults?.first.orEmpty())};val second=if(mode==2||mode==3)EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=if(mode==2)"Replace with" else "Starting number (1)";setText(defaults?.second.orEmpty())}else null;fields.addView(commandName);fields.addView(first);second?.let(fields::addView);val dialog=DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"إعدادات الأسماء" else "Rename pattern").setView(fields).setNegativeButton(Tr.text(this,"cancel"),null).setNeutralButton(if(LanguageManager.rtl(this))"حفظ الأمر" else "Save command"){_,_->val name=commandName.text.toString().trim();val value=first.text.toString();if(name.isBlank()||value.isBlank()){Toast.makeText(this,if(LanguageManager.rtl(this))"أدخل اسم الأمر والنمط أولاً." else "Enter a command name and pattern first.",Toast.LENGTH_LONG).show()}else{db.saveBatchCommand(name,mode,value,second?.text.toString().orEmpty());Toast.makeText(this,if(LanguageManager.rtl(this))"تم حفظ الأمر" else "Command saved",Toast.LENGTH_SHORT).show()}}.setPositiveButton(if(LanguageManager.rtl(this))"معاينة" else "Preview"){_,_->val changes=buildBulkRenameChanges(mode,first.text.toString(),second?.text.toString().orEmpty());showBulkRenamePreview(changes)}.create();dialog.show()}

internal fun MainActivity.chooseSavedBatchCommand(){val commands=db.batchCommands();if(commands.isEmpty()){Toast.makeText(this,if(LanguageManager.rtl(this))"لا توجد أوامر محفوظة." else "No saved commands.",Toast.LENGTH_SHORT).show();return};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"اختر أمرًا" else "Choose a command").setItems(commands.map{it.name}.toTypedArray()){_,index->val command=commands[index];bulkRenameForm(command.mode,command)}.setNeutralButton(if(LanguageManager.rtl(this))"إدارة" else "Manage"){_,_->DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"حذف أمر محفوظ" else "Remove saved command").setItems(commands.map{it.name}.toTypedArray()){_,i->val command=commands[i];val ar=LanguageManager.rtl(this);deleteWithConfirmation(DeleteKind.SAVED_ITEM,if(ar)"حذف الأمر المحفوظ «${command.name}»؟" else "Delete saved command \"${command.name}\"?"){db.removeBatchCommand(command.id);Toast.makeText(this,if(ar)"تم الحذف" else "Removed",Toast.LENGTH_SHORT).show()}}.show()}.show()}

internal fun MainActivity.buildBulkRenameChanges(mode:Int,first:String,second:String):List<Pair<String,String>>{
    val chosen=remote.filter{it.path in remoteSelected}
    return chosen.mapIndexedNotNull{index,item->
        val extension=item.name.substringAfterLast('.',"").takeIf{item.name.lastIndexOf('.')>0&&item.name.lastIndexOf('.')<item.name.lastIndex}
        val base=if(extension==null)item.name else item.name.removeSuffix(".$extension")
        val changed=when(mode){0->first+base;1->base+first;2->base.replace(first,second,ignoreCase=true);else->first+((second.toIntOrNull()?:1)+index).toString().padStart(2,'0')}
        val proposed=if(extension!=null&&!changed.endsWith(".$extension",true))"$changed.$extension" else changed
        if(proposed==item.name)null else item.name to proposed
    }
}

internal fun MainActivity.listAllRemoteNames(repo:OpenListRepository,path:String,cancellation:RequestCancellation?=null):Set<String>{
    val names=mutableSetOf<String>();var page=1;var total:Int
    do{cancellation?.throwIfCancelled();val result=repo.list(path,page,200,true,cancellation);cancellation?.throwIfCancelled();val listing=when(result){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException("Cannot verify destination names: ${result.message}");else->throw IllegalStateException("Destination name check did not finish")};names+=listing.items.map{it.name.lowercase(Locale.ROOT)};total=listing.total;page++;if(page>1000&&((page-1)*200<total))throw IllegalStateException("This folder has too many entries to verify safely") }while((page-1)*200<total)
    return names
}

internal fun MainActivity.listAllRemoteEntriesRecursive(repo:OpenListRepository,root:String,cancellation:RulePreviewCancellation?=null):List<RemoteEntry>{
    val all=mutableListOf<RemoteEntry>()
    val pending=java.util.ArrayDeque<Pair<String,Int>>()
    val visited=mutableSetOf<String>()
    pending.add(root to 0)
    while(pending.isNotEmpty()){
        cancellation?.checkpoint()
        val (folder,depth)=pending.removeFirst()
        val normalized=folder.trimEnd('/').ifBlank{"/"}
        if(!visited.add(normalized))continue
        if(depth>32)throw IllegalStateException("Folder tree exceeds the safe depth limit; narrow the rule path.")
        if(visited.size>5000)throw IllegalStateException("Folder tree exceeds 5,000 directories; narrow the rule path.")
        val entries=listAllRemoteEntries(repo,normalized,cancellation)
        cancellation?.checkpoint()
        all+=entries
        if(all.size>50000)throw IllegalStateException("Rule preview exceeds 50,000 entries; narrow the rule path.")
        entries.filter{it.isDir}.forEach{pending.add(it.path to depth+1)}
    }
    return all
}

internal fun MainActivity.listAllRemoteEntries(repo:OpenListRepository,path:String,cancellation:RulePreviewCancellation?=null):List<RemoteEntry>{
    val entries=mutableListOf<RemoteEntry>();val seen=mutableSetOf<String>();var page=1;var total:Int
    do{
        cancellation?.checkpoint()
        val response=repo.list(path,page,200,true,cancellation?.requestToken)
        cancellation?.checkpoint()
        val listing=when(response){is ApiResult.Success->response.value;is ApiResult.Failure->throw IllegalStateException("Cannot load all folder entries: ${response.message}");else->throw IllegalStateException("Folder listing did not finish")}
        listing.items.forEach{item->if(seen.add(item.path))entries+=RemoteEntry(item.name,item.path,item.isDirectory,item.size,item.modified,item.rawUrl.orEmpty(),item.type,item.hash)}
        total=listing.total
        page++
        if(page>1000&&(page-1)*200<total)throw IllegalStateException("Folder is too large to preview safely")
    }while((page-1)*200<total)
    return entries
}


internal fun MainActivity.showBulkRenamePreview(changes:List<Pair<String,String>>){
    if(changes.isEmpty()){Toast.makeText(this,if(LanguageManager.rtl(this))"لا توجد أسماء تحتاج إلى تغيير." else "There are no names to change.",Toast.LENGTH_SHORT).show();return}
    val repo=repository?:return
    val selectedItems=remote.filter{it.path in remoteSelected}
    if(selectedItems.any{it.path.substringBeforeLast('/').ifBlank{"/"}!=remotePath}){Toast.makeText(this,if(LanguageManager.rtl(this))"إعادة التسمية الجماعية تتطلب عناصر من مجلد واحد." else "Bulk rename requires items from one folder.",Toast.LENGTH_LONG).show();return}
    val itemByName=selectedItems.associateBy{it.name}
    if(changes.any{!RemoteRenamePolicy.isSafeSegment(it.first)}){
        Toast.makeText(this,if(LanguageManager.rtl(this))"اسم مصدر غير آمن؛ أُوقفت إعادة التسمية الجماعية." else "Unsafe source filename; bulk rename was stopped.",Toast.LENGTH_LONG).show();return
    }
    if(changes.any{it.first !in itemByName}||changes.map{it.first}.distinct().size!=changes.size){Toast.makeText(this,if(LanguageManager.rtl(this))"تعذر مطابقة العناصر المحددة." else "Could not match selected items.",Toast.LENGTH_LONG).show();return}
    val invalid=changes.firstOrNull{(oldName,newName)->
        val item=itemByName[oldName]?:return@firstOrNull true
        val validation=RemoteRenamePolicy.validate(oldName,newName,item.isDir)
        validation.name!=newName
    }
    if(invalid!=null){Toast.makeText(this,if(LanguageManager.rtl(this))"أحد الأسماء الجديدة غير صالح أو لا يطابق قواعد التسمية." else "A new name is invalid or violates filename rules.",Toast.LENGTH_LONG).show();return}
    val duplicateTargets=changes.map{it.second.lowercase(Locale.ROOT)}.let{it.size!=it.toSet().size}
    val cancellation=RequestCancellation()
    val progress=ProgressBar(this)
    val checking=DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"التحقق من تعارض الأسماء" else "Checking name conflicts").setView(progress)
        .setNegativeButton(Tr.text(this,"cancel")){_,_->cancellation.cancel()}.create()
    checking.setOnCancelListener{cancellation.cancel()}
    checking.show()
    Thread{try{
        val existing=listAllRemoteNames(repo,remotePath,cancellation)
        cancellation.throwIfCancelled()
        val conflicts=duplicateTargets||changes.any{change->
            val target=change.second.lowercase(Locale.ROOT)
            target in existing&&target!=change.first.lowercase(Locale.ROOT)
        }
        val preview=changes.take(30).joinToString("\n"){"${it.first}  →  ${it.second}"}+(if(changes.size>30)"\n…" else "")
        runOnUiThread{
            if(!checking.isShowing)return@runOnUiThread
            checking.dismiss()
            val ar=LanguageManager.rtl(this)
            val message=preview+(if(conflicts)"\n\n${if(ar)"يوجد تعارض أو أسماء مكررة؛ لن يتغير أي ملف." else "A destination name conflicts or is duplicated. Nothing will be changed."}" else "\n\n${changes.size} items • ${if(ar)"تم فحص المجلد كاملًا" else "Full folder checked"}")
            val dialog=DialogThemes.builder(this).setTitle(if(ar)"معاينة إعادة التسمية" else "Preview bulk rename").setMessage(message).setNegativeButton(Tr.text(this,"cancel"),null)
            if(!conflicts)dialog.setPositiveButton(if(ar)"تنفيذ" else "Apply"){_,_->
                val renameSummary="${changes.size} rename(s): "+changes.take(5).joinToString("; "){"${it.first} → ${it.second}"}+(if(changes.size>5)" …" else "")
                operationQueue.enqueue("Bulk rename",remotePath,renameSummary,changes.size,accountUrls=setOf(activeUrl)){ctx->
                    val request=RequestCancellation();ctx.onCancel{request.cancel()};ctx.checkpoint()
                    changes.forEachIndexed{index,change->
                        ctx.checkpoint()
                        val item=itemByName[change.first]?:throw IllegalStateException("Selected source item disappeared: ${change.first}")
                        if(!RemoteRenamePolicy.isSafeSegment(item.name))throw IllegalStateException("Unsafe source filename: ${item.name}")
                        val validation=RemoteRenamePolicy.validate(item.name,change.second,item.isDir)
                        if(validation.name!=change.second)throw IllegalStateException("Invalid destination filename: ${change.second}")
                        when(val result=repo.rename(item.path,change.second,request)){
                            is ApiResult.Success->ctx.progress(index+1)
                            is ApiResult.Failure->throw IllegalStateException(result.message)
                            else->throw IllegalStateException("Rename was cancelled")
                        }
                    }
                    remoteSelected.clear();if(section!=Sections.OPERATIONS)loadRemote(activeUrl,activeToken,true)
                }
                section=Sections.OPERATIONS;renderSection()
            }
            dialog.show()
        }
    }catch(error:Exception){
        if(error !is InterruptedException)runOnUiThread{if(checking.isShowing)checking.dismiss();showError(error)}
    }}.start()
}

/** Extra confirmation gate for completed archive accounts; all naming rules live in AccountSafety. */
