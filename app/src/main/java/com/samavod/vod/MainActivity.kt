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

class MainActivity:Activity(){
    private var logQuery="";private var logFilter="all"
    internal var offlineIndexQuery="";private var helpQuery=""
    internal var movieSearchQuery="";internal var seriesSearchQuery=""
    internal var movieSort=VodLibrarySort.NAME;internal var seriesSort=VodLibrarySort.NAME
    internal val cloudIndexedSizes=java.util.concurrent.ConcurrentHashMap<String,Long>()
    private val cloudDuplicateSelected=linkedSetOf<String>()
    internal val rulePreviewExecutionGate=RulePreviewExecutionGate()
    internal var remoteSearchActive=false;internal var remoteSearchText="";internal var remoteSearchPage=1;internal var localSearchResults:List<RemoteEntry>?=null;internal var localSearchOffset=0;private var searchGeneration=0;internal val remoteRequestEpoch=RemoteRequestEpoch();internal var remoteListingCancellation:RequestCancellation?=null;internal var remoteListingPage=1;internal val remotePageLoadGate=RemotePageLoadGate()
    internal lateinit var db:ScanDatabase;internal lateinit var engine:ScanEngine;internal lateinit var files:FileOps;private lateinit var cleanup:DuplicateCleanupEngine;internal lateinit var insights:Insights;private lateinit var secure:SecureStore;internal lateinit var accountsRepo:AccountRepository;internal lateinit var cache:CacheManager;internal lateinit var operationQueue:OperationQueue;internal lateinit var fileClipboard:FileClipboard
    internal var showFileSize=true;internal var showFileModified=true
    internal lateinit var root:LinearLayout;internal lateinit var body:LinearLayout;internal lateinit var footer:LinearLayout;internal var api:OpenListApi?=null;internal var repository:OpenListRepository?=null;internal var connectionState=ConnectionState.OFFLINE;internal var remoteListingAvailable=false;internal var remoteStale=false;internal var remoteTotal=0;internal var directoryWritable=false;internal var gridView=false;internal var globalSearch=false;internal var remoteQuery="";internal var remoteSort="name";internal var remoteSortDescending=false;private var remoteScanner:RemoteLibraryScanner?=null;internal var remoteScanActive=false;@Volatile internal var remoteScanCount=0;@Volatile internal var remoteScanPath="/";internal var remoteScanLastUiUpdate=0L;private var remoteScanOperationId=0L;internal var remoteScanMode="FULL";internal var remoteScanMonitor:Runnable?=null;internal var transientScanItems:List<FileItem> = emptyList();internal var remoteClipboard:List<RemoteEntry> = emptyList();internal var clipboardAccount="";internal var clipboardPath="/";internal var clipboardMove=false;private var networkCallback:android.net.ConnectivityManager.NetworkCallback?=null;internal val analyticsRequestGate=AnalyticsRequestGate();internal var analyticsFilter=AnalyticsFilter();internal var analyticsPeriodDays=0;internal var searchHandler=android.os.Handler(android.os.Looper.getMainLooper());internal var searchJob:Runnable?=null;internal var section=Sections.HOME;internal var query="";internal var filter="all";private var scanUri:Uri?=null;internal var scanning=false;internal var scanPaused=false;internal var scanCount=0;private var scanLastUiUpdate=0L;private var organizingMove=false;internal var pendingRemote:RemoteEntry?=null;internal var pendingBackup:ByteArray?=null;internal var pendingBackupBaseline:String?=null;internal var pendingExport:ByteArray?=null;internal val selected=linkedSetOf<String>();internal val remoteSelected=linkedSetOf<String>();private val dupeSelected=linkedSetOf<String>();internal var remote= mutableListOf<RemoteEntry>();internal var remoteError:String?=null;internal var remotePath="/";internal var activeUrl="";internal var activeToken="";internal var popup:PopupWindow?=null
    override fun attachBaseContext(newBase:Context){super.attachBaseContext(LanguageManager.localized(newBase))}
    // targetSdk 36: onBackPressed() is no longer called, so back must be handled through OnBackInvokedCallback (API 33+).
    private fun registerBackHandler(){if(android.os.Build.VERSION.SDK_INT>=33){val callback=android.window.OnBackInvokedCallback{handleBack()};onBackInvokedDispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback)}}
    private fun handleBack(){
        val drawer=popup;if(drawer!=null&&drawer.isShowing){drawer.dismiss();return}
        if(section==Sections.FILE_MANAGER){
            if(remoteSelected.isNotEmpty()){remoteSelected.clear();renderSection();return}
            if(connectionState==ConnectionState.CONNECTED&&remotePath!="/"){remotePath=remotePath.substringBeforeLast('/',"").ifBlank{"/"};loadRemote(activeUrl,activeToken);return}
        }
        if(section!=Sections.HOME){section=Sections.HOME;renderSection();return}
        finish()
    }
    // API 33+ uses the registered OnBackInvokedCallback; this override is only the API 26–32 fallback.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Deprecated("Handled by OnBackInvokedCallback on API 33+") override fun onBackPressed(){if(android.os.Build.VERSION.SDK_INT<33)handleBack()}
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val savedSettings=SettingsRepository(this).read();Ds.dark=SettingsRepository(this).isDarkTheme(this);UiKit.textScale=savedSettings.textScale;UiKit.iconScale=savedSettings.iconScale;UiKit.pageSize=savedSettings.pageSize;UiKit.animationsEnabled=savedSettings.animationsEnabled;gridView=savedSettings.gridView;remoteSort=savedSettings.sortOrder;remoteSortDescending=savedSettings.sortDescending;showFileSize=savedSettings.showFileSize;showFileModified=savedSettings.showFileModified;section=savedInstanceState?.getString("current_section")?.let{key->Sections.values().firstOrNull{it.key==key}}?:Sections.HOME;Contrast.load(this);applySystemBars();db=ScanDatabase(this);db.recoverInterruptedScans();val savedScan=db.resumableScan();if(savedScan!=null){remoteScanActive=true;remoteScanCount=savedScan.count;remoteScanPath=savedScan.activePath;remoteScanMode=savedScan.mode;RemoteScanService.control(this,RemoteScanService.ACTION_RECOVER)};BackupScheduler.ensure(this);fileClipboard=FileClipboard(db);db.clipboard()?.let{clip->remoteClipboard=clip.items;clipboardAccount=clip.sourceAccount;clipboardPath=clip.sourcePath;clipboardMove=clip.operation=="MOVE"};engine=ScanEngine(this,db);files=FileOps(this,db);cleanup=DuplicateCleanupEngine(db,files);insights=Insights(db,cleanup);secure=SecureStore(this);accountsRepo=AccountRepository(db,secure);cache=CacheManager(this,db);operationQueue=OperationQueue(db){id->db.tasks().firstOrNull{it.id==id}?.let{OperationNotifications.update(this,it)}};operationQueue.setRecoveryResolver(::restoreTransferWork);savedScan?.let{startRemoteScanMonitor(it.id,it.mode,it.root)};render();val saved=accountsRepo.all().firstOrNull{it.active}?:accountsRepo.all().firstOrNull();if(saved!=null){val last=db.recent().firstOrNull{it.first==saved.baseUrl}?.second;connect(saved,true,last)};registerNetworkCallback();registerBackHandler()}
    override fun onConfigurationChanged(newConfig:android.content.res.Configuration){super.onConfigurationChanged(newConfig);val settings=SettingsRepository(this);if(settings.themeMode()==ThemeMode.SYSTEM){Ds.dark=settings.isDarkTheme(this);if(::root.isInitialized)refreshTheme()}}
    override fun onSaveInstanceState(outState:Bundle){outState.putString("current_section",section.key);super.onSaveInstanceState(outState)}
    private fun registerNetworkCallback(){try{val cm=getSystemService(android.net.ConnectivityManager::class.java)?:return;networkCallback=object:android.net.ConnectivityManager.NetworkCallback(){override fun onLost(network:android.net.Network){runOnUiThread{if(connectionState==ConnectionState.CONNECTED){connectionState=ConnectionState.OFFLINE;remoteStale=remoteListingAvailable;remoteError=if(remoteListingAvailable)if(LanguageManager.rtl(this@MainActivity))"غير متصل • تعرض البيانات المحفوظة." else "Offline • showing the last saved data." else null;renderSection()}}};override fun onAvailable(network:android.net.Network){runOnUiThread{if(connectionState==ConnectionState.OFFLINE||connectionState==ConnectionState.ERROR){val account=accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:accountsRepo.all().firstOrNull{it.active};if(account!=null)connect(account,true)}}}};cm.registerDefaultNetworkCallback(networkCallback!!)}catch(e:Exception){AppLog.error("network callback",e)}}
    override fun onDestroy(){remoteListingCancellation?.cancel();remoteRequestEpoch.invalidate();analyticsRequestGate.invalidate();remoteScanMonitor?.let{searchHandler.removeCallbacks(it)};searchJob?.let{searchHandler.removeCallbacks(it)};try{popup?.dismiss()}catch(_:Exception){};networkCallback?.let{try{getSystemService(android.net.ConnectivityManager::class.java)?.unregisterNetworkCallback(it)}catch(_:Exception){}};if(::operationQueue.isInitialized)operationQueue.close();super.onDestroy()}
    @Deprecated("Uses the platform permission callback") override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==53){val allowed=grantResults.firstOrNull()==android.content.pm.PackageManager.PERMISSION_GRANTED;if(allowed)SettingsRepository(this).setOperationNotifications(true);Toast.makeText(this,if(allowed)if(LanguageManager.rtl(this))"تم تفعيل إشعارات العمليات." else "Operation notifications enabled." else if(LanguageManager.rtl(this))"لم يتم منح صلاحية الإشعارات." else "Notification permission was not granted.",Toast.LENGTH_LONG).show();renderSection()}}
    @Deprecated("Uses the platform document picker") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK){if(requestCode==46){pendingBackup=null;pendingBackupBaseline=null};return};data?.data?.let{uri->if(requestCode==41||requestCode==42)try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)}catch(_:Exception){};when(requestCode){41->{scanUri=uri;startScan(uri)};42->organize(uri);44->uploadRemote(uri);45->downloadRemote(uri);46->writeBackup(uri);47->readBackup(uri);48->writeExport(uri)}}}
    // Item 13 section 10: offerTemporaryReport (in SeriesMoviesScreen.kt) needs the
    // protected startActivityForResult; this internal wrapper is the only bridge.
    internal fun startActivityForResultInternal(intent:Intent,requestCode:Int){startActivityForResult(intent,requestCode)}
    internal fun library(){val p=page(if(section==Sections.SCAN)Tr.text(this,"scan") else Tr.text(this,"library"),"${db.count()} ${Tr.text(this,"scanProgress")}");space(p,12);val controls=UiKit.card(this);controls.addView(UiKit.button(this,"＋   ${Tr.text(this,"choose")}",true){pickFolder()});if(scanning){space(controls,8);controls.addView(UiKit.text(this,"${Tr.text(this,"loading")} $scanCount ${Tr.text(this,"scanProgress")}",14f,Ds.BRAND,true).apply{tag="scan_progress"});controls.addView(UiKit.row(this,UiKit.button(this,if(scanPaused)"▶  ${if(LanguageManager.rtl(this))"متابعة" else "Resume"}" else "Ⅱ  ${if(LanguageManager.rtl(this))"إيقاف مؤقت" else "Pause"}"){scanPaused=!scanPaused;engine.pause(scanPaused);renderSection()},UiKit.button(this,"■  ${if(LanguageManager.rtl(this))"إلغاء" else "Cancel"}"){engine.cancel();scanning=false;scanPaused=false;renderSection()}))};addCard(p,controls)
        val search=EditText(this).apply{hint=Tr.text(this@MainActivity,"search");textSize=15f;UiKit.styleInput(this);setSingleLine();setText(query);addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){query=s?.toString().orEmpty();renderList(p)};override fun afterTextChanged(s:Editable?){}})};p.addView(search,LinearLayout.LayoutParams(-1,dp(48)));val chips=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf("all","video","audio").forEach{k->chips.addView(UiKit.button(this,Tr.text(this,k),filter==k){filter=k;renderSection()},LinearLayout.LayoutParams(0,dp(48),1f))};p.addView(chips);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="items"};p.addView(list);fillItems(list);scroll(p)}
    private fun renderList(page:LinearLayout){(page.findViewWithTag<LinearLayout>("items"))?.let(::fillItems)}
    private fun fillItems(list:LinearLayout){list.removeAllViews();val items=db.items(query,filter);if(items.isEmpty()){addCard(list,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,Tr.text(this@MainActivity,"empty"),14f,Ds.muted()))});return};if(selected.isNotEmpty())list.addView(UiKit.row(this,UiKit.button(this,"✎  ${if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename"}"){renameSelected()},UiKit.button(this,"⇄  ${if(LanguageManager.rtl(this))"تنظيم" else "Organize"}"){organizeSelected()},UiKit.button(this,"⌫  ${Tr.text(this,"delete")} (${selected.size})",true){confirmDelete(selected.toSet())}))
        items.forEach{item->val c=UiKit.card(this);val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val box=CheckBox(this).apply{isChecked=selected.contains(item.uri);buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(checked)selected.add(item.uri)else selected.remove(item.uri);if(body.childCount>0)renderSection()}};row.addView(box);val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};details.addView(UiKit.text(this@MainActivity,item.name,15f,Ds.ink(),true));details.addView(UiKit.text(this@MainActivity,"${item.mime}  ·  ${insights.readable(item.size)}",12f,Ds.muted()));row.addView(details,LinearLayout.LayoutParams(0,-2,1f));c.addView(row);addCard(list,c)}}
    internal fun pickFolder(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,41)}
    private fun organizeSelected(){DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تنظيم الملفات" else "Organize files").setItems(arrayOf(if(LanguageManager.rtl(this))"نسخ إلى مجلد" else "Copy to folder",if(LanguageManager.rtl(this))"نقل إلى مجلد" else "Move to folder")){_,which->organizingMove=which==1;val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,42)}.setNegativeButton(Tr.text(this,"cancel"),null).show()}
    private fun organize(target:Uri){val items=db.items().filter{it.uri in selected};Thread{val done=items.count{files.copy(it,target,organizingMove)};runOnUiThread{selected.clear();Toast.makeText(this,"$done ${Tr.text(this,"done")}",Toast.LENGTH_SHORT).show();renderSection()}}.start()}
    private fun startScan(uri:Uri){scanning=true;scanPaused=false;scanCount=0;scanLastUiUpdate=0L;section=Sections.SCAN;renderSection();engine.scan(uri,{n,name->scanCount=n;val now=android.os.SystemClock.elapsedRealtime();if(now-scanLastUiUpdate>=300L||n==1){scanLastUiUpdate=now;runOnUiThread{body.findViewWithTag<TextView>("scan_progress")?.text="$n • $name"}}},{result->runOnUiThread{scanning=false;scanPaused=false;val ar=LanguageManager.rtl(this);val message=LocalScanResultPresenter.present(result,ar).message;Toast.makeText(this,message,Toast.LENGTH_LONG).show();renderSection()}})}
    private fun confirmDelete(uris:Set<String>){deleteWithConfirmation(DeleteKind.LOCAL_FILES,Tr.text(this,"confirmDelete")){val safe=DuplicateCleanupPolicy.safeSelection(cleanup.groups(),uris);val protectedCount=uris.size-safe.size;val n=cleanup.remove(uris);selected.clear();val detail=if(protectedCount>0)" • $protectedCount kept" else "";Toast.makeText(this,"$n ${Tr.text(this,"done")}$detail",Toast.LENGTH_SHORT).show();renderSection()}}
    private fun confirmDuplicateDelete(uris:Set<String>){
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
    private fun renameSelected(){val item=db.items().find{it.uri in selected}?:return;val input=EditText(this).apply{setText(item.name);UiKit.styleInput(this)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename").setView(input).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->if(files.rename(item,input.text.toString())){selected.clear();renderSection()}}.show()}
    internal fun duplicates(){
        val ar=LanguageManager.rtl(this);val p=page(Tr.text(this,"duplicates"),if(ar)"لن يحذف التطبيق شيئًا إلا بعد تحديدك وتأكيدك." else "Nothing is deleted until you select it and confirm.")
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};content.addView(ProgressBar(this));content.addView(UiKit.text(this,if(ar)"جارٍ تحليل فهارس التكرار…" else "Analyzing duplicate indexes…",14f,Ds.muted()));p.addView(content);scroll(p)
        Thread{val local=cleanup.groups();val cloud=accountsRepo.all().flatMap{account->db.remoteInventory(account.baseUrl).map{account to it}};cloud.groupBy{it.first}.forEach{(account,rows)->cacheIndexedSizes(account,rows.map{it.second})};val groups=DuplicateManager().remoteGroups(cloud);runOnUiThread{
            content.removeAllViews();content.addView(UiKit.text(this,if(ar)"الملفات المحلية المتطابقة" else "Exact local duplicates",17f,Ds.ink(),true))
            if(local.isEmpty())content.addView(UiKit.text(this,Tr.text(this,"noDupes"),14f,Ds.muted()))
            local.forEach{group->val card=UiKit.card(this);card.addView(UiKit.text(this,"${group.size} × ${group.first().name}",15f,Ds.ink(),true));card.addView(UiKit.text(this,"${insights.readable(cleanup.reclaimable(group))} recoverable",12f,Ds.teal()));group.forEach{item->val line=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val box=CheckBox(this).apply{isChecked=item.uri in dupeSelected;buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(checked)dupeSelected.add(item.uri)else dupeSelected.remove(item.uri)}};line.addView(box);line.addView(UiKit.text(this@MainActivity,"${item.name}  •  ${insights.readable(item.size)}\n${item.uri}",12f,Ds.muted()).apply{setTextIsSelectable(true)});card.addView(line)};addCard(content,card)}
            if(local.isNotEmpty()){content.addView(UiKit.button(this,Tr.text(this,"select")){dupeSelected.clear();local.forEach{dupeSelected.addAll(cleanup.autoSelect(it))};renderSection()});content.addView(UiKit.button(this,"⌫  ${Tr.text(this,"clean")} (${dupeSelected.size})",true){confirmDuplicateDelete(dupeSelected.toSet())})}
            space(content,16);content.addView(UiKit.text(this,if(ar)"التكرارات السحابية • ملفات ومجلدات" else "Cloud duplicates • files and folders",17f,Ds.ink(),true))
            if(cloud.isEmpty())content.addView(UiKit.text(this,if(ar)"افحص مكتبات الحسابات لاكتشاف الملفات." else "Scan account libraries to find duplicates.",13f,Ds.muted()))
            groups.forEach{group->val card=UiKit.card(this);card.addView(UiKit.text(this,"${if(group.folder)"📁" else "${group.items.size} ×"}  ${group.signature}",15f,Ds.ink(),true));val confidenceLabel=when{group.folder->if(ar)"مجلدات • تطابق اسم فقط؛ لا حذف من اقتراحات المكررات" else "Folders • name-only match; cleanup disabled";group.confidence=="hash match"->if(ar)"تطابق مؤكد • بصمة المحتوى" else "Confirmed match • content hash";group.confidence=="normalized name + size"->if(ar)"تطابق محتمل • الاسم والحجم فقط" else "Possible match • normalized name + size";else->if(ar)"تطابق محتمل • يلزم فحص المحتوى" else "Possible match • inspect contents"};card.addView(UiKit.text(this,"$confidenceLabel • ${if(group.folder)if(ar)"قارن المحتويات يدوياً" else "compare contents manually" else insights.readable(group.items.firstOrNull()?.let{indexedSize(it.account,it.file)}?:0)}",12f,Ds.teal()));group.items.forEach{candidate->val key=candidate.account.baseUrl+"::"+candidate.file.path;val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val protected=AccountSafety.isProtected(candidate.account);val box=CheckBox(this).apply{isEnabled=!group.folder;isChecked=!group.folder&&key in cloudDuplicateSelected;buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(group.folder){isChecked=false;cloudDuplicateSelected.remove(key)}else if(checked)cloudDuplicateSelected.add(key)else cloudDuplicateSelected.remove(key)}};row.addView(box);row.addView(UiKit.text(this@MainActivity,"${candidate.account.name}${if(protected)" 🔒" else ""}\n${candidate.file.path}  •  ${insights.readable(indexedSize(candidate.account,candidate.file))}  •  ${candidate.file.modified}",12f,Ds.muted()),LinearLayout.LayoutParams(0,-2,1f));card.addView(row)};card.addView(UiKit.button(this,if(ar)"مراجعة آمنة للمجموعة" else "Review group safely"){showDuplicateGroupReview(group)});addCard(content,card)}
            if(groups.isNotEmpty()){content.addView(UiKit.button(this,if(ar)"تحديد النسخ الأقدم" else "Select older copies"){cloudDuplicateSelected.clear();cloudDuplicateSelected.addAll(CloudDuplicateCleanupPolicy.olderKeys(groups));renderSection()});content.addView(UiKit.button(this,if(ar)"حذف المحدد (${cloudDuplicateSelected.size})" else "Delete selected (${cloudDuplicateSelected.size})",true){confirmCloudDuplicateDelete(groups,cloudDuplicateSelected.toSet())})}
        }}.start()
    }
    private fun showDuplicateGroupReview(group:RemoteDuplicateGroup){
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
    private fun confirmCloudDuplicateDelete(groups:List<RemoteDuplicateGroup>,requestedKeys:Set<String>){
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
    internal fun sources(){
        val p=page(if(LanguageManager.rtl(this))"حسابات OpenList" else "OpenList accounts",if(LanguageManager.rtl(this))"أضف خادمًا أو أعد الاتصال بحساب محفوظ." else "Add a server or reconnect to a saved account.")
        val form=UiKit.card(this)
        val name=EditText(this).apply{hint=if(LanguageManager.rtl(this@MainActivity))"اسم الحساب" else "Account name";setSingleLine();UiKit.styleInput(this)}
        val url=EditText(this).apply{hint=Tr.text(this@MainActivity,"url");setSingleLine();inputType=android.text.InputType.TYPE_TEXT_VARIATION_URI;UiKit.styleInput(this)}
        val token=EditText(this).apply{hint=Tr.text(this@MainActivity,"token");setSingleLine();inputType=129;UiKit.styleInput(this)}
        form.addView(name);form.addView(url);form.addView(token)
        val tier=Spinner(this).apply{adapter=object: ArrayAdapter<String>(this@MainActivity,android.R.layout.simple_spinner_item,arrayOf("FULL","TEMP")){override fun getView(position:Int,convertView:View?,parent:android.view.ViewGroup):View=UiKit.text(this@MainActivity,getItem(position).orEmpty(),15f,Ds.ink()).apply{setPadding(dp(10),dp(12),dp(10),dp(12))};override fun getDropDownView(position:Int,convertView:View?,parent:android.view.ViewGroup):View=UiKit.text(this@MainActivity,getItem(position).orEmpty(),15f,Ds.ink()).apply{setBackgroundColor(Ds.card());setPadding(dp(12),dp(12),dp(12),dp(12))}}}
        form.addView(tier)
        form.addView(UiKit.button(this,if(LanguageManager.rtl(this))"حفظ واتصال" else "Save and connect",true){
            val endpoint=url.text.toString().trim();val accountName=name.text.toString().trim().ifBlank{endpoint.substringAfter("//").substringBefore('/')}
            try{val saved=accountsRepo.save(accountName,endpoint,token.text.toString(),tier.selectedItem.toString(),false);connect(saved,false)}catch(e:Exception){url.error=e.message?:Tr.text(this,"error")}
        });addCard(p,form)
        val saved=accountsRepo.all()
        p.addView(UiKit.text(this,if(LanguageManager.rtl(this))"الحسابات المحفوظة" else "Saved accounts",19f,Ds.ink(),true))
        if(saved.isEmpty())p.addView(UiKit.text(this,if(LanguageManager.rtl(this))"لا توجد حسابات. أضف رابط OpenList ورمز دخول صالحًا." else "No accounts yet. Add an OpenList URL and a valid token.",14f,Ds.muted()))
        saved.forEach{account->val c=UiKit.card(this);val ar=LanguageManager.rtl(this);val state=if(account.active)connectionLabel() else if(ar)"محفوظ" else "Saved";val tierLabel=AccountSafety.tierFor(account.name,account.tier);val protectedAccount=AccountSafety.isProtected(account);c.addView(UiKit.text(this,"☁  ${account.name}",18f,Ds.ink(),true));c.addView(UiKit.text(this,"$tierLabel  •  ${state}${if(protectedAccount)"  •  🔒 ${if(ar)"حساب مكتمل / محمي" else "Completed / protected"}" else if(AccountSafety.isTemporary(account.name))"  •  ${if(ar)"مؤقت" else "Temporary"}" else ""}",13f,if(protectedAccount)Ds.BRAND else if(account.active&&connectionState==ConnectionState.CONNECTED)Ds.teal() else Ds.muted(),true));c.addView(UiKit.text(this,account.baseUrl,12f,Ds.muted()).apply{maxLines=2});val count=db.remoteCount(account.baseUrl);val scan=db.lastScan(account.baseUrl);val scanTime=scan?.split('|')?.getOrNull(1)?.toLongOrNull();c.addView(UiKit.text(this,"${if(ar)"الملفات المفهرسة" else "Indexed files"}: $count${if(scanTime!=null)"  •  ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(scanTime))}" else ""}",12f,Ds.muted()));c.addView(UiKit.row(this,UiKit.button(this,if(ar)"اتصال" else "Connect",account.active){connect(account,false)},UiKit.button(this,if(ar)"مفضلة" else "Favorite"){db.favorite(account.baseUrl,"/",account.name,"account");Toast.makeText(this,if(ar)"أضيف الحساب للمفضلة" else "Account added to favorites",Toast.LENGTH_SHORT).show()}));c.addView(UiKit.row(this,UiKit.button(this,if(ar)"تنبيه الحماية" else "Protection notice"){Toast.makeText(this,if(ar)if(AccountSafety.isCompleted(account.name))"الحساب مكتمل ويتطلب تأكيداً إضافياً قبل الحذف أو النقل." else "تحقق من نوع الحساب قبل تنفيذ أي إجراء." else if(AccountSafety.isCompleted(account.name))"Completed account: extra confirmation is required before deletion or moving." else "Review the account type before destructive actions.",Toast.LENGTH_LONG).show()},UiKit.button(this,if(ar)"حذف الحساب" else "Remove account"){if(AccountSafety.isProtected(account))Toast.makeText(this,if(ar)"تنبيه: هذا الحساب محمي." else "Notice: this account is marked protected.",Toast.LENGTH_LONG).show();themedDialog(DialogThemes.builder(this).setMessage(if(ar)"حذف الحساب المحفوظ؟" else "Remove this saved account?").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"delete")){_,_->accountsRepo.remove(account);renderSection()}).show()}));addCard(p,c)}
        p.addView(UiKit.text(this,connectionLabel(),14f,when(connectionState){ConnectionState.CONNECTED->Ds.teal();ConnectionState.CONNECTING->Ds.BRAND;else->Ds.RED},true))
        if(connectionState!=ConnectionState.CONNECTED)p.addView(UiKit.button(this,if(LanguageManager.rtl(this))"إعادة الاتصال" else "Reconnect"){accountsRepo.all().firstOrNull()?.let{connect(it,false)}})
        scroll(p)
    }
    internal fun connectionLabel()=when(connectionState){ConnectionState.CONNECTED->if(LanguageManager.rtl(this))"متصل" else "Connected";ConnectionState.CONNECTING->if(LanguageManager.rtl(this))"جارٍ الاتصال…" else "Connecting…";ConnectionState.OFFLINE->if(LanguageManager.rtl(this))"غير متصل" else "Offline";ConnectionState.ERROR->if(LanguageManager.rtl(this))"تعذر الاتصال" else "Connection error"}
    internal fun connect(account:AccountProfile,automatic:Boolean,initialPath:String?=null){
        val keepSavedListing=activeUrl==account.baseUrl&&remoteListingAvailable;connectionState=ConnectionState.CONNECTING;if(!keepSavedListing){remoteListingAvailable=false;remote.clear();remoteTotal=0;remoteSelected.clear();remoteQuery="";remoteListingPage=1;remoteSearchPage=1;remoteSearchActive=false;remoteSearchText=""};remoteStale=keepSavedListing;remoteError=if(keepSavedListing)if(LanguageManager.rtl(this))"جارٍ إعادة الاتصال؛ يعرض آخر مجلد محفوظ." else "Reconnecting; the last saved folder remains visible." else null
        activeUrl=account.baseUrl;activeToken=accountsRepo.token(account);accountsRepo.activate(account)
        api=OpenListApi(ConnectionConfig(activeUrl,activeToken));repository=OpenListRepository(api!!,cache,activeUrl)
        if(!automatic){section=Sections.FILE_MANAGER;renderSection()}
        Thread{
            try{
                when(val check=repository!!.accountsAndStorages()){
                    is ApiResult.Success->{connectionState=ConnectionState.CONNECTED;remotePath=initialPath?.takeIf{it.startsWith("/")}?:"/";db.addRecent(activeUrl,remotePath);val page=repository!!.list(remotePath,1,UiKit.pageSize,true);if(page is ApiResult.Success){remote=page.value.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)}.toMutableList();sortRemote();remoteTotal=page.value.total;directoryWritable=page.value.writable;remoteListingAvailable=true;remoteStale=page.value.fromStaleCache;connectionState=if(remoteStale)ConnectionState.OFFLINE else ConnectionState.CONNECTED}else if(page is ApiResult.Failure)throw IllegalStateException(page.message)}
                    is ApiResult.Failure->throw IllegalStateException(check.message)
                    ApiResult.Cancelled->throw InterruptedException()
                    ApiResult.Loading->Unit
                }
                runOnUiThread{if(!automatic)section=Sections.FILE_MANAGER;renderSection()}
            }catch(e:Exception){connectionState=ConnectionState.ERROR;AppLog.error("connection",e);runOnUiThread{remoteError=if(e is java.net.UnknownHostException)if(LanguageManager.rtl(this))"تعذر الوصول إلى الخادم. تحقق من الشبكة والعنوان." else "Server unreachable. Check the network and URL." else e.message?:Tr.text(this,"error");if(!automatic)section=Sections.SOURCES;renderSection()}}
        }.start()
    }
    internal fun logs(){
        val entries=AppLog.entries()
        val p=page(Tr.text(this,"logs"),"${entries.size} entries")
        space(p)
        p.addView(LogsScreen(this).view(
            entries=entries,
            selectedFilter=logFilter,
            query=logQuery,
            onQueryChanged={logQuery=it},
            onQuerySubmitted={renderSection()},
            onFilterSelected={logFilter=it;renderSection()},
            onCopy={filtered->val text=filtered.joinToString("\n");(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(ClipData.newPlainText("Samavod logs",text));Toast.makeText(this,"Copied",Toast.LENGTH_SHORT).show()},
            onShare={filtered->val text=filtered.joinToString("\n");startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),if(LanguageManager.rtl(this))"مشاركة السجل" else "Share logs"))},
            onClear={themedDialog(DialogThemes.builder(this).setMessage(Tr.text(this,"clear")).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->AppLog.clear();renderSection()}).show()}
        ))
        scroll(p)
    }

    internal fun helpCenter(){
        HelpCenterDialog(this).show()
    }

    internal fun settings(){
        val ar=LanguageManager.rtl(this);val prefs=getSharedPreferences("samavod_settings",0);val p=page(Tr.text(this,"settings"));space(p)
        val lang=UiKit.card(this);lang.addView(UiKit.text(this,Tr.text(this,"language"),16f,Ds.ink(),true));lang.addView(UiKit.row(this,UiKit.button(this,"العربية",ar){LanguageManager.set(this,"ar");recreate()},UiKit.button(this,"English",!ar){LanguageManager.set(this,"en");recreate()}));addCard(p,lang)
        val settingsRepo=SettingsRepository(this);val selectedTheme=settingsRepo.themeMode();val theme=UiKit.card(this);theme.addView(UiKit.text(this,Tr.text(this,"theme"),16f,Ds.ink(),true));theme.addView(UiKit.row(this,UiKit.button(this,if(ar)"النظام" else "System",selectedTheme==ThemeMode.SYSTEM){settingsRepo.setThemeMode(ThemeMode.SYSTEM,SettingsPolicy.isSystemDark(resources.configuration.uiMode));Ds.dark=settingsRepo.isDarkTheme(this);refreshTheme()},UiKit.button(this,"☀  ${Tr.text(this,"light")}",selectedTheme==ThemeMode.LIGHT){settingsRepo.setThemeMode(ThemeMode.LIGHT,SettingsPolicy.isSystemDark(resources.configuration.uiMode));Ds.dark=false;refreshTheme()}));theme.addView(UiKit.button(this,"☾  ${Tr.text(this,"dark")}",selectedTheme==ThemeMode.DARK){settingsRepo.setThemeMode(ThemeMode.DARK,SettingsPolicy.isSystemDark(resources.configuration.uiMode));Ds.dark=true;refreshTheme()});theme.addView(UiKit.text(this,if(ar)"يتبع وضع الجهاز عند اختيار النظام." else "Follows your device appearance when System is selected.",12f,Ds.muted()));addCard(p,theme)
        addCard(p,UiKit.button(this,"◐  ${Tr.text(this,"contrast")}: ${if(Ds.contrast)"✓" else "○"}"){val enabled=!Ds.contrast;settingsRepo.setHighContrast(enabled);Contrast.set(this,enabled);refreshTheme()})
        // Item 134: explain high-contrast precedence over light/dark.
        p.addView(UiKit.text(this,if(ar)"التباين العالي يطغى على الفاتح والداكن عند تفعيله." else "High contrast takes precedence over light and dark when enabled.",12f,Ds.muted()))
        val display=UiKit.card(this);display.addView(UiKit.text(this,if(ar)"العرض والأداء" else "Display & performance",16f,Ds.ink(),true))
        display.addView(UiKit.text(this,if(ar)"حجم النص" else "Text size",13f,Ds.muted()));val textRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf(0.9f to if(ar)"صغير" else "Small",1f to if(ar)"قياسي" else "Standard",1.15f to if(ar)"كبير" else "Large").forEach{(scale,label)->textRow.addView(UiKit.button(this,label,UiKit.textScale==scale){settingsRepo.setTextScale(scale);UiKit.textScale=SettingsPolicy.textScale(scale);recreate()},LinearLayout.LayoutParams(0,-2,1f))};display.addView(textRow)
        display.addView(UiKit.text(this,if(ar)"حجم الأيقونات" else "Icon size",13f,Ds.muted()));val iconRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf(0.9f to if(ar)"صغير" else "Small",1f to if(ar)"قياسي" else "Standard",1.2f to if(ar)"كبير" else "Large").forEach{(scale,label)->iconRow.addView(UiKit.button(this,label,UiKit.iconScale==scale){settingsRepo.setIconScale(scale);UiKit.iconScale=SettingsPolicy.iconScale(scale);recreate()},LinearLayout.LayoutParams(0,-2,1f))};display.addView(iconRow)
        display.addView(UiKit.text(this,if(ar)"عناصر الصفحة" else "Items per page",13f,Ds.muted()));val pageRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf(50,100,200).forEach{size->pageRow.addView(UiKit.button(this,size.toString(),UiKit.pageSize==size){settingsRepo.setPageSize(size);UiKit.pageSize=SettingsPolicy.pageSize(size);recreate()},LinearLayout.LayoutParams(0,-2,1f))};display.addView(pageRow)
        val animation=CheckBox(this).apply{text=if(ar)"تقليل الحركات" else "Reduce animations";isChecked=!UiKit.animationsEnabled;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->UiKit.animationsEnabled=!checked;settingsRepo.setAnimationsEnabled(UiKit.animationsEnabled)}};display.addView(animation);addCard(p,display)
        val filePrefs=UiKit.card(this);filePrefs.addView(UiKit.text(this,if(ar)"تفضيلات الملفات" else "File preferences",16f,Ds.ink(),true))
        filePrefs.addView(UiKit.row(this,UiKit.button(this,if(gridView){if(ar)"▦  شبكة افتراضية" else "▦  Default grid"}else{if(ar)"☷  قائمة افتراضية" else "☷  Default list"},true){gridView=!gridView;settingsRepo.setGridView(gridView);renderSection()}))
        filePrefs.addView(UiKit.text(this,if(ar)"الترتيب الافتراضي" else "Default sort order",13f,Ds.muted()))
        val sortRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        listOf("name" to if(ar)"الاسم" else "Name","date" to if(ar)"التاريخ" else "Date","size" to if(ar)"الحجم" else "Size","type" to if(ar)"النوع" else "Type").forEach{(key,label)->sortRow.addView(UiKit.button(this,label,remoteSort==key){remoteSort=key;settingsRepo.setSortOrder(key);sortRemote();renderSection()},LinearLayout.LayoutParams(0,-2,1f))}
        filePrefs.addView(sortRow)
        val directionLabel=if(remoteSortDescending){if(ar)"ترتيب تنازلي ✓" else "Descending ✓"}else{if(ar)"ترتيب تصاعدي" else "Ascending"}
        filePrefs.addView(UiKit.button(this,directionLabel,remoteSortDescending){remoteSortDescending=!remoteSortDescending;settingsRepo.setSortDescending(remoteSortDescending);sortRemote();renderSection()})
        val showSize=CheckBox(this).apply{text=if(ar)"إظهار حجم الملف" else "Show file size";isChecked=showFileSize;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->showFileSize=checked;settingsRepo.setShowFileSize(checked);if(section==Sections.FILE_MANAGER)renderSection()}}
        filePrefs.addView(showSize)
        val showModified=CheckBox(this).apply{text=if(ar)"إظهار تاريخ التعديل" else "Show modified date";isChecked=showFileModified;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->showFileModified=checked;settingsRepo.setShowFileModified(checked);if(section==Sections.FILE_MANAGER)renderSection()}}
        filePrefs.addView(showModified)
        val foldersFirstToggle=CheckBox(this).apply{text=SettingsTexts.foldersFirst(ar);isChecked=SettingsRepository(this@MainActivity).read().foldersFirst;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setFoldersFirst(checked);sortRemote();if(section==Sections.FILE_MANAGER)renderSection()}}
        filePrefs.addView(foldersFirstToggle)
        filePrefs.addView(UiKit.text(this,SettingsTexts.foldersFirstDescription(ar),12f,Ds.muted()))
        filePrefs.addView(UiKit.text(this,if(ar)"صيغة التاريخ" else "Date format",13f,Ds.muted()))
        val dateFormatRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val selectedDateFormat=settingsRepo.read().dateFormat
        DateFormatPreference.values().forEach{value->dateFormatRow.addView(UiKit.button(this,SettingsTexts.dateFormatLabel(ar,value),selectedDateFormat==value){settingsRepo.setDateFormat(value);renderSection()},LinearLayout.LayoutParams(0,-2,1f))}
        filePrefs.addView(dateFormatRow)
        filePrefs.addView(UiKit.row(this,UiKit.button(this,if(ar)"خيارات الفهرسة" else "Indexing options"){section=Sections.SCAN;renderSection()},UiKit.button(this,if(ar)"الفهرس دون اتصال" else "Offline index"){section=Sections.OFFLINE_INDEX;renderSection()}))
        addCard(p,filePrefs)
        val operationsPrefs=UiKit.card(this);operationsPrefs.addView(UiKit.text(this,if(ar)"التنزيلات والعمليات والسجل" else "Downloads, operations & history",16f,Ds.ink(),true))
        operationsPrefs.addView(UiKit.text(this,if(ar)"إدارة التنزيلات والإيقاف المؤقت والاستئناف والإلغاء وإعادة المحاولة متاحة لكل عملية من مركز العمليات." else "Download pause, resume, cancel and retry are managed per task in Operations Center.",12f,Ds.muted()))
        // Item 136: download-network policy key (consumer: SafDownload gate).
        val downloadPolicy=settingsRepo.read().downloadNetworkPolicy
        operationsPrefs.addView(UiKit.text(this,SettingsTexts.downloadNetworkTitle(ar),13f,Ds.ink(),true))
        operationsPrefs.addView(UiKit.text(this,SettingsTexts.downloadNetworkDescription(ar),12f,Ds.muted()))
        val downloadPolicyRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        listOf(DownloadNetworkPolicy.ANY,DownloadNetworkPolicy.UNMETERED_ONLY).forEach{value->downloadPolicyRow.addView(UiKit.button(this,SettingsTexts.downloadNetworkLabel(ar,value),downloadPolicy==value){settingsRepo.setDownloadNetworkPolicy(value);renderSection()},LinearLayout.LayoutParams(0,-2,1f))}
        operationsPrefs.addView(downloadPolicyRow)
        operationsPrefs.addView(UiKit.row(this,UiKit.button(this,if(ar)"مركز العمليات والتنزيلات" else "Operations & downloads"){section=Sections.OPERATIONS;renderSection()},UiKit.button(this,if(ar)"سجل العمليات" else "Operation log"){section=Sections.LOGS;renderSection()}))
        addCard(p,operationsPrefs)
        val notifications=OperationNotifications.enabled(this)
        val notificationCard=UiKit.card(this)
        notificationCard.addView(UiKit.text(this,if(ar)"إشعارات العمليات" else "Operation notifications",16f,Ds.ink(),true))
        notificationCard.addView(UiKit.text(this,if(notifications)if(ar)"مفعلة للعمليات الجارية والمنتهية." else "Enabled for running and finished tasks." else if(ar)"اختياري؛ يطلب Android الإذن عند التفعيل." else "Optional; Android asks for permission when enabled.",13f,Ds.muted()))
        notificationCard.addView(UiKit.button(this,if(notifications)if(ar)"إيقاف الإشعارات" else "Disable notifications" else if(ar)"تفعيل الإشعارات" else "Enable notifications",notifications){if(notifications){settingsRepo.setOperationNotifications(false);OperationNotifications.cancelAll(this@MainActivity)}else if(OperationNotifications.permissionGranted(this@MainActivity))settingsRepo.setOperationNotifications(true)else if(android.os.Build.VERSION.SDK_INT>=33)requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),53);renderSection()})
        // Item 137: progress/completion/failure sub-toggles. The
        // consumer is OperationNotifications via shouldNotifyOperation;
        // turning one off also sweeps already-posted cards of that kind
        // on the next update, and master-off cancels all immediately.
        val notificationSettings=settingsRepo.read()
        val progressToggle=CheckBox(this).apply{text=SettingsTexts.notificationProgress(ar);isChecked=notificationSettings.operationNotificationProgress;isEnabled=notifications;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setOperationNotificationProgress(checked)}}
        notificationCard.addView(progressToggle)
        val completionToggle=CheckBox(this).apply{text=SettingsTexts.notificationCompletion(ar);isChecked=notificationSettings.operationNotificationCompletion;isEnabled=notifications;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setOperationNotificationCompletion(checked)}}
        notificationCard.addView(completionToggle)
        val failureToggle=CheckBox(this).apply{text=SettingsTexts.notificationFailure(ar);isChecked=notificationSettings.operationNotificationFailure;isEnabled=notifications;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setOperationNotificationFailure(checked)}}
        notificationCard.addView(failureToggle)
        if(!notifications)notificationCard.addView(UiKit.text(this,SettingsTexts.notificationsMasterOffHint(ar),12f,Ds.muted()))
        addCard(p,notificationCard)
        val backgroundPrefs=UiKit.card(this);backgroundPrefs.addView(UiKit.text(this,if(ar)"العمليات والخلفية" else "Operations & background",16f,Ds.ink(),true))
        // Automatic post-scan backup remains available in the existing Backup & restore screen.
        val interval=prefs.getLong(BackupScheduler.PREF_INTERVAL,0L)
        val intervalLabel=when(interval){BackupScheduler.DAILY->if(ar)"يومي" else "Daily";BackupScheduler.WEEKLY->if(ar)"أسبوعي" else "Weekly";else->if(ar)"متوقفة" else "Off"};backgroundPrefs.addView(UiKit.text(this,(if(ar)"جدولة النسخ: " else "Backup schedule: ")+intervalLabel,12f,Ds.muted()))
        backgroundPrefs.addView(UiKit.button(this,if(ar)"إعداد جدولة النسخ الاحتياطي" else "Configure backup schedule"){chooseBackupSchedule()})
        addCard(p,backgroundPrefs)
        val accountsPrefs=UiKit.card(this);accountsPrefs.addView(UiKit.text(this,if(ar)"الحسابات والخصوصية والأمان" else "Accounts, privacy & security",16f,Ds.ink(),true))
        val savedProfiles=accountsRepo.all()
        accountsPrefs.addView(UiKit.text(this,(if(ar)"الحسابات المحفوظة: " else "Saved accounts: ")+savedProfiles.size,13f,Ds.muted()))
        if(savedProfiles.isEmpty())accountsPrefs.addView(UiKit.text(this,if(ar)"لا توجد حسابات محفوظة." else "No saved accounts.",12f,Ds.muted()))
        savedProfiles.forEach{account->
            accountsPrefs.addView(UiKit.text(this,account.name+"  •  "+if(account.active){if(ar)"افتراضي" else "Default"}else{if(ar)"محفوظ" else "Saved"},14f,Ds.ink(),true))
            accountsPrefs.addView(UiKit.text(this,account.baseUrl,11f,Ds.muted()))
            if(!account.active)accountsPrefs.addView(UiKit.button(this,if(ar)"تعيين كحساب افتراضي" else "Set as default"){connect(account,true)})
        }
        accountsPrefs.addView(UiKit.text(this,if(ar)"رموز الدخول لا تظهر في الإعدادات؛ تُحفظ في المخزن المشفر باستخدام Android Keystore." else "Access tokens are never displayed here and are stored in the encrypted Android Keystore-backed vault.",12f,Ds.muted()))
        accountsPrefs.addView(UiKit.text(this,if(ar)"السلوك الحالي يدعم الاتصال وإضافة الحسابات وإزالتها؛ لا توجد شاشة تعديل مستقلة أو تسجيل خروج منفصل في هذا الإصدار." else "Current flows support connect, add and remove; this version has no separate edit screen or sign-out action.",12f,Ds.muted()))
        accountsPrefs.addView(UiKit.button(this,if(ar)"إدارة الحسابات وإضافة أو إزالة حساب" else "Manage accounts, add or remove an account"){section=Sections.SOURCES;renderSection()})
        addCard(p,accountsPrefs)
        val privacyPrefs=UiKit.card(this);privacyPrefs.addView(UiKit.text(this,if(ar)"الخصوصية وحماية البيانات" else "Privacy & data protection",16f,Ds.ink(),true))
        privacyPrefs.addView(UiKit.text(this,if(ar)"تُخزّن قاعدة بيانات التطبيق داخل مساحة التطبيق الخاصة. تُشفّر رموز الحسابات في Android Keystore، ولا تُعرض هنا." else "The app database stays in the app-private sandbox. Account tokens are encrypted with Android Keystore and are never shown here.",12f,Ds.muted()))
        privacyPrefs.addView(UiKit.text(this,if(ar)"السجلات تمر عبر تنقيح Authorization وToken وPassword وCookie والرموز الحساسة في عناوين الطلبات قبل حفظها." else "Logs redact Authorization, token, password, cookie and sensitive query parameters before persistence.",12f,Ds.muted()))
        privacyPrefs.addView(UiKit.text(this,if(ar)"قفل التطبيق غير مدعوم حالياً؛ لا يظهر خيار قفل غير فعّال." else "An app-lock feature is not currently supported, so no inactive lock control is shown.",12f,Ds.muted()))
        // Item 138 keys, each after its consumer: recent history
        // (ScanDatabase + clear button below), diagnostic logs (AppLog
        // write point), and confirm-before-delete
        // (DeleteConfirmationPolicy via deleteWithConfirmation).
        val privacySettings=settingsRepo.read()
        val recentToggle=CheckBox(this).apply{text=SettingsTexts.recentHistory(ar);isChecked=privacySettings.recentHistoryEnabled;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setRecentHistoryEnabled(checked)}}
        privacyPrefs.addView(recentToggle)
        privacyPrefs.addView(UiKit.text(this,SettingsTexts.recentHistoryDescription(ar),12f,Ds.muted()))
        privacyPrefs.addView(UiKit.button(this,if(ar)"مسح سجل آخر الملفات والمجلدات" else "Clear recent history"){confirmClearRecentHistory(ar)})
        val diagnosticToggle=CheckBox(this).apply{text=SettingsTexts.diagnosticLogs(ar);isChecked=privacySettings.diagnosticLoggingEnabled;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setDiagnosticLoggingEnabled(checked)}}
        privacyPrefs.addView(diagnosticToggle)
        privacyPrefs.addView(UiKit.text(this,SettingsTexts.diagnosticLogsDescription(ar),12f,Ds.muted()))
        val confirmDeleteToggle=CheckBox(this).apply{text=SettingsTexts.confirmBeforeDelete(ar);isChecked=privacySettings.confirmBeforeDelete;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{view,checked->
            if(checked)settingsRepo.setConfirmBeforeDelete(true)
            else{
                // One explicit warning before turning confirmation off.
                view.isChecked=true
                val warning=themedDialog(DialogThemes.builder(this@MainActivity).setTitle(SettingsTexts.confirmBeforeDelete(ar)).setMessage(SettingsTexts.confirmBeforeDeleteOffWarning(ar))
                    .setNegativeButton(Tr.text(this@MainActivity,"cancel"),null)
                    .setPositiveButton(if(ar)"إيقاف التأكيد" else "Turn off confirmation"){_,_->settingsRepo.setConfirmBeforeDelete(false);renderSection()})
                warning.show()
            }
        }}
        privacyPrefs.addView(confirmDeleteToggle)
        privacyPrefs.addView(UiKit.text(this,SettingsTexts.confirmBeforeDeleteDescription(ar),12f,Ds.muted()))
        privacyPrefs.addView(UiKit.button(this,if(ar)"مراجعة السجلات" else "Review logs"){section=Sections.LOGS;renderSection()})
        addCard(p,privacyPrefs)
        val storagePrefs=UiKit.card(this);storagePrefs.addView(UiKit.text(this,if(ar)"التخزين وذاكرة التخزين المؤقت" else "Storage & cache",16f,Ds.ink(),true))
        val localIndexed=db.count();val cloudIndexed=accountsRepo.all().sumOf{db.remoteCount(it.baseUrl)}
        val databaseFile=getDatabasePath("samavod.db")
        val localDataBytes=databaseFile.length()+java.io.File(databaseFile.path+"-wal").length()+java.io.File(databaseFile.path+"-shm").length()
        storagePrefs.addView(UiKit.text(this,(if(ar)"حجم قاعدة البيانات المحلية: " else "Local database size: ")+insights.readable(localDataBytes),12f,Ds.muted()))
        val indexSizeLabel=UiKit.text(this,if(ar)"حجم بيانات الفهرس التقريبي: جارٍ الحساب…" else "Estimated index metadata size: calculating…",12f,Ds.muted())
        storagePrefs.addView(indexSizeLabel)
        Thread{val indexBytes=try{db.estimatedIndexBytes()}catch(_:Exception){-1L};runOnUiThread{if(!isFinishing)indexSizeLabel.text=if(indexBytes>=0)(if(ar)"حجم بيانات الفهرس التقريبي: " else "Estimated index metadata size: ")+insights.readable(indexBytes) else if(ar)"تعذر حساب حجم الفهرس" else "Index size unavailable"}}.start()
        storagePrefs.addView(UiKit.text(this,(if(ar)"الفهرس المحلي: " else "Local index: ")+localIndexed,12f,Ds.muted()))
        storagePrefs.addView(UiKit.text(this,(if(ar)"فهارس الحسابات: " else "Account indexes: ")+cloudIndexed,12f,Ds.muted()))
        // Item 136: cache enable + lifetime keys (consumer: CacheManager
        // reads both settings on every read/write). Turning cache off does
        // not clear what is already cached; the clear button stays below.
        val cacheSettings=settingsRepo.read()
        val cacheToggle=CheckBox(this).apply{text=SettingsTexts.cacheEnabled(ar);isChecked=cacheSettings.cacheEnabled;setTextColor(Ds.ink());buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->settingsRepo.setCacheEnabled(checked)}}
        storagePrefs.addView(cacheToggle)
        storagePrefs.addView(UiKit.text(this,SettingsTexts.cacheEnabledDescription(ar),12f,Ds.muted()))
        storagePrefs.addView(UiKit.text(this,SettingsTexts.cacheLifetimeTitle(ar),13f,Ds.ink(),true))
        val cacheTtlRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        SettingsTexts.cacheLifetimeOptionsMinutes.forEach{minutes->cacheTtlRow.addView(UiKit.button(this,SettingsTexts.cacheLifetimeLabel(ar,minutes),SettingsPolicy.cacheTtlMinutes(cacheSettings.cacheTtlMinutes)==minutes){settingsRepo.setCacheTtlMinutes(minutes);renderSection()},LinearLayout.LayoutParams(0,-2,1f))}
        storagePrefs.addView(cacheTtlRow)
        storagePrefs.addView(UiKit.text(this,(if(ar)"حجم Cache التقريبي: " else "Approx. cache size: ")+insights.readable(cache.cacheSizeBytes()),13f,Ds.teal(),true))
        storagePrefs.addView(UiKit.text(this,if(ar)"مسح Cache يزيل بيانات التخزين المؤقت فقط، ولا يحذف الملفات أو الفهارس أو الحسابات أو النسخ الاحتياطية." else "Clearing cache removes cached responses only; files, indexes, accounts and backups are kept.",12f,Ds.muted()))
        val clearCacheButton=UiKit.button(this,if(ar)"مسح ذاكرة التخزين المؤقت" else "Clear cache"){
            val dialog=DialogThemes.builder(this)
                .setMessage(if(ar)"مسح بيانات Cache المؤقتة فقط؟" else "Clear cached responses only?")
                .setNegativeButton(Tr.text(this,"cancel"),null)
                .setPositiveButton(if(ar)"مسح" else "Clear"){_,_->
                    val cleared=cache.clear()
                    Toast.makeText(this,if(cleared)SettingsTexts.cacheCleared(ar) else SettingsTexts.cacheClearFailed(ar),if(cleared)Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                    renderSection()
                }
            themedDialog(dialog).show()
        }
        storagePrefs.addView(clearCacheButton)
        addCard(p,storagePrefs)
        val about=UiKit.card(this);about.addView(UiKit.text(this,Tr.text(this,"about"),16f,Ds.ink(),true))
        val packageInfo=packageManager.getPackageInfo(packageName,0)
        val versionCode=if(android.os.Build.VERSION.SDK_INT>=28)packageInfo.longVersionCode else packageInfo.versionCode.toLong()
        val appDisplayName=try{getString(com.samavod.vod.R.string.app_name)}catch(_:android.content.res.Resources.NotFoundException){"Samavod"}
        about.addView(UiKit.text(this,appDisplayName,15f,Ds.ink(),true))
        about.addView(UiKit.text(this,"Version ${packageInfo.versionName.orEmpty()}  •  Build $versionCode",13f,Ds.teal(),true))
        about.addView(UiKit.text(this,packageName,11f,Ds.muted()))
        about.addView(UiKit.text(this,if(ar)"الفحص يعمل على المجلدات التي تختارها فقط." else "Scanning runs only on folders you select.",13f,Ds.muted()))
        addCard(p,about);scroll(p)
    }
}
