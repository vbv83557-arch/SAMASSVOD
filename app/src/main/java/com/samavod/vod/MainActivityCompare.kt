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

// Item 13 section 8 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.showRemoteScanModes(){if(remoteScanActive){RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL);return};val options=if(LanguageManager.rtl(this))arrayOf("فحص كامل • اعتماد الفهرس بعد اكتمال كل الصفحات","فحص تحديثي • يعيد قراءة المكتبة كاملة؛ API OpenList الحالي لا يوفر التغييرات فقط","فحص ذكي • يتجاوز المجلدات الثابتة ببصمات البيانات الوصفية","فحص مؤقت • المجلد الحالي دون تعديل الفهرس")else arrayOf("Full scan • commit only after all pages succeed","Update comparison • rereads the library; current OpenList API has no change-only endpoint","Smart scan • skip unchanged subfolders using metadata fingerprints","Temporary scan • current folder, no index changes");themedDialog(DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"نوع الفحص" else "Scan type").setItems(options){_,which->beginRemoteVodScan(arrayOf("FULL","UPDATE","SMART","TEMP")[which])}).show()}

internal fun MainActivity.createRemoteFolder(){val input=EditText(this).apply{hint=if(LanguageManager.rtl(this@createRemoteFolder))"اسم المجلد" else "Folder name";setSingleLine();UiKit.styleInput(this)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"مجلد جديد" else "New folder").setView(input).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->val name=input.text.toString().trim();if(name.isBlank()||name.contains('/')){input.error="Invalid folder name";return@setPositiveButton};val path=remotePath.trimEnd('/')+"/"+name;val repo=repository?:return@setPositiveButton;operationQueue.enqueue("Create folder",remotePath,path,1,accountUrls=setOf(activeUrl)){ctx->ctx.checkpoint();when(val result=repo.createFolder(path)){is ApiResult.Success->{AppLog.info("mkdir",path);ctx.progress(1);runOnUiThread{if(section!=Sections.OPERATIONS)loadRemote(activeUrl,activeToken,true)}};is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("Create folder did not finish")}};section=Sections.OPERATIONS;renderSection()}.show()}

internal fun MainActivity.searchScreen(){globalSearch=true;fileManager()}

internal fun MainActivity.operations(){body.addView(OperationsCenter(this,db,operationQueue){source->val account=accountsRepo.all().firstOrNull{source==it.baseUrl||source.startsWith(it.name+":")};account?.name?:source}.view(),LinearLayout.LayoutParams(-1,-1))}

internal fun MainActivity.compareAccounts(){
    val ar=LanguageManager.rtl(this);val profiles=accountsRepo.all();val comparisonPrefs=getSharedPreferences("account_comparison",android.content.Context.MODE_PRIVATE);val excludedAccounts=comparisonPrefs.getStringSet("excluded_accounts",emptySet()).orEmpty().toMutableSet();val includedAccountIds=AccountComparisonSelection.includedAccountIds(profiles.map{it.baseUrl},excludedAccounts);val includedProfiles=profiles.filter{it.baseUrl in includedAccountIds};val p=page(if(ar)"مقارنة الحسابات" else "Compare accounts",if(ar)"قارن بيانات كل حساب بصورة مستقلة." else "Compare each account independently.")
    if(profiles.isEmpty()){p.addView(UiKit.card(this).apply{addView(UiKit.text(this@compareAccounts,if(ar)"لم تتم إضافة أي حساب بعد." else "No accounts have been added yet.",14f,Ds.muted()))});scroll(p);return}
    val rows=AccountComparisonSnapshotBuilder.build(profiles.map{account->
        // Read the latest scan by account instead of a global bounded history window.
        val latest=db.lastIndexedScan(account.baseUrl)?.split("|")
        val inventory=if(latest?.getOrNull(3)?.equals("Completed",true)==true)db.remoteInventory(account.baseUrl)else null
        // Legacy operations without explicit account metadata remain unknown, never guessed.
        val operationCount=db.operationCountForAccount(account.baseUrl)
        AccountComparisonInput(account.baseUrl,account.name,account.baseUrl,"not_checked","not_checked",inventory,latest?.getOrNull(1)?.toLongOrNull(),latest?.getOrNull(3)?:"not_scanned",operationCount)
    })
    p.addView(UiKit.text(this,if(ar)"الحسابات المشمولة في المقارنة" else "Accounts included in comparison",16f,Ds.ink(),true))
    rows.forEach{row->
        val account=profiles.firstOrNull{it.baseUrl==row.baseUrl}?:return@forEach
        val card=UiKit.card(this)
        val include=CheckBox(this).apply{text=if(ar)"إدراج الحساب في المقارنة" else "Include account in comparison";isChecked=account.baseUrl !in excludedAccounts;setOnCheckedChangeListener{_,checked->if(checked)excludedAccounts.remove(account.baseUrl)else excludedAccounts.add(account.baseUrl);comparisonPrefs.edit().putStringSet("excluded_accounts",HashSet(excludedAccounts)).apply();renderSection()}}
        card.addView(include)
        card.addView(UiKit.text(this,row.accountName+" • "+row.baseUrl,12f,Ds.muted()))
        val liveStatus=UiKit.text(this,if(ar)"الاتصال والمصادقة: لم يتم الفحص الحي بعد" else "Connection and authentication: live check not run",12f,Ds.muted())
        card.addView(liveStatus)
        card.addView(UiKit.text(this,(if(ar)"الملفات: " else "Files: ")+(row.fileCount?.toString()?:if(ar)"غير متاح" else "N/A")+" • "+(if(ar)"المجلدات: " else "Folders: ")+(row.folderCount?.toString()?:if(ar)"غير متاح" else "N/A"),13f,Ds.ink(),true))
        card.addView(UiKit.text(this,(if(ar)"الحجم: " else "Size: ")+(row.totalBytes?.let{insights.readable(it)}?:if(ar)"غير متاح" else "N/A")+" • "+(if(ar)"العمليات: " else "Operations: ")+(row.operationCount?.toString()?:if(ar)"غير متاح" else "N/A"),13f,Ds.ink()))
        val sync=row.lastSyncMillis?.let{java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it))}?:if(ar)"غير متاح" else "N/A"
        card.addView(UiKit.text(this,(if(ar)"آخر مزامنة: " else "Last sync: ")+sync+" • "+(if(ar)"الفهرس: " else "Index: ")+row.indexStatus,12f,Ds.muted()))
        val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        actions.addView(UiKit.button(this,if(ar)"فحص الاتصال" else "Check connection"){
            val token=accountsRepo.token(account)
            if(token.isBlank()){liveStatus.text=if(ar)"بيانات المصادقة غير متوفرة" else "Authentication data unavailable"}
            else Thread{
                try{
                    OpenListApi(ConnectionConfig(account.baseUrl,token)).listDirectory("/",1,1,true)
                    runOnUiThread{liveStatus.text=if(ar)"الاتصال ناجح؛ المصادقة مقبولة" else "Connected; authentication accepted"}
                }catch(error:Exception){
                    val failure=AccountConnectionFailureClassifier.classify(error)
                    runOnUiThread{liveStatus.text=when(failure){AccountConnectionFailure.AUTHENTICATION->if(ar)"فشل المصادقة؛ تحقق من رمز الوصول" else "Authentication failed; check the access token";AccountConnectionFailure.PERMISSION->if(ar)"الحساب متصل لكن لا يملك صلاحية قراءة الجذر" else "Connected, but root access is not permitted";AccountConnectionFailure.NETWORK->if(ar)"تعذر الاتصال بالخادم" else "Server connection failed"}}
                }
            }.start()
        },LinearLayout.LayoutParams(0,-2,1f))
        actions.addView(UiKit.button(this,if(ar)"فتح الحساب" else "Open account"){connect(account,false)},LinearLayout.LayoutParams(0,-2,1f))
        actions.addView(UiKit.button(this,if(ar)"إدارة الحساب" else "Manage account"){section=Sections.SOURCES;renderSection()},LinearLayout.LayoutParams(0,-2,1f))
        card.addView(actions)
        card.addView(UiKit.button(this,if(ar)"تحديث بيانات الحساب" else "Refresh account data"){
            refreshComparisonAccount(account,liveStatus)
        },LinearLayout.LayoutParams(-1,-2))
        p.addView(card)
    }
    if(includedProfiles.size<2){p.addView(UiKit.text(this,if(ar)"أدرج حسابين على الأقل في المقارنة باستخدام مفاتيح الاختيار أعلاه." else "Include at least two accounts using the checkboxes above.",13f,Ds.muted()));scroll(p);return}
    fun spinner(initial:Int)=Spinner(this).apply{adapter=ArrayAdapter(this@compareAccounts,android.R.layout.simple_spinner_dropdown_item,includedProfiles.map{it.name});setSelection(initial)}
    val first=spinner(0);val second=spinner(1);val from=EditText(this).apply{hint=if(ar)"مسار الجذر في الحساب A" else "Root path in account A";setText("/");setSingleLine();UiKit.styleInput(this)};val to=EditText(this).apply{hint=if(ar)"مسار الوجهة في الحساب B" else "Destination path in account B";setText("/");setSingleLine();UiKit.styleInput(this)}
    p.addView(UiKit.text(this,if(ar)"الحساب A" else "Account A",14f,Ds.muted(),true));p.addView(first);p.addView(UiKit.text(this,if(ar)"الحساب B" else "Account B",14f,Ds.muted(),true));p.addView(second);p.addView(from);p.addView(to)
    val results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    p.addView(UiKit.button(this,if(ar)"مقارنة الفهارس" else "Compare indexes",true){
        if(first.selectedItemPosition==second.selectedItemPosition){Toast.makeText(this,if(ar)"اختر حسابين مختلفين." else "Choose two different accounts.",Toast.LENGTH_SHORT).show();return@button}
        val a=includedProfiles[first.selectedItemPosition];val b=includedProfiles[second.selectedItemPosition]
        val indexAStatus=db.lastIndexedScan(a.baseUrl)?.split("|")?.getOrNull(3)
        val indexBStatus=db.lastIndexedScan(b.baseUrl)?.split("|")?.getOrNull(3)
        if(!AccountComparisonIndexPolicy.canCompare(indexAStatus,indexBStatus)){
            Toast.makeText(this,if(ar)"يلزم اكتمال فهرسة ناجحة للحسابين قبل المقارنة. حدّث بيانات الحسابين أولاً." else "Both accounts need a completed index before comparison. Refresh both account indexes first.",Toast.LENGTH_LONG).show()
            return@button
        }
        val rootA=from.text.toString().trim().trimEnd('/').ifBlank{"/"};val rootB=to.text.toString().trim().trimEnd('/').ifBlank{"/"}
        results.removeAllViews();results.addView(ProgressBar(this));Thread{val under:(FileItem,String)->String?={item,root->if(root=="/")item.path.trimStart('/') else item.path.removePrefix(root).trimStart('/').takeIf{item.path==root||item.path.startsWith("$root/")}};val inventoryA=db.remoteInventory(a.baseUrl);val inventoryB=db.remoteInventory(b.baseUrl);cacheIndexedSizes(a,inventoryA);cacheIndexedSizes(b,inventoryB);val rowsA=inventoryA.mapNotNull{item->under(item,rootA)?.let{it to item}}.toMap();val rowsB=inventoryB.mapNotNull{item->under(item,rootB)?.let{it to item}}.toMap();val onlyA=rowsA.filterKeys{it !in rowsB};val onlyB=rowsB.filterKeys{it !in rowsA};val both=rowsA.keys.intersect(rowsB.keys);val sizeDiff=both.filter{rowsA[it]?.size!=rowsB[it]?.size};runOnUiThread{results.removeAllViews();results.addView(UiKit.card(this).apply{addView(UiKit.text(this@compareAccounts,"${if(ar)"في A فقط" else "Only in A"}: ${onlyA.size}    •    ${if(ar)"في B فقط" else "Only in B"}: ${onlyB.size}",15f,Ds.ink(),true));addView(UiKit.text(this@compareAccounts,"${if(ar)"مشتركة" else "In both"}: ${both.size}    •    ${if(ar)"اختلاف الحجم" else "Size differs"}: ${sizeDiff.size}",13f,Ds.teal(),true))});onlyA.entries.take(100).forEach{(relative,item)->results.addView(UiKit.text(this@compareAccounts,"A  •  $relative  •  ${insights.readable(indexedSize(a,item))}",12f,Ds.muted()))};onlyB.entries.take(100).forEach{(relative,item)->results.addView(UiKit.text(this@compareAccounts,"B  •  $relative  •  ${insights.readable(indexedSize(b,item))}",12f,Ds.muted()))};sizeDiff.take(100).forEach{relative->results.addView(UiKit.text(this@compareAccounts,"≠  $relative  •  ${insights.readable(rowsA[relative]?.size?:0)} / ${insights.readable(rowsB[relative]?.size?:0)}",12f,Ds.BRAND))};val missingKeys=onlyA.keys;val topMissing=onlyA.filterKeys{key->val parts=key.split('/').filter{it.isNotBlank()};(1 until parts.size).none{parts.take(it).joinToString("/") in missingKeys}};if(topMissing.isNotEmpty())results.addView(UiKit.button(this@compareAccounts,if(ar)"معاينة نسخ العناصر الناقصة إلى B (${topMissing.size})" else "Preview copy of missing items to B (${topMissing.size})",true){val totalBytes=topMissing.values.sumOf{indexedSize(a,it)};val detail=topMissing.entries.take(25).joinToString("\n"){ "${it.key} • ${insights.readable(indexedSize(a,it.value))}" }+if(topMissing.size>25)"\n…" else "";DialogThemes.builder(this@compareAccounts).setTitle(if(ar)"تأكيد نسخ العناصر الناقصة" else "Confirm copy of missing items").setMessage("${topMissing.size} entries • ${insights.readable(totalBytes)}\n${a.name}: $rootA\n→ ${b.name}: $rootB\n\n$detail\n\n${if(ar)"لن يتم استبدال أي عنصر موجود." else "Existing items will never be overwritten."}").setNegativeButton(Tr.text(this@compareAccounts,"cancel"),null).setPositiveButton(if(ar)"نسخ" else "Copy"){_,_->enqueueIndexedCopy(a,b,rootA,rootB,topMissing)}.show()})}}.start()
    });addCard(p,results);scroll(p)
}

internal fun MainActivity.refreshComparisonAccount(account:AccountProfile,statusView:TextView){
    val ar=LanguageManager.rtl(this)
    if(remoteScanActive||db.scanHistory(100).any{it.split("|").getOrNull(4)?.let{status->status in setOf("Running","Paused","Interrupted")}==true}){
        statusView.text=if(ar)"يوجد فحص آخر قيد التنفيذ؛ انتظر اكتماله أولاً." else "Another scan is active; wait for it to finish."
        return
    }
    if(accountsRepo.token(account).isBlank()){
        statusView.text=if(ar)"بيانات المصادقة غير متوفرة؛ أعد إدخال الرمز من إدارة الحساب." else "Authentication data unavailable; update the token in account management."
        return
    }
    val runId=db.beginScan(account.baseUrl,"FULL")
    remoteScanActive=true;remoteScanMode="FULL";remoteScanCount=0;remoteScanPath="/"
    statusView.text=if(ar)"بدأ تحديث بيانات الحساب وفهرسته…" else "Account data refresh and indexing started…"
    try{
        RemoteScanService.start(this,runId,account.baseUrl,"FULL","/")
    }catch(error:Exception){
        remoteScanActive=false
        db.finishScan(runId,0,"Failed",error.message?:"Could not start account refresh")
        statusView.text=if(ar)"تعذر بدء التحديث: "+(error.message?: "خطأ غير معروف") else "Could not start refresh: "+(error.message?: "Unknown error")
        return
    }
    remoteScanMonitor?.let{searchHandler.removeCallbacks(it)}
    val poll=object:Runnable{
        override fun run(){
            if(isFinishing){remoteScanMonitor=null;return}
            val scan=db.lastScan(account.baseUrl)?.split('|')
            val state=scan?.getOrNull(3).orEmpty()
            if(state in setOf("Running","Paused","Interrupted")){
                remoteScanCount=scan?.getOrNull(2)?.toIntOrNull()?:remoteScanCount
                statusView.text=if(ar)"تحديث الحساب: ${state} • ${remoteScanCount} عنصر" else "Refreshing account: ${state} • ${remoteScanCount} items"
                searchHandler.postDelayed(this,1000)
            }else{
                remoteScanActive=false;remoteScanMonitor=null
                if(state=="Completed"){
                    statusView.text=if(ar)"تم تحديث الفهرس: ${scan?.getOrNull(2)?:0} عنصر" else "Index refreshed: ${scan?.getOrNull(2)?:0} items"
                }else{
                    val error=scan?.getOrNull(4).orEmpty()
                    val suffix=if(error.isBlank())"" else ": ${error}"
                    statusView.text=if(ar)"فشل تحديث الحساب${suffix}" else "Account refresh failed${suffix}"
                }
                if(section==Sections.COMPARE)renderSection()
            }
        }
    }
    remoteScanMonitor=poll
    searchHandler.postDelayed(poll,1000)
}

internal fun MainActivity.indexedSize(account:AccountProfile,item:FileItem):Long=if(!item.isDirectory)item.size else cloudIndexedSizes[account.baseUrl+"::"+item.path]?:item.size

internal fun MainActivity.cacheIndexedSizes(account:AccountProfile,items:List<FileItem>){val prefix=account.baseUrl+"::";cloudIndexedSizes.keys.filter{it.startsWith(prefix)}.forEach{cloudIndexedSizes.remove(it)};items.filterNot{it.isDirectory}.forEach{item->cloudIndexedSizes[prefix+item.path]=item.size;var parent=item.path.substringBeforeLast('/').ifBlank{ "/" };while(parent!="/"){cloudIndexedSizes.merge(prefix+parent,item.size,Long::plus);parent=parent.substringBeforeLast('/').ifBlank{ "/" }};cloudIndexedSizes.merge(prefix+"/",item.size,Long::plus)}}

internal fun MainActivity.enqueueIndexedCopy(source:AccountProfile,target:AccountProfile,sourceRoot:String,targetRoot:String,items:Map<String,FileItem>){
    val entries=items.map{(relative,item)->
        val parentRelative=relative.substringBeforeLast('/',"")
        val sourceParent=item.path.substringBeforeLast('/').ifBlank{"/"}
        val targetParent=if(parentRelative.isBlank())targetRoot else targetRoot.trimEnd('/')+"/"+parentRelative
        CrossAccountTransfer.PathEntry(item,sourceParent,targetParent)
    }
    val sourceApi=OpenListApi(ConnectionConfig(source.baseUrl,accountsRepo.token(source)))
    val targetApi=OpenListApi(ConnectionConfig(target.baseUrl,accountsRepo.token(target)))
    val sourceRepo=OpenListRepository(sourceApi,cache,source.baseUrl)
    val targetRepo=OpenListRepository(targetApi,cache,target.baseUrl)
    operationQueue.enqueue("Compare missing copy","${source.name}:$sourceRoot","${target.name}:$targetRoot",entries.size,retrySafeAfterProgress=source.baseUrl!=target.baseUrl,resumePayload=transferPayload(source.baseUrl,target.baseUrl,false,entries,source.baseUrl!=target.baseUrl),accountUrls=setOf(source.baseUrl,target.baseUrl)){ctx->
        if(source.baseUrl!=target.baseUrl){
            SafDownload.downloadBlockMessage(this)?.let{throw IllegalStateException(it)}
            CrossAccountTransfer(sourceRepo,sourceApi,targetRepo,targetApi).transferPaths(entries,false,{ctx.isCancelled},{ctx.progress(it)})
        }else{
            entries.forEachIndexed{index,entry->
                ctx.checkpoint();var page=1;var total:Int
                do{
                    val listing=targetRepo.list(entry.targetParent,page,100,true)
                    val value=when(listing){is ApiResult.Success->listing.value;is ApiResult.Failure->throw IllegalStateException(listing.message);else->throw IllegalStateException("Cannot verify destination folder")}
                    if(value.items.any{it.name.equals(entry.item.name,true)})throw IllegalStateException("Destination already contains ${entry.item.name}; no files were overwritten")
                    total=value.total;page++
                }while((page-1)*UiKit.pageSize<total)
                when(val result=targetRepo.copy(entry.sourceParent,entry.targetParent,listOf(entry.item.name))){is ApiResult.Success->Unit;is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("OpenList copy failed")}
                val verified=targetRepo.details(entry.targetParent.trimEnd('/')+"/"+entry.item.name)
                if(verified !is ApiResult.Success||(!entry.item.isDirectory&&verified.value.item.size!=entry.item.size))throw IllegalStateException("Transfer verification failed for ${entry.item.name}")
                ctx.progress(index+1)
            }
        }
    }
    section=Sections.OPERATIONS;renderSection()
}

