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
    private data class AnalyticsSnapshot(
        val profiles:List<AccountProfile>,
        val files:Int,
        val folders:Int,
        val localFileCount:Int,
        val cloudEntryCount:Int,
        val totalBytes:Long,
        val duplicateCandidates:Int,
        val videoCount:Int,
        val audioCount:Int,
        val imageCount:Int,
        val documentCount:Int,
        val otherCount:Int,
        val accountFileCounts:List<Pair<AccountProfile,Int>>,
        val largestFiles:List<AnalyticsLargestFile>,
        val records:List<AnalyticsFileRecord>,
        val generatedAt:Long,
        val tasks:List<FileOperation>,
        val scanSummaries:List<Pair<String,String>>
    )
    private var logQuery="";private var logFilter="all"
    private var offlineIndexQuery="";private var helpQuery=""
    private var movieSearchQuery="";private var seriesSearchQuery=""
    private var movieSort=VodLibrarySort.NAME;private var seriesSort=VodLibrarySort.NAME
    private var transferDialog:AlertDialog?=null
    private val cloudIndexedSizes=java.util.concurrent.ConcurrentHashMap<String,Long>()
    private val cloudDuplicateSelected=linkedSetOf<String>()
    private val rulePreviewExecutionGate=RulePreviewExecutionGate()
    private var remoteSearchActive=false;private var remoteSearchText="";private var remoteSearchPage=1;private var localSearchResults:List<RemoteEntry>?=null;private var localSearchOffset=0;private var searchGeneration=0;private val remoteRequestEpoch=RemoteRequestEpoch();private var remoteListingCancellation:RequestCancellation?=null;private var remoteListingPage=1;private val remotePageLoadGate=RemotePageLoadGate()
    private lateinit var db:ScanDatabase;private lateinit var engine:ScanEngine;private lateinit var files:FileOps;private lateinit var cleanup:DuplicateCleanupEngine;private lateinit var insights:Insights;private lateinit var secure:SecureStore;private lateinit var accountsRepo:AccountRepository;private lateinit var cache:CacheManager;private lateinit var operationQueue:OperationQueue;private lateinit var fileClipboard:FileClipboard
    private var showFileSize=true;private var showFileModified=true
    private lateinit var root:LinearLayout;private lateinit var body:LinearLayout;private lateinit var footer:LinearLayout;private var api:OpenListApi?=null;private var repository:OpenListRepository?=null;private var connectionState=ConnectionState.OFFLINE;private var remoteListingAvailable=false;private var remoteStale=false;private var remoteTotal=0;private var directoryWritable=false;private var gridView=false;private var globalSearch=false;private var remoteQuery="";private var remoteSort="name";private var remoteSortDescending=false;private var remoteScanner:RemoteLibraryScanner?=null;private var remoteScanActive=false;@Volatile private var remoteScanCount=0;@Volatile private var remoteScanPath="/";private var remoteScanLastUiUpdate=0L;private var remoteScanOperationId=0L;private var remoteScanMode="FULL";private var remoteScanMonitor:Runnable?=null;private var transientScanItems:List<FileItem> = emptyList();private var remoteClipboard:List<RemoteEntry> = emptyList();private var clipboardAccount="";private var clipboardPath="/";private var clipboardMove=false;private var networkCallback:android.net.ConnectivityManager.NetworkCallback?=null;private val analyticsRequestGate=AnalyticsRequestGate();private var analyticsFilter=AnalyticsFilter();private var analyticsPeriodDays=0;private var searchHandler=android.os.Handler(android.os.Looper.getMainLooper());private var searchJob:Runnable?=null;private var section=Sections.HOME;private var query="";private var filter="all";private var scanUri:Uri?=null;private var scanning=false;private var scanPaused=false;private var scanCount=0;private var scanLastUiUpdate=0L;private var organizingMove=false;private var pendingRemote:RemoteEntry?=null;private var pendingBackup:ByteArray?=null;private var pendingBackupBaseline:String?=null;private var pendingExport:ByteArray?=null;private val selected=linkedSetOf<String>();private val remoteSelected=linkedSetOf<String>();private val dupeSelected=linkedSetOf<String>();private var remote= mutableListOf<RemoteEntry>();private var remoteError:String?=null;private var remotePath="/";private var activeUrl="";private var activeToken="";private var popup:PopupWindow?=null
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
    private fun render(){window.decorView.viewTreeObserver.addOnGlobalLayoutListener(object:android.view.ViewTreeObserver.OnGlobalLayoutListener{override fun onGlobalLayout(){val decor=window.decorView;decor.viewTreeObserver.removeOnGlobalLayoutListener(this);fun style(view:View){if(view is TextView){view.typeface=UiKit.font(this@MainActivity);val c=view.currentTextColor;val keep=c==android.graphics.Color.WHITE||c==0xFFFFFFFF.toInt()||c==Ds.BRAND||c==Ds.teal()||c==Ds.RED||c==Ds.GREEN||c==0xFFF1F5EE.toInt()||c==0xFF102A24.toInt(); if(!keep) view.setTextColor(Ds.ink())};if(view is ViewGroup)for(i in 0 until view.childCount)style(view.getChildAt(i))};style(decor)}});root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=if(LanguageManager.rtl(this@MainActivity))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR;setBackgroundColor(Ds.bg());ViewCompat.setOnApplyWindowInsetsListener(this){v,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets}};val bar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(6),dp(16),dp(6));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.bg())}};val menu=TextView(this).apply{text="≡";textSize=28f;gravity=Gravity.CENTER;setTextColor(Ds.ink());typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL);setOnClickListener{openDrawer()}};bar.addView(menu,LinearLayout.LayoutParams(dp(44),dp(48)));val titleBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};titleBox.addView(UiKit.text(this,"SAMAVOD",18f,Ds.ink(),true).apply{gravity=if(LanguageManager.rtl(this@MainActivity))Gravity.RIGHT else Gravity.LEFT});titleBox.addView(UiKit.text(this,if(LanguageManager.rtl(this))"لوحة التحكم" else "Dashboard",11f,Ds.muted()));bar.addView(titleBox,LinearLayout.LayoutParams(0,-2,1f));val status=UiKit.text(this,if(connectionState==ConnectionState.CONNECTED)"●" else "○",14f,if(connectionState==ConnectionState.CONNECTED)Ds.success() else Ds.BRAND,true).apply{gravity=Gravity.CENTER;setOnClickListener{section=Sections.SOURCES;renderSection()}};bar.addView(status,LinearLayout.LayoutParams(dp(28),dp(40)));val quick=TextView(this).apply{text="⚡";textSize=20f;gravity=Gravity.CENTER;setTextColor(Ds.BRAND);contentDescription=if(LanguageManager.rtl(this@MainActivity))"إجراءات سريعة" else "Quick actions";setOnClickListener{showQuickActions(this)}};bar.addView(quick,LinearLayout.LayoutParams(dp(40),dp(48)));val lang=TextView(this).apply{text=if(LanguageManager.rtl(this@MainActivity))"EN" else "ع";textSize=13f;gravity=Gravity.CENTER;setTextColor(Ds.teal());typeface=UiKit.font(this@MainActivity);setOnClickListener{LanguageManager.set(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"en" else "ar");recreate()}};bar.addView(lang,LinearLayout.LayoutParams(dp(40),dp(48)));root.addView(bar);body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=if(LanguageManager.rtl(this@MainActivity))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR};root.addView(body,LinearLayout.LayoutParams(-1,0,1f));footer=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;setPadding(dp(6),dp(2),dp(6),dp(2));setBackgroundColor(Ds.card())};root.addView(footer,LinearLayout.LayoutParams(-1,dp(62)));setContentView(root);renderSection()}
    private fun showQuickActions(anchor:View){val ar=LanguageManager.rtl(this);val menu=android.widget.PopupMenu(this,anchor);val labels=if(ar)listOf("مجلد جديد","رفع ملف","لصق العناصر","بحث","تحديث المجلد","إدارة الحسابات")else listOf("New folder","Upload file","Paste items","Search","Refresh folder","Manage accounts");labels.forEachIndexed{index,label->menu.menu.add(0,index+1,index,label)};menu.setOnMenuItemClickListener{item->when(item.itemId){1->{if(connectionState==ConnectionState.CONNECTED)createRemoteFolder()else{section=Sections.SOURCES;renderSection()}};2->{if(connectionState==ConnectionState.CONNECTED)startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),44)else{section=Sections.SOURCES;renderSection()}};3->if(fileClipboard.current()!=null)pasteClipboard()else Toast.makeText(this,if(ar)"الحافظة فارغة." else "Clipboard is empty.",Toast.LENGTH_SHORT).show();4->{section=Sections.SEARCH;renderSection()};5->{if(connectionState==ConnectionState.CONNECTED)loadRemote(activeUrl,activeToken,true)else Toast.makeText(this,if(ar)"اتصل بحساب أولاً." else "Connect an account first.",Toast.LENGTH_SHORT).show()};6->{section=Sections.SOURCES;renderSection()}};true};menu.show()}
    private fun applySystemBars(){WindowCompat.setDecorFitsSystemWindows(window,false);window.statusBarColor=android.graphics.Color.TRANSPARENT;window.navigationBarColor=android.graphics.Color.TRANSPARENT;WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=DialogThemes.lightSystemBars();WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightNavigationBars=DialogThemes.lightSystemBars()}
    private fun androidxIdAlertTitle()=resources.getIdentifier("alertTitle","id","android")
    private fun themedDialog(builder:AlertDialog.Builder):AlertDialog{val dialog=builder.create();dialog.setOnShowListener{dialog.window?.apply{setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Ds.card()));setLayout(minOf(resources.displayMetrics.widthPixels-dp(32),dp(560)),android.view.WindowManager.LayoutParams.WRAP_CONTENT)};val title=dialog.findViewById<TextView>(androidxIdAlertTitle());title?.apply{setTextColor(Ds.ink());typeface=UiKit.font(this@MainActivity)};val message=dialog.findViewById<TextView>(android.R.id.message);message?.apply{setTextColor(Ds.ink());typeface=UiKit.font(this@MainActivity)};listOf(AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL).forEach{which->dialog.getButton(which)?.apply{setTextColor(Ds.teal());typeface=UiKit.font(this@MainActivity)}}};return dialog}
    // Item 138: the one production consumer of DeleteConfirmationPolicy.
    // Ordinary deletions (remote/local files, saved rules/workflows/
    // commands) follow the confirm-before-delete setting; safety
    // reviews (duplicates, completed accounts, local index) keep their
    // own always-ask dialogs and never pass through here.
    private fun deleteWithConfirmation(kind:DeleteKind,message:String,doDelete:()->Unit){
        if(DeleteConfirmationPolicy.requiresConfirmation(SettingsRepository(this).confirmBeforeDelete(),kind)){
            themedDialog(DialogThemes.builder(this).setMessage(message).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"delete")){_,_->doDelete()}).show()
        }else doDelete()
    }
    // Item 138: clear-recent-history confirmation, shared by the Recent
    // screen and the privacy card. Bulk clearing always asks, whatever
    // the confirm-before-delete setting says.
    private fun confirmClearRecentHistory(ar:Boolean){
        themedDialog(DialogThemes.builder(this).setTitle(if(ar)"مسح السجل؟" else "Clear history?")
            .setMessage(if(ar)"سيتم مسح السجل فقط؛ لن تُحذف الملفات أو المفضلة." else "Only history will be cleared; files and favorites will remain.")
            .setNegativeButton(Tr.text(this,"cancel"),null)
            .setPositiveButton(if(ar)"مسح" else "Clear"){_,_->db.clearRecentHistory();Toast.makeText(this,if(ar)"تم مسح سجل آخر الملفات والمجلدات." else "Recent history cleared.",Toast.LENGTH_SHORT).show();renderSection()}).show()
    }
    private fun renderFooter(){
        footer.removeAllViews()
        val ar=LanguageManager.rtl(this)
        footer.layoutDirection=if(ar)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        footer.background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.card());setStroke(dp(1),Ds.cardOutline())}
        val tabs=listOf(
            Sections.HOME to if(ar)"الرئيسية" else "Home",
            Sections.FILE_MANAGER to if(ar)"الملفات" else "Files",
            Sections.DUPLICATES to if(ar)"المكررات" else "Duplicates",
            Sections.OPERATIONS to if(ar)"العمليات" else "Operations"
        )
        tabs.forEach{(s,label)->
            val chosen=section==s
            val count=when(s){Sections.DUPLICATES->db.remoteDuplicateCountAll()+db.localDuplicateCount();Sections.OPERATIONS->db.tasks().count{it.status in setOf("Running","Waiting","Paused")};else->0}
            val item=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(2),dp(6),dp(2),dp(4));setOnClickListener{section=s;renderSection()}}
            val icon=TextView(this).apply{text=s.icon;textSize=17f;gravity=Gravity.CENTER;setTextColor(if(chosen)Ds.teal() else Ds.muted())}
            val t=TextView(this).apply{text="$label${if(count>0)" • $count" else ""}";textSize=10f;gravity=Gravity.CENTER;setLineSpacing(0f,1f);setTextColor(if(chosen)Ds.teal() else Ds.muted());typeface=UiKit.font(this@MainActivity);maxLines=1}
            item.addView(icon);item.addView(t)
            if(chosen){val dot=View(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.teal());cornerRadius=dp(2).toFloat()}};item.addView(dot,LinearLayout.LayoutParams(dp(16),dp(3)).apply{topMargin=dp(2)})}
            footer.addView(item,LinearLayout.LayoutParams(0,-1,1f))
        }
        val more=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(2),dp(6),dp(2),dp(4));setOnClickListener{openDrawer()}}
        more.addView(TextView(this).apply{text="•••";textSize=16f;gravity=Gravity.CENTER;setTextColor(if(section !in tabs.map{it.first})Ds.teal() else Ds.muted())})
        more.addView(TextView(this).apply{text=if(ar)"المزيد" else "More";textSize=10f;gravity=Gravity.CENTER;setTextColor(if(section !in tabs.map{it.first})Ds.teal() else Ds.muted());typeface=UiKit.font(this@MainActivity)})
        footer.addView(more,LinearLayout.LayoutParams(0,-1,1f))
    }
    private fun addMoreHubProductionSection(panel:View){
        val scroll=panel as? ScrollView?:return
        val content=scroll.getChildAt(0) as? LinearLayout?:return
        val hub=MoreHubProductionRenderer.render(this,MoreHubProductionRoutes.available(),LanguageManager.rtl(this)){target->popup?.dismiss();section=target;renderSection()}
        content.addView(hub)
    }
    private fun openDrawer(){val panel=SideDrawer(this,section,{target->when(target){Sections.HOME->0;Sections.FILE_MANAGER->if(activeUrl.isBlank())0 else db.remoteCount(activeUrl);Sections.OPERATIONS->db.tasks().count{it.status in setOf("Waiting","Running","Paused")};Sections.FAVORITES->db.favorites().size;Sections.RECENT->db.recentFiles().size;else->0}},{popup?.dismiss()}){s->popup?.dismiss();section=s;renderSection()}.view();addMoreHubProductionSection(panel);val animateDrawer=UiKit.shouldAnimate();panel.alpha=if(animateDrawer)0f else 1f;popup=PopupWindow(panel,(resources.displayMetrics.widthPixels*0.84f).toInt(),-1,true).apply{elevation=22f;setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Ds.card()));showAtLocation(root,if(LanguageManager.rtl(this@MainActivity))Gravity.RIGHT or Gravity.TOP else Gravity.LEFT or Gravity.TOP,0,0);if(animateDrawer)panel.animate().alpha(1f).setDuration(170).start()}}
    private fun renderSection(){body.removeAllViews();renderFooter();when(SectionScreens.screenOf(section)){Screens.HOME->home();Screens.FILE_MANAGER->fileManager();Screens.SEARCH->searchScreen();Screens.OPERATIONS->operations();Screens.DUPLICATES->duplicates();Screens.COMPARE->compareAccounts();Screens.AUTOMATION->automationRules();Screens.SERIES->seriesScreen();Screens.MOVIES->moviesScreen();Screens.ANALYTICS->analyticsScreen();Screens.FAVORITES->favoritesScreen();Screens.RECENT->recentScreen();Screens.LIBRARY->library();Screens.SCAN->scanCenter();Screens.OFFLINE_INDEX->offlineIndex();Screens.SOURCES->sources();Screens.LOGS->logs();Screens.SETTINGS->settings();Screens.HELP->helpCenter()}}
    private fun scroll(content:View){val direction=if(LanguageManager.rtl(this))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR;val s=ScrollView(this).apply{isFillViewport=true;layoutDirection=direction};s.addView(content);content.layoutDirection=direction;s.layoutDirection=direction;body.addView(s,LinearLayout.LayoutParams(-1,0,1f))}
    private fun page(title:String,subtitle:String?=null):LinearLayout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(18),dp(20),dp(28));addView(UiKit.text(this@MainActivity,title,26f,Ds.ink(),true));if(subtitle!=null){addView(UiKit.text(this@MainActivity,subtitle,14f,Ds.muted()));addView(View(this@MainActivity),LinearLayout.LayoutParams(1,dp(8)))};addView(View(this@MainActivity).apply{setBackgroundColor(Ds.BRAND)},LinearLayout.LayoutParams(dp(38),dp(3)).apply{bottomMargin=dp(18)})}
    private fun space(parent:LinearLayout,h:Int=12){parent.addView(View(this),LinearLayout.LayoutParams(dp(1),dp(h)))}
    private fun addCard(parent:LinearLayout,card:View){parent.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(14)})}
    private fun home(){
        val ar=LanguageManager.rtl(this)
        val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(24))}
        val accounts=accountsRepo.all()
        val filesCount=db.count()+db.remoteFileCount()
        val folderCount=db.remoteFolderCount()
        val activeOps=db.tasks().count{it.status in setOf("Running","Waiting","Paused")}
        val duplicateCount=db.remoteDuplicateCountAll()+db.localDuplicateCount()
        val recentFiles=db.recentFiles().take(5)
        val connectionStatus=DashboardConnectionPresentation.resolve(connectionState,remoteError)
        val connected=connectionStatus==DashboardConnectionStatus.CONNECTED

        // Dashboard hero
        val hero=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(18),dp(20),dp(18));background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(0xFF164C3A.toInt(),0xFF0F2E27.toInt(),Ds.BG)).apply{cornerRadius=dp(24).toFloat();setStroke(dp(1),0x33235246)}}
        val brandRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        val brand=UiKit.text(this,"SAMAVOD",24f,0xFFFFFFFF.toInt(),true)
        brandRow.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
        val statusText=when(connectionStatus){
            DashboardConnectionStatus.CONNECTED->if(ar)"●  متصل" else "●  CONNECTED"
            DashboardConnectionStatus.CONNECTING->if(ar)"◌  جارٍ الاتصال" else "◌  CONNECTING"
            DashboardConnectionStatus.OFFLINE->if(ar)"○  غير متصل" else "○  OFFLINE"
            DashboardConnectionStatus.SESSION_EXPIRED->if(ar)"!  انتهت الجلسة" else "!  SESSION EXPIRED"
            DashboardConnectionStatus.ERROR->if(ar)"!  تعذر الاتصال" else "!  CONNECTION ERROR"
        }
        val statusColor=if(connectionStatus==DashboardConnectionStatus.CONNECTED)0xFF8DE0B2.toInt() else 0xFFFFD18A.toInt()
        val status=UiKit.text(this,statusText,10f,statusColor,true).apply{setPadding(dp(8),dp(7),dp(8),dp(7));background=android.graphics.drawable.GradientDrawable().apply{setColor(0x33FFFFFF.toInt());cornerRadius=dp(30).toFloat()}}
        brandRow.addView(status)
        val refreshButton=UiKit.button(this,if(ar)"تحديث ↻" else "Refresh ↻"){
            if(connectionState!=ConnectionState.CONNECTING){
                val profile=accounts.firstOrNull{it.baseUrl==activeUrl}?:accounts.firstOrNull{it.active}
                if(profile!=null){connect(profile,true);renderSection()}else renderSection()
            }
        }.apply{minHeight=dp(36);textSize=10f*UiKit.textScale;setPadding(dp(7),dp(4),dp(7),dp(4));isEnabled=connectionState!=ConnectionState.CONNECTING;alpha=if(isEnabled)1f else 0.55f}
        brandRow.addView(refreshButton)
        hero.addView(brandRow)
        space(hero,8)
        hero.addView(UiKit.text(this,if(ar)"لوحة تحكم مكتبتك الرقمية" else "Your digital library dashboard",15f,0xFFE0E8E5.toInt()))
        space(hero,12)
        val lastScan=if(activeUrl.isNotBlank())db.lastScan(activeUrl) else null
        val scanSummary=DashboardScanSummary.parse(lastScan)
        val scanStamp=scanSummary?.startedAt
        val scanLabel=if(scanStamp!=null)java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(scanStamp)) else if(ar)"لم يُفحص بعد" else "Not scanned yet"
        val activeAccount=accounts.firstOrNull{it.baseUrl==activeUrl}?:accounts.firstOrNull{it.active}
        val statusCard=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(10),dp(12),dp(10));background=android.graphics.drawable.GradientDrawable().apply{setColor(0x1AFFFFFF);cornerRadius=dp(14).toFloat();setStroke(dp(1),0x33FFFFFF)}}
        statusCard.addView(UiKit.text(this,if(ar)"الحسابات المحفوظة: ${accounts.size}  •  آخر فحص: $scanLabel" else "Saved accounts: ${accounts.size}  •  Last scan: $scanLabel",12f,0xFFE6EFEC.toInt(),true))
        val activeAccountLabel=activeAccount?.let{"${it.name} • ${it.tier}"}?:if(ar)"لا يوجد حساب نشط" else "No active account"
        statusCard.addView(UiKit.text(this,if(ar)"الحساب النشط: $activeAccountLabel" else "Active account: $activeAccountLabel",11f,0xFFE6EFEC.toInt()))
        statusCard.addView(UiKit.text(this,if(ar)"حالة الفهرس: ${if(scanStamp!=null) "محفوظ محلياً" else "بانتظار أول فحص"}  •  الفهرس وصفي فقط" else "Index: ${if(scanStamp!=null) "Saved locally" else "Waiting for first scan"}  •  Metadata only",11f,0xFFB8CBC3.toInt()))
        statusCard.setOnClickListener{section=Sections.SOURCES;renderSection()}
        hero.addView(statusCard)
        space(hero,12)
        val heroActions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        heroActions.addView(UiKit.button(this,if(ar)"بدء فحص سريع" else "Quick scan",true){if(connectionState==ConnectionState.CONNECTED)showRemoteScanModes() else {section=Sections.SOURCES;renderSection()}}.apply{layoutParams=LinearLayout.LayoutParams(0,dp(46),1f).apply{marginEnd=dp(8)}})
        heroActions.addView(UiKit.button(this,if(ar)"فتح الملفات" else "Open files"){section=if(connectionState==ConnectionState.CONNECTED)Sections.FILE_MANAGER else Sections.SOURCES;renderSection()}.apply{layoutParams=LinearLayout.LayoutParams(0,dp(46),1f)})
        hero.addView(heroActions)
        p.addView(hero,LinearLayout.LayoutParams(-1,-2))

        space(p,18)
        p.addView(UiKit.text(this,if(ar)"نظرة عامة" else "OVERVIEW",12f,Ds.muted(),true))
        space(p,8)
        val storageBytes=db.totalRemoteSizeAll()+db.items().sumOf{it.size}
        val metrics=listOf(
            Triple(if(ar)"الحسابات المحفوظة" else "Saved accounts",accounts.size.toString(),Sections.SOURCES),
            Triple(if(ar)"الملفات المفهرسة" else "Indexed files",filesCount.toString(),Sections.FILE_MANAGER),
            Triple(if(ar)"المجلدات السحابية المفهرسة" else "Indexed cloud folders",folderCount.toString(),Sections.FILE_MANAGER),
            Triple(if(ar)"حجم الملفات المفهرسة" else "Indexed file size",insights.readable(storageBytes),Sections.ANALYTICS),
            Triple(if(ar)"مجموعات المكررات" else "Duplicate groups",duplicateCount.toString(),Sections.DUPLICATES),
            Triple(if(ar)"العمليات الجارية" else "Active operations",activeOps.toString(),Sections.OPERATIONS))
        metrics.chunked(3).forEachIndexed{ri,items->
            val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            items.forEachIndexed{ci,(label,value,target)->
                val tile=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(12),dp(10),dp(12));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.card());cornerRadius=dp(17).toFloat()};elevation=dp(1).toFloat();addView(UiKit.text(this@MainActivity,label,11f,Ds.muted(),true));space(this,5);addView(UiKit.text(this@MainActivity,value,if(value.length>9)17f else 24f,if(value!="0"&&value!="0 B")Ds.teal() else Ds.ink(),true));setOnClickListener{section=target;renderSection()}}
                row.addView(tile,LinearLayout.LayoutParams(0,dp(91),1f).apply{if(ci>0)marginStart=dp(7)})
            }
            if(items.size<3)row.addView(View(this),LinearLayout.LayoutParams(0,dp(91),1f).apply{marginStart=dp(7)})
            p.addView(row,LinearLayout.LayoutParams(-1,dp(91)).apply{if(ri>0)topMargin=dp(7)})
        }

        space(p,20)
        val quickTitle=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        quickTitle.addView(UiKit.text(this,if(ar)"اختصارات" else "QUICK ACTIONS",12f,Ds.muted(),true),LinearLayout.LayoutParams(0,-2,1f))
        quickTitle.addView(UiKit.text(this,if(ar)"وصول سريع" else "Shortcuts",11f,Ds.teal()))
        p.addView(quickTitle);space(p,9)
        val quick=listOf(
            Triple(if(ar)"استعراض الملفات" else "Browse files","▤",Sections.FILE_MANAGER),
            Triple(if(ar)"فحص المكتبة" else "Scan library","⌕",Sections.SCAN),
            Triple(if(ar)"مقارنة الحسابات" else "Compare accounts","⇄",Sections.COMPARE),
            Triple(if(ar)"التكرارات" else "Duplicates","⧉",Sections.DUPLICATES),
            Triple(if(ar)"النسخ الاحتياطي" else "Backup","↥",Sections.SCAN),
            Triple(if(ar)"العمليات" else "Operations","⇄",Sections.OPERATIONS))
        quick.chunked(2).forEach{pair->
            val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            pair.forEachIndexed{idx,(label,icon,target)->
                val button=UiKit.button(this,"$icon   $label"){section=target;renderSection()}.apply{textSize=13f*UiKit.textScale;maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END;minHeight=dp(58);gravity=Gravity.CENTER_VERTICAL;setPadding(dp(14),dp(10),dp(14),dp(10))}
                row.addView(button,LinearLayout.LayoutParams(0,dp(58),1f).apply{if(idx>0)marginStart=dp(8)})
            }
            p.addView(row,LinearLayout.LayoutParams(-1,dp(58)).apply{topMargin=dp(7)})
        }

        space(p,20)
        p.addView(UiKit.text(this,if(ar)"مركز العمليات" else "OPERATIONS CENTER",12f,Ds.muted(),true));space(p,8)
        val latest=db.tasks().take(3)
        val activityCard=UiKit.card(this).apply{setPadding(dp(14),dp(8),dp(14),dp(8))}
        if(latest.isEmpty()){
            activityCard.addView(UiKit.text(this,if(ar)"لا توجد عمليات حديثة" else "No recent operations",14f,Ds.ink(),true))
            space(activityCard,4)
            activityCard.addView(UiKit.text(this,if(ar)"ستظهر عمليات النقل والفحص هنا عند بدء استخدامها." else "Transfers and scans will appear here when started.",12f,Ds.muted()))
        }else latest.forEachIndexed{index,task->
            val line=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,dp(8),0,dp(8))}
            val titleRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
            titleRow.addView(UiKit.text(this@MainActivity,task.type,14f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
            titleRow.addView(UiKit.text(this@MainActivity,task.status,11f,if(task.status=="Running")Ds.teal() else Ds.muted(),true));line.addView(titleRow)
            space(line,4);line.addView(UiKit.text(this@MainActivity,"${task.completed}/${task.total}  ·  ${task.target}",11f,Ds.muted()).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END})
            activityCard.addView(line)
            if(index<latest.lastIndex)activityCard.addView(View(this@MainActivity).apply{setBackgroundColor(0x22333333.toInt())},LinearLayout.LayoutParams(-1,dp(1)))
        }
        activityCard.setOnClickListener{section=Sections.OPERATIONS;renderSection()};p.addView(activityCard)
        space(p,6)
        p.addView(UiKit.button(this,if(ar)"عرض سجل العمليات بالكامل  →" else "View full operations log  →"){section=Sections.OPERATIONS;renderSection()})

        val activeDownloads=DashboardDownloadPresentation.active(db.tasks())
        if(activeDownloads.isNotEmpty()){
            space(p,18)
            p.addView(UiKit.text(this,if(ar)"تقدم التنزيلات" else "DOWNLOAD PROGRESS",12f,Ds.muted(),true))
            space(p,8)
            val downloadsCard=UiKit.card(this).apply{setPadding(dp(14),dp(10),dp(14),dp(10))}
            activeDownloads.forEachIndexed{index,task->
                val statusLabel=when(task.status){
                    "Running"->if(ar)"جارٍ التنزيل" else "Downloading"
                    "Waiting"->if(ar)"بانتظار التنزيل" else "Waiting to download"
                    "Paused"->if(ar)"التنزيل متوقف مؤقتاً" else "Download paused"
                    else->task.status
                }
                val heading=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
                heading.addView(UiKit.text(this@MainActivity,task.source.substringAfterLast('/').ifBlank{task.source},13f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
                heading.addView(UiKit.text(this@MainActivity,statusLabel,11f,if(task.status=="Running")Ds.teal() else Ds.muted(),true))
                downloadsCard.addView(heading)
                downloadsCard.addView(UiKit.text(this@MainActivity,"${task.completed}/${task.total} ${if(ar)"عنصر" else "items"}",11f,Ds.muted()).apply{setPadding(0,dp(4),0,dp(3))})
                if(task.status=="Running"){
                    val progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
                        isIndeterminate=true
                        indeterminateTintList=android.content.res.ColorStateList.valueOf(Ds.teal())
                    }
                    downloadsCard.addView(progress,LinearLayout.LayoutParams(-1,dp(6)).apply{topMargin=dp(2);bottomMargin=dp(4)})
                }
                if(index<activeDownloads.lastIndex)downloadsCard.addView(View(this).apply{setBackgroundColor(Ds.cardOutline())},LinearLayout.LayoutParams(-1,dp(1)).apply{topMargin=dp(8);bottomMargin=dp(8)})
            }
            downloadsCard.setOnClickListener{section=Sections.OPERATIONS;renderSection()}
            p.addView(downloadsCard)
        }

        space(p,18)
        p.addView(UiKit.text(this,if(ar)"التنبيهات المهمة" else "IMPORTANT ALERTS",12f,Ds.muted(),true));space(p,8)
        val alerts=mutableListOf<Pair<String,()->Unit>>()
        when(connectionStatus){
            DashboardConnectionStatus.CONNECTED -> Unit
            DashboardConnectionStatus.CONNECTING -> alerts += (if(ar)"جارٍ تحديث الاتصال بـ OpenList…" else "Connecting to OpenList…") to {section=Sections.SOURCES;renderSection()}
            DashboardConnectionStatus.OFFLINE -> alerts += (if(ar)"غير متصل بـ OpenList — تعرض اللوحة البيانات المحفوظة المتاحة." else "Offline from OpenList — the dashboard shows available saved data.") to {section=Sections.SOURCES;renderSection()}
            DashboardConnectionStatus.SESSION_EXPIRED -> alerts += (if(ar)"انتهت جلسة OpenList — افتح الحسابات وأعد تسجيل الدخول." else "OpenList session expired — open Accounts and sign in again.") to {section=Sections.SOURCES;renderSection()}
            DashboardConnectionStatus.ERROR -> alerts += (if(ar)"تعذر الاتصال بـ OpenList — تحقق من الشبكة والخادم." else "Could not connect to OpenList — check the network and server.") to {section=Sections.SOURCES;renderSection()}
        }
        if(connectionStatus in setOf(DashboardConnectionStatus.OFFLINE,DashboardConnectionStatus.ERROR,DashboardConnectionStatus.SESSION_EXPIRED)&&(filesCount>0||recentFiles.isNotEmpty()))
            alerts += (if(ar)"بيانات جزئية: هذه النتائج من الفهرس المحلي المحفوظ وقد لا تعكس آخر تغييرات الخادم." else "Partial data: these results come from the saved local index and may not include the latest server changes.") to {section=Sections.OFFLINE_INDEX;renderSection()}
        val oldIndex=scanStamp==null || (System.currentTimeMillis()-scanStamp) > 7L*24*60*60*1000
        if(oldIndex) alerts += (if(ar)"الفهرس قديم أو غير مكتمل — شغّل فحصاً لتحديث البيانات الوصفية." else "Index is old or missing — run a scan to refresh metadata.") to {section=Sections.SCAN;renderSection()}
        val failedOps=db.tasks().count{it.status=="Failed"}
        if(failedOps>0) alerts += (if(ar)"يوجد $failedOps عمليات فاشلة — راجعها وأعد المحاولة." else "$failedOps failed operations — review and retry.") to {section=Sections.OPERATIONS;renderSection()}
        val dupCount=duplicateCount
        if(dupCount>0) alerts += (if(ar)"تم رصد $dupCount مجموعة مكررة — راجعها بأمان قبل أي حذف." else "$dupCount duplicate groups detected — review safely before deleting.") to {section=Sections.DUPLICATES;renderSection()}
        val backupRow=db.lastBackup()
        if(backupRow==null) alerts += (if(ar)"لا توجد نسخة احتياطية بعد — أنشئ نسخة لحماية الفهرس." else "No backup yet — create one to protect the index.") to {section=Sections.SCAN;renderSection()}
        val alertsCard=UiKit.card(this).apply{setPadding(dp(14),dp(8),dp(14),dp(8))}
        if(alerts.isEmpty()) alertsCard.addView(UiKit.text(this,if(ar)"لا توجد تنبيهات حالياً." else "No alerts right now.",14f,Ds.success(),true))
        else alerts.take(5).forEachIndexed{index,(msg,action)->
            val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(8),0,dp(8));isClickable=true;setOnClickListener{action()}}
            row.addView(UiKit.text(this,"●",12f,if(index==0&&(!connected||failedOps>0))Ds.RED else Ds.BRAND,true),LinearLayout.LayoutParams(dp(18),-2))
            row.addView(UiKit.text(this,msg,13f,Ds.ink()).apply{maxLines=3},LinearLayout.LayoutParams(0,-2,1f))
            alertsCard.addView(row)
            if(index<alerts.take(5).lastIndex) alertsCard.addView(View(this).apply{setBackgroundColor(Ds.cardOutline())},LinearLayout.LayoutParams(-1,dp(1)))
        }
        p.addView(alertsCard)
        space(p,18)
        p.addView(UiKit.text(this,if(ar)"الملفات الأخيرة" else "RECENT FILES",12f,Ds.muted(),true))
        space(p,8)
        if(recentFiles.isEmpty()){
            p.addView(UiKit.text(this,if(ar)"لا توجد ملفات مفتوحة مؤخراً." else "No recently opened files.",13f,Ds.muted()))
        }else recentFiles.forEach{(account,path,opened)->
            val profile=accounts.firstOrNull{it.baseUrl==account}
            val accountName=profile?.name?:account
            val openedAt=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(opened))
            p.addView(UiKit.button(this,"▣  ${path.substringAfterLast('/')}\n$accountName  •  $openedAt"){
                if(profile!=null)openRecentFile(profile,path)else{section=Sections.SOURCES;renderSection()}
            })
        }
        space(p,18)
        val videos=(if(activeUrl.isNotBlank())db.recentRemoteVideos(activeUrl)else emptyList())+db.recentVideos(12).map{FileItem(it.name,it.uri,false,it.size,it.modified.toString())}
        val head=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        head.addView(UiKit.text(this,if(ar)"فيديوهات حديثة" else "RECENT VIDEOS",20f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
        head.addView(UiKit.text(this,"${videos.size}",13f,Ds.teal(),true));p.addView(head)
        space(p,12)
        if(videos.isNotEmpty()){
            val rail=android.widget.HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false}
            val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            val colors=intArrayOf(0xFF41335F.toInt(),0xFF24505A.toInt(),0xFF674044.toInt(),0xFF394568.toInt())
            videos.take(12).forEachIndexed{index,item->
                val poster=FrameLayout(this).apply{background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(colors[index%colors.size],0xFF173A2B.toInt())).apply{cornerRadius=dp(18).toFloat()};clipToOutline=true;setOnClickListener{val local=db.items().firstOrNull{it.uri==item.path};if(local!=null)playItem(local)else playRemote(RemoteEntry(item.name,item.path,false,item.size,item.modified))}}
                poster.addView(UiKit.text(this,"▶",30f,0xFFFFFFFF.toInt(),true).apply{gravity=Gravity.CENTER},FrameLayout.LayoutParams(-1,-1))
                val label=UiKit.text(this,item.name,13f,0xFFFFFFFF.toInt(),true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END;setPadding(dp(12),dp(8),dp(12),dp(10));background=android.graphics.drawable.GradientDrawable().apply{setColor(0xCC101522.toInt());cornerRadius=dp(10).toFloat()}}
                poster.addView(label,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
                row.addView(poster,LinearLayout.LayoutParams(dp(156),dp(204)).apply{marginEnd=dp(12)})
            };rail.addView(row);p.addView(rail,LinearLayout.LayoutParams(-1,dp(210)))
        }else{
            val empty=UiKit.card(this).apply{setPadding(dp(18),dp(18),dp(18),dp(18));addView(UiKit.text(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"مكتبتك جاهزة لتبدأ" else "Your screen is ready for a library",17f,Ds.ink(),true));addView(UiKit.text(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"أضف خادم OpenList أو افحص مجلدًا على جهازك." else "Connect an OpenList server or scan a folder on this device.",14f,Ds.muted()));space(this,12);addView(UiKit.row(this@MainActivity,UiKit.button(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"إضافة مصدر" else "Add source",true){section=Sections.SOURCES;renderSection()},UiKit.button(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"فحص الجهاز" else "Scan device"){section=Sections.SCAN;renderSection()}))}
            p.addView(empty,LinearLayout.LayoutParams(-1,-2))
        }
        space(p,24)
        p.addView(UiKit.text(this,if(LanguageManager.rtl(this))"مكتبتك" else "Your library",20f,Ds.ink(),true))
        space(p,8)
        p.addView(UiKit.button(this,"▣   ${if(LanguageManager.rtl(this))"كل الفيديوهات والملفات" else "All videos and files"}"){section=Sections.LIBRARY;renderSection()})
        scroll(p)
    }
    private fun keepWholeChipsVisible(rail:android.widget.HorizontalScrollView,content:LinearLayout){
        fun update(){if(rail.width<=0)return;val left=rail.scrollX+rail.paddingLeft;val right=rail.scrollX+rail.width-rail.paddingRight;for(i in 0 until content.childCount){val child=content.getChildAt(i);child.visibility=if(child.left>=left&&child.right<=right)View.VISIBLE else View.INVISIBLE}}
        rail.setOnScrollChangeListener{_,_,_,_,_->update()};rail.post{update()}
    }
    private fun dp(value:Int)=(value*resources.displayMetrics.density).toInt()
    private fun playItem(item:MediaItem){try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(item.uri),item.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){Toast.makeText(this,if(LanguageManager.rtl(this))"لا يوجد مشغل مناسب لهذا الملف" else "No compatible player found",Toast.LENGTH_LONG).show()}}
    private fun fileManager(){
        val p=page(if(LanguageManager.rtl(this))"مدير الملفات" else "File manager",if(connectionState==ConnectionState.CONNECTED)connectionLabel() else connectionLabel())
        if(connectionState!=ConnectionState.CONNECTED&&!remoteListingAvailable){addCard(p,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,remoteError?:if(LanguageManager.rtl(this@MainActivity))"اتصل بحساب OpenList لعرض التخزين السحابي." else "Connect an OpenList account to browse cloud storage.",14f,Ds.muted()));addView(UiKit.button(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"إدارة الحسابات / اتصال" else "Accounts / Connect",true){section=Sections.SOURCES;renderSection()})});scroll(p);return};if(remoteStale)addCard(p,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"غير متصل • تعرض نسخة محفوظة. اضغط تحديث للمحاولة مجددًا." else "Offline • showing a saved listing. Refresh to try again.",13f,Ds.BRAND,true));addView(UiKit.button(this@MainActivity,if(LanguageManager.rtl(this@MainActivity))"تحديث الآن" else "Refresh now"){loadRemote(activeUrl,activeToken,true)})})
        val ar=LanguageManager.rtl(this)
        val crumbBar=android.widget.HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;clipToPadding=false;setPadding(dp(2),0,dp(8),0);layoutDirection=if(ar)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR}
        val crumbs=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        val parts=remotePath.trim('/').split('/').filter{it.isNotBlank()};val paths=mutableListOf("/");var current="";parts.forEach{part->current+="/$part";paths+=current}
        paths.forEachIndexed{index,path->val label=if(index==0)"☁ OpenList" else parts[index-1];val chip=UiKit.button(this,label,index==paths.lastIndex){remotePath=path;remoteSelected.clear();loadRemote(activeUrl,activeToken)}.apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;maxWidth=dp(148);minHeight=dp(42);setPadding(dp(10),dp(4),dp(10),dp(4));textSize=13f*UiKit.textScale};crumbs.addView(chip,LinearLayout.LayoutParams(-2,dp(44)));if(index<paths.lastIndex)crumbs.addView(UiKit.text(this,"‹",16f,Ds.muted()).apply{gravity=Gravity.CENTER},LinearLayout.LayoutParams(dp(24),dp(44)))}
        crumbBar.addView(crumbs);p.addView(crumbBar,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(6)});keepWholeChipsVisible(crumbBar,crumbs)
        val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        val profiles=accountsRepo.all();if(profiles.size>1){val currentAccount=profiles.firstOrNull{it.baseUrl==activeUrl};val accountButton=UiKit.button(this,"⇄  ${if(ar)"الحساب" else "Account"}: ${currentAccount?.name?:activeUrl} · ${currentAccount?.tier.orEmpty()}"){themedDialog(DialogThemes.builder(this).setTitle(if(ar)"اختر الحساب" else "Select account").setItems(profiles.map{"${it.name}  ·  ${it.tier}"}.toTypedArray()){_,which->connect(profiles[which],false)}).show()}.apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;textSize=12f*UiKit.textScale;minHeight=dp(46);setPadding(dp(8),dp(4),dp(8),dp(4))};controls.addView(accountButton,LinearLayout.LayoutParams(0,dp(46),1.8f).apply{marginEnd=dp(5)})}
        val options=UiKit.button(this,if(ar)"خيارات ⋮" else "Options ⋮",true){};options.setOnClickListener{showBrowserOptions(options)};options.apply{textSize=13f*UiKit.textScale;minHeight=dp(46);setPadding(dp(8),dp(4),dp(8),dp(4))};controls.addView(options,LinearLayout.LayoutParams(0,dp(46),1.2f).apply{marginEnd=dp(5)})
        controls.addView(UiKit.button(this,if(gridView)"☷" else "▦",false){gridView=!gridView;SettingsRepository(this).setGridView(gridView);renderSection()}.apply{minHeight=dp(46);setPadding(dp(6),dp(4),dp(6),dp(4))},LinearLayout.LayoutParams(dp(48),dp(46)))
        p.addView(controls,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
        val find=EditText(this).apply{hint=if(ar){if(globalSearch)"بحث شامل في الحساب" else "ابحث في هذا المجلد"}else{if(globalSearch)"Search account" else "Search this folder"};setSingleLine();textSize=15f;UiKit.styleInput(this);setText(remoteQuery);addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){remoteQuery=s?.toString().orEmpty();debounceSearch()};override fun afterTextChanged(s:android.text.Editable?){}})}
        val searchRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        searchRow.addView(find,LinearLayout.LayoutParams(0,dp(48),1f).apply{marginEnd=dp(6)})
        searchRow.addView(UiKit.button(this,if(ar)if(globalSearch)"الحساب" else "المجلد" else if(globalSearch)"Account" else "Folder"){globalSearch=!globalSearch;remoteQuery="";renderSection()}.apply{textSize=12f*UiKit.textScale;minHeight=dp(46);setPadding(dp(10),dp(4),dp(10),dp(4))},LinearLayout.LayoutParams(-2,dp(46)))
        p.addView(searchRow,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
        val filterRail=android.widget.HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;clipToPadding=false;setPadding(dp(2),0,dp(8),0);layoutDirection=if(ar)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR}
        val filters=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
        listOf("type:video","extension:mp4","size:>1GB","date:${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}","folder:Movies").forEach{token->filters.addView(UiKit.button(this,token){remoteQuery=token;performRemoteSearch(token);renderSection()}.apply{minHeight=dp(38);textSize=12f*UiKit.textScale;setPadding(dp(11),dp(4),dp(11),dp(4));maxLines=1},LinearLayout.LayoutParams(-2,dp(42)).apply{marginEnd=dp(6)})}
        filterRail.addView(filters);p.addView(filterRail,LinearLayout.LayoutParams(-1,dp(44)).apply{bottomMargin=dp(5)});keepWholeChipsVisible(filterRail,filters)
        val info=UiKit.text(this,if(ar)"${remote.size} من $remoteTotal عنصر  •  ${if(directoryWritable)"قابل للكتابة" else "للقراءة فقط"}" else "${remote.size} of $remoteTotal items  •  ${if(directoryWritable)"Writable" else "Read only"}",12f,Ds.muted()).apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END}
        p.addView(info,LinearLayout.LayoutParams(-1,dp(30)))
        val directoryStatus=RemoteDirectoryPresentation.from(remote.size,remoteTotal,UiKit.pageSize)
        if(directoryStatus.isLarge)addCard(p,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,directoryStatus.message(ar),12f,Ds.BRAND,true))})
        if(remoteSelected.isNotEmpty())remoteSelectionBar(p)
        if(remoteClipboard.isNotEmpty()){
            val clipLabel=if(ar)"${remoteClipboard.size} عناصر جاهزة للصق${if(clipboardMove)" (قص)" else " (نسخ)"}" else "${remoteClipboard.size} items ready to paste${if(clipboardMove)" (cut)" else " (copied)"}"
            val clip=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(10),dp(5),dp(10),dp(5));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.subtle());cornerRadius=dp(14).toFloat()}}
            clip.addView(UiKit.text(this,clipLabel,12f,Ds.teal(),true),LinearLayout.LayoutParams(0,-2,1f))
            clip.addView(UiKit.button(this,if(ar)"إلغاء" else "Clear",false){fileClipboard.clear();syncClipboard();renderSection()}.apply{minHeight=dp(38);textSize=12f},LinearLayout.LayoutParams(-2,dp(40)))
            clip.addView(UiKit.button(this,if(ar)"لصق" else "Paste",true){pasteClipboard()}.apply{minHeight=dp(38);textSize=12f},LinearLayout.LayoutParams(-2,dp(40)))
            p.addView(clip,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)})
        }
        val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="remote_items"}
        if(gridView){var row:LinearLayout?=null;remote.forEachIndexed{index,item->if(index%2==0){row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};list.addView(row)};row?.addView(remoteCard(item),LinearLayout.LayoutParams(0,dp(112),1f).apply{marginEnd=dp(7);bottomMargin=dp(7)})}}else remote.forEach{list.addView(remoteCard(it),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})}
        if(remote.isEmpty()&&connectionState==ConnectionState.CONNECTED)list.addView(UiKit.text(this,if(LanguageManager.rtl(this))"هذا المجلد فارغ." else "This folder is empty.",15f,Ds.muted()))
        p.addView(list)
        if(remoteError!=null&&connectionState==ConnectionState.CONNECTED)addCard(p,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,remoteError!!,12f,Ds.BRAND,true))})
        if(remoteTotal>remote.size&&!remotePageLoadGate.isPaginationBlocked())p.addView(UiKit.button(this,if(LanguageManager.rtl(this))"تحميل المزيد" else "Load more"){loadNextPage()})
        scroll(p)
    }
    private fun remoteCard(item:RemoteEntry):View{val c=UiKit.card(this).apply{setPadding(dp(12),dp(9),dp(12),dp(9))};val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};if(remoteSelected.isNotEmpty()||item.path in remoteSelected){row.addView(CheckBox(this).apply{buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);isChecked=item.path in remoteSelected;setOnCheckedChangeListener{_,checked->if(checked)remoteSelected.add(item.path)else remoteSelected.remove(item.path);renderSection()}})};row.addView(UiKit.text(this,remoteIcon(item),20f*UiKit.iconScale,if(item.isDir)Ds.teal() else Ds.BRAND,true),LinearLayout.LayoutParams(dp(34),dp(40)));val detail=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};detail.addView(UiKit.text(this@MainActivity,item.name,14f,Ds.ink(),true).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END});val metadata=mutableListOf<String>();if(item.isDir){metadata+=if(LanguageManager.rtl(this@MainActivity))"مجلد" else "Folder"}else{if(showFileSize)metadata+=insights.readable(item.size);if(showFileModified&&item.modified.isNotBlank())metadata+=item.modified};if(metadata.isNotEmpty())detail.addView(UiKit.text(this@MainActivity,metadata.joinToString("  •  "),11f,Ds.muted()).apply{maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END});row.addView(detail,LinearLayout.LayoutParams(0,-2,1f));val dots=UiKit.button(this,"⋮",false){remoteItemMenu(item)}.apply{minHeight=dp(38);minWidth=dp(38);setPadding(dp(5),dp(2),dp(5),dp(2));textSize=18f};row.addView(dots,LinearLayout.LayoutParams(dp(40),dp(42)));c.addView(row);c.setOnClickListener{if(remoteSelected.isNotEmpty()){if(!remoteSelected.add(item.path))remoteSelected.remove(item.path);renderSection()}else if(item.isDir){remotePath=item.path;remoteSelected.clear();remoteQuery="";loadRemote(activeUrl,activeToken)}else{playRemote(item)}};c.setOnLongClickListener{remoteSelected.add(item.path);renderSection();true};return c}
    private fun showBrowserOptions(anchor:View){val ar=LanguageManager.rtl(this);val actions=listOf(
        (if(ar)"المجلد الرئيسي" else "Home folder") to {remotePath="/";remoteSelected.clear();loadRemote(activeUrl,activeToken)},
        (if(ar)"رجوع للمجلد السابق" else "Parent folder") to {if(remotePath!="/"){remotePath=remotePath.substringBeforeLast('/',"").ifBlank{"/"};remoteSelected.clear();loadRemote(activeUrl,activeToken)}},
        (if(ar)"تحديث القائمة" else "Refresh listing") to {loadRemote(activeUrl,activeToken,true)},
        (if(ar)"إنشاء مجلد" else "Create folder") to {createRemoteFolder()},
        (if(ar)"رفع ملف" else "Upload file") to {startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),44)},
        (if(ar)"ترتيب الملفات" else "Sort files") to {sortRemoteDialog()},
        (if(ar)"فحص المكتبة" else "Scan library") to {showRemoteScanModes()},
        (if(ar)"التكرارات" else "Duplicates") to {section=Sections.DUPLICATES;renderSection()},
        (if(ar)"اقتراح التصنيف" else "Suggest classification") to {showClassificationPreview()},
        (if(ar)"لصق العناصر" else "Paste items") to {pasteClipboard()})
        val menu=android.widget.PopupMenu(this,anchor);actions.take(5).forEachIndexed{index,pair->menu.menu.add(0,index+1,index,pair.first)};menu.menu.add(0,100,100,if(ar)"المزيد" else "More")
        menu.setOnMenuItemClickListener{item->if(item.itemId==100){val more=android.widget.PopupMenu(this,anchor);actions.drop(5).forEachIndexed{index,pair->more.menu.add(1,index+1,index,pair.first)};more.setOnMenuItemClickListener{chosen->actions.drop(5).getOrNull(chosen.itemId-1)?.second?.invoke();true};more.show()}else actions.getOrNull(item.itemId-1)?.second?.invoke();true};menu.show()
    }
    private fun remoteIcon(item:RemoteEntry):String{if(item.isDir)return "📁";return when(item.name.substringAfterLast('.',"").lowercase()){"mkv","mp4","avi","mov","wmv","flv","webm","m4v","ts"->"🎬";"srt","ass","ssa","vtt","sub"->"CC";"mp3","aac","flac","wav","m4a"->"♫";"jpg","jpeg","png","webp","gif"->"▧";"zip","rar","7z","tar","gz"->"▤";"pdf"->"PDF";else->"📄"}}
    private fun sortRemoteDialog(){val choices=arrayOf(if(LanguageManager.rtl(this))"الاسم" else "Name",if(LanguageManager.rtl(this))"التاريخ" else "Date",if(LanguageManager.rtl(this))"الحجم" else "Size",if(LanguageManager.rtl(this))"النوع" else "Type",if(LanguageManager.rtl(this))"عكس الترتيب" else "Toggle direction");DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"ترتيب الملفات" else "Sort files").setItems(choices){_,which->if(which==4){remoteSortDescending=!remoteSortDescending;SettingsRepository(this).setSortDescending(remoteSortDescending)}else{remoteSort=arrayOf("name","date","size","type")[which];SettingsRepository(this).setSortOrder(remoteSort)};sortRemote();renderSection()}.show()}
    private fun sortRemote(){
        // Item 135: foldersFirst setting now reaches the live sorter
        // instead of the sorter's always-true default.
        remote=RemoteEntrySorter.sort(remote,remoteSort,remoteSortDescending,SettingsRepository(this).read().foldersFirst).toMutableList()
    }
    private fun showClassificationPreview(){val ar=LanguageManager.rtl(this);val videos=remote.filter{!it.isDir&&mimeFor(it.name).startsWith("video/")};val subtitles=remote.filter{!it.isDir&&it.name.substringAfterLast('.',"").lowercase() in setOf("srt","ass","ssa","vtt","sub")};val series=videos.filter{Regex("(?i)(s\\d{1,2}\\s*e\\d{1,3}|episode\\s*\\d+|bölüm\\s*\\d+)").containsMatchIn(it.name)};val movies=videos.filterNot{it in series};val report=buildString{append(if(ar)"فيديو: ${videos.size}\nمرشحات المسلسلات: ${series.size}\nمرشحات الأفلام: ${movies.size}\nالترجمات: ${subtitles.size}" else "Videos: ${videos.size}\nSeries candidates: ${series.size}\nMovie candidates: ${movies.size}\nSubtitles: ${subtitles.size}");append(if(ar)"\n\nاقتراحات فقط؛ لن يتم نقل أو حذف أي ملف." else "\n\nSuggestions only. No files will be moved or deleted.");if(series.isNotEmpty())append("\n\nSeries\n").append(series.take(12).joinToString("\n"){it.name});if(movies.isNotEmpty())append("\n\nMovies\n").append(movies.take(12).joinToString("\n"){it.name})};DialogThemes.builder(this).setTitle(if(ar)"معاينة التصنيف" else "Classification preview").setMessage(report).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"تحديد مرشحات المسلسلات" else "Select series candidates"){_,_->remoteSelected.clear();series.forEach{remoteSelected.add(it.path)};renderSection()}.setNeutralButton(if(ar)"تحديد الفيديوهات" else "Select videos"){_,_->remoteSelected.clear();videos.forEach{remoteSelected.add(it.path)};renderSection()}.show()}
    private fun remoteSelectionBar(parent:LinearLayout){val bar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(7),dp(5),dp(7),dp(5));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.subtle());cornerRadius=dp(18).toFloat()}};bar.addView(UiKit.text(this,"☑ ${remoteSelected.size}",13f,Ds.teal(),true),LinearLayout.LayoutParams(0,dp(42),.85f).apply{gravity=Gravity.CENTER_VERTICAL});bar.addView(UiKit.button(this,if(LanguageManager.rtl(this))"الكل" else "All"){remote.forEach{remoteSelected.add(it.path)};renderSection()},LinearLayout.LayoutParams(0,dp(42),1f));bar.addView(UiKit.button(this,if(LanguageManager.rtl(this))"نسخ" else "Copy"){saveSelectionToClipboard(false)},LinearLayout.LayoutParams(0,dp(42),1f));bar.addView(UiKit.button(this,if(LanguageManager.rtl(this))"نقل" else "Move"){transferDialog(true)},LinearLayout.LayoutParams(0,dp(42),1f));val more=UiKit.button(this,"⋮",false){};more.minWidth=dp(38);more.setOnClickListener{val ar=LanguageManager.rtl(this);val opts=if(ar)arrayOf("قص","لصق","تحديد حسب…","إعادة تسمية","معلومات","تصدير","حذف","إلغاء التحديد")else arrayOf("Cut","Paste","Select by…","Rename","Details","Export","Delete","Clear selection");android.widget.PopupMenu(this,more).apply{opts.forEachIndexed{i,label->menu.add(0,i+1,i,label)};setOnMenuItemClickListener{item->when(item.itemId){1->saveSelectionToClipboard(true);2->pasteClipboard();3->selectRemoteByDialog();4->if(remoteSelected.size==1)renameRemoteSelected()else bulkRenameRemote();5->remote.firstOrNull{it.path in remoteSelected}?.let(::remoteDetails);6->exportSelectedRemote();7->deleteRemoteSelected();8->{remoteSelected.clear();renderSection()}};true};show()}};bar.addView(more,LinearLayout.LayoutParams(dp(42),dp(42)));parent.addView(bar,LinearLayout.LayoutParams(-1,dp(54)).apply{bottomMargin=dp(6)})}
    private fun modifiedMillis(value:String):Long?{value.toLongOrNull()?.let{return it};return runCatching{java.time.Instant.parse(value).toEpochMilli()}.getOrNull()?:runCatching{java.time.OffsetDateTime.parse(value).toInstant().toEpochMilli()}.getOrNull()?:runCatching{java.time.LocalDate.parse(value.take(10)).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()}.getOrNull()}
    private fun selectRemoteByDialog(){
        val ar=LanguageManager.rtl(this);val options=if(ar)arrayOf("كل ملفات الفيديو","الترجمات","أكبر من 1 GB","معدلة خلال 7 أيام","عكس التحديد","حسب امتداد مخصص")else arrayOf("Video files","Subtitles","Larger than 1 GB","Modified in 7 days","Invert selection","Specific extension")
        DialogThemes.builder(this).setTitle(if(ar)"تحديد عناصر" else "Select items").setItems(options){_,which->
            if(which==5){val input=EditText(this).apply{hint=if(ar)"مثال: mp4" else "Example: mp4";setSingleLine();UiKit.styleInput(this)};DialogThemes.builder(this).setTitle(if(ar)"تحديد حسب الامتداد" else "Select by extension").setView(input).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->val ext=input.text.toString().trim().removePrefix(".").lowercase(Locale.ROOT);if(ext.isBlank()){input.error=if(ar)"أدخل امتدادًا" else "Enter an extension";return@setPositiveButton};remote.filter{!it.isDir&&it.name.substringAfterLast('.',"").equals(ext,true)}.forEach{remoteSelected.add(it.path)};renderSection()}.show();return@setItems}
            val now=System.currentTimeMillis();val seven=7L*24*60*60*1000;val matching=remote.filter{item->when(which){0->!item.isDir&&mimeFor(item.name).startsWith("video/");1->!item.isDir&&item.name.substringAfterLast('.',"").lowercase() in setOf("srt","ass","ssa","vtt","sub");2->!item.isDir&&item.size>1024L*1024*1024;3->!item.isDir&&modifiedMillis(item.modified)?.let{now-it in 0..seven}==true;else->false}}
            if(which==4)remote.forEach{if(!remoteSelected.add(it.path))remoteSelected.remove(it.path)}else matching.forEach{remoteSelected.add(it.path)};renderSection()
        }.show()
    }
    private fun playRemote(item:RemoteEntry){val account=activeUrl;val extension=item.name.substringAfterLast('.',"").lowercase();val localPreview=(extension in setOf("jpg","jpeg","png","webp","gif")&&item.size in 1..(20L*1024*1024))||(extension in setOf("txt","json")&&item.size in 0..(1024L*1024));if(localPreview){SafDownload.downloadBlockMessage(this)?.let{Toast.makeText(this,it,Toast.LENGTH_LONG).show();return}};if(extension in setOf("jpg","jpeg","png","webp","gif")&&item.size in 1..(20L*1024*1024)){Thread{var temp:java.io.File?=null;try{temp=java.io.File.createTempFile("samavod_preview_",".$extension",cacheDir);java.io.FileOutputStream(temp).use{api?.download(item.path,it)?:throw IllegalStateException("Not connected")};val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeFile(temp.absolutePath,bounds);var sample=1;while(bounds.outWidth/sample>2048||bounds.outHeight/sample>2048)sample*=2;val bitmap=android.graphics.BitmapFactory.decodeFile(temp.absolutePath,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample})?:throw IllegalStateException("Image preview is unavailable");db.addRecentFile(account,item.path,item.name,mimeFor(item.name));runOnUiThread{val view=ImageView(this).apply{setImageBitmap(bitmap);adjustViewBounds=true;scaleType=ImageView.ScaleType.FIT_CENTER;setPadding(dp(8),dp(8),dp(8),dp(8))};val dialog=DialogThemes.builder(this).setTitle(item.name).setView(view).setPositiveButton(Tr.text(this,"done"),null).create();dialog.setOnDismissListener{bitmap.recycle();temp?.delete()};dialog.show()}}catch(e:Exception){temp?.delete();showError(e)}}.start();return};if(extension in setOf("txt","json")&&item.size in 0..(1024L*1024)){Thread{try{val output=java.io.ByteArrayOutputStream();val bounded=object:java.io.OutputStream(){var count=0;override fun write(value:Int){if(count>=1024*1024)throw IllegalStateException("Preview exceeds 1 MB");output.write(value);count++};override fun write(bytes:ByteArray,offset:Int,length:Int){if(count+length>1024*1024)throw IllegalStateException("Preview exceeds 1 MB");output.write(bytes,offset,length);count+=length}};api?.download(item.path,bounded)?:throw IllegalStateException("Not connected");var text=output.toString(Charsets.UTF_8.name());if(extension=="json")text=try{org.json.JSONObject(text).toString(2)}catch(_:Exception){try{org.json.JSONArray(text).toString(2)}catch(_:Exception){text}};val contents=text;db.addRecentFile(account,item.path,item.name,mimeFor(item.name));runOnUiThread{val body=TextView(this).apply{text=contents;setTextIsSelectable(true);textSize=13f;setTextColor(Ds.ink());setPadding(dp(18),dp(12),dp(18),dp(12));typeface=if(extension=="json")android.graphics.Typeface.MONOSPACE else UiKit.font(this@MainActivity)};DialogThemes.builder(this).setTitle(item.name).setView(ScrollView(this).apply{addView(body)}).setPositiveButton(if(LanguageManager.rtl(this))"نسخ النص" else "Copy text"){_,_->copyText(contents)}.setNegativeButton(Tr.text(this,"done"),null).show()}}catch(e:Exception){showError(e)}}.start();return};Thread{try{val link=item.url.ifBlank{api?.resolveDownload(item.path)?:throw IllegalStateException("Not connected")};db.addRecentFile(account,item.path,item.name,mimeFor(item.name));runOnUiThread{try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(link),mimeFor(item.name)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){copyText(link);Toast.makeText(this,if(LanguageManager.rtl(this))"نسخنا الرابط؛ لا يوجد مشغل متاح." else "Link copied; no player is available.",Toast.LENGTH_LONG).show()}}}catch(e:Exception){showError(e)}}.start()}
    private fun mimeFor(name:String)=when(name.substringAfterLast('.',"").lowercase()){"mkv","mp4","avi","mov","wmv","flv","webm","m4v","ts"->"video/*";"mp3","aac","flac","wav","m4a"->"audio/*";"srt","ass","ssa","vtt"->"text/plain";"jpg","jpeg","png","webp","gif"->"image/*";"pdf"->"application/pdf";else->"*/*"}
    private fun debounceSearch(){
        searchJob?.let{searchHandler.removeCallbacks(it)}
        val value=remoteQuery.trim()
        remoteRequestEpoch.invalidate()
        remoteListingCancellation?.cancel()
        remoteListingCancellation=null
        remotePageLoadGate.startNewRequest()
        if(value.isEmpty()){
            remoteSearchActive=false
            remoteSearchText=""
            localSearchResults=null
            loadRemote(activeUrl,activeToken)
            return
        }
        searchJob=Runnable{performRemoteSearch(value)}
        searchHandler.postDelayed(searchJob!!,450)
    }
    private fun parseSearchPage(raw:String,spec:RemoteSearchSpec,fallbackParent:String):Pair<List<RemoteEntry>,Int>{val data=org.json.JSONObject(raw).optJSONObject("data")?:throw IllegalStateException("Invalid search response");val arr=data.optJSONArray("content");val found=mutableListOf<RemoteEntry>();if(arr!=null)for(i in 0 until arr.length()){val f=arr.optJSONObject(i)?:continue;val name=f.optString("name");val parent=f.optString("parent",fallbackParent);val path=if(name.startsWith('/'))name else parent.trimEnd('/')+"/"+name;val item=RemoteEntry(name.substringAfterLast('/'),path,f.optBoolean("is_dir"),f.optLong("size"),f.optString("modified"),f.optString("raw_url"),f.optInt("type"),f.optJSONObject("hash_info")?.toString());if(spec.matches(item))found+=item};return found to data.optInt("total",arr?.length()?:found.size)}
    private fun performRemoteSearch(query:String){
        val repo=repository?:return
        val generation=remoteRequestEpoch.begin()
        remoteListingCancellation?.cancel()
        remoteListingCancellation=null
        remotePageLoadGate.startNewRequest()
        val spec=RemoteSearchSpec.parse(query)
        remoteSearchText=spec.terms.ifBlank{query}
        remoteSearchPage=1
        localSearchOffset=0
        val structured=spec.terms.isBlank()&&(spec.extension!=null||spec.sizeBytes!=null||spec.type!=null||spec.folder!=null||spec.year!=null)
        if(structured){
            remoteSearchActive=false
            localSearchResults=null
            connectionState=ConnectionState.CONNECTING
            val cancellation=RequestCancellation()
            remoteListingCancellation=cancellation
            renderSection()
            Thread{
                try{
                    val source=if(globalSearch){
                        db.remoteInventory(activeUrl).map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,hash=it.hash)}
                    }else{
                        val all=mutableListOf<RemoteEntry>()
                        var page=1
                        var total:Int
                        do{
                            val result=repo.list(remotePath,page,UiKit.pageSize,false,cancellation)
                            val listing=when(result){
                                is ApiResult.Success->result.value
                                is ApiResult.Failure->throw IllegalStateException(result.message)
                                else->throw IllegalStateException("Directory search did not finish")
                            }
                            total=listing.total
                            all+=listing.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)}
                            page++
                        }while((page-1)*UiKit.pageSize<total&&all.size<10000)
                        all
                    }
                    val matched=source.filter(spec::matches)
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        localSearchResults=matched
                        remote=RemotePagination.page(matched,0,UiKit.pageSize).toMutableList()
                        localSearchOffset=remote.size
                        remoteTotal=matched.size
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        connectionState=ConnectionState.CONNECTED
                        if(!globalSearch&&source.size>=10000)remoteError=if(LanguageManager.rtl(this))"اكتمل البحث ضمن أول 10,000 عنصر؛ استخدم مجلدًا أضيق." else "Search covered the first 10,000 items; narrow the folder for a complete scan."
                        renderSection()
                    }
                }catch(error:Exception){
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        val presentation=RemoteListingFailurePresentationMapper.resolve(error,LanguageManager.rtl(this))
                        connectionState=presentation.state
                        remoteError=presentation.message
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        renderSection()
                    }
                }
            }.start()
            return
        }
        localSearchResults=null
        remoteSearchActive=true
        connectionState=ConnectionState.CONNECTING
        val cancellation=RequestCancellation()
        remoteListingCancellation=cancellation
        Thread{
            when(val result=repo.search(if(globalSearch)"/" else remotePath,remoteSearchText,1,UiKit.pageSize,cancellation=cancellation)){
                is ApiResult.Success->try{
                    val parsed=parseSearchPage(result.value,spec,if(globalSearch)"/" else remotePath)
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        remote=parsed.first.toMutableList()
                        remoteTotal=parsed.second
                        remoteSearchPage=1
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        connectionState=ConnectionState.CONNECTED
                        renderSection()
                    }
                }catch(error:Exception){
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        showError(error)
                    }
                }
                is ApiResult.Failure->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    connectionState=ConnectionState.ERROR
                    remoteError=result.message
                    renderSection()
                }
                ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                    if(remoteRequestEpoch.isCurrent(generation)){
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                    }
                }
            }
        }.start()
    }
    private fun loadNextPage(){
        if(!remotePageLoadGate.tryBeginPage())return
        localSearchResults?.let{all->
            if(localSearchOffset>=all.size){
                remotePageLoadGate.complete()
                return
            }
            val next=RemotePagination.page(all,localSearchOffset,UiKit.pageSize)
            remote=RemotePagination.appendDistinct(remote,next)
            localSearchOffset+=next.size
            remotePageLoadGate.complete()
            renderSection()
            return
        }
        val repo=repository?:run{
            remotePageLoadGate.complete()
            return
        }
        val generation=remoteRequestEpoch.begin()
        if(remoteSearchActive){
            val page=remoteSearchPage+1
            val spec=RemoteSearchSpec.parse(remoteQuery)
            val cancellation=RequestCancellation()
            remoteListingCancellation?.cancel()
            remoteListingCancellation=cancellation
            Thread{
                when(val result=repo.search(if(globalSearch)"/" else remotePath,remoteSearchText,page,UiKit.pageSize,cancellation=cancellation)){
                    is ApiResult.Success->try{
                        val parsed=parseSearchPage(result.value,spec,if(globalSearch)"/" else remotePath)
                        runOnUiThread{
                            if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                            val before=remote.size
                            remote=RemotePagination.appendDistinct(remote,parsed.first)
                            remoteTotal=maxOf(remoteTotal,parsed.second)
                            remoteSearchPage=page
                            remoteListingCancellation=null
                            if(remote.size==before){
                                remotePageLoadGate.blockPagination()
                                remoteError=if(LanguageManager.rtl(this))"توقّف التحميل: الصفحة التالية لم تضف عناصر جديدة." else "Loading stopped: the next page added no new items."
                            }else remotePageLoadGate.complete()
                            renderSection()
                        }
                    }catch(error:Exception){
                        runOnUiThread{
                            if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                            remoteListingCancellation=null
                            remotePageLoadGate.complete()
                            showError(error)
                        }
                    }
                    is ApiResult.Failure->runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        remoteError=result.message
                        renderSection()
                    }
                    ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                        if(remoteRequestEpoch.isCurrent(generation)){
                            remoteListingCancellation=null
                            remotePageLoadGate.complete()
                        }
                    }
                }
            }.start()
            return
        }
        val page=remoteListingPage+1
        val cancellation=RequestCancellation()
        remoteListingCancellation?.cancel()
        remoteListingCancellation=cancellation
        Thread{
            when(val result=repo.list(remotePath,page,UiKit.pageSize,true,cancellation)){
                is ApiResult.Success->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    val before=remote.size
                    remote=RemotePagination.appendDistinct(remote,result.value.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)})
                    remoteListingPage=page
                    remoteListingCancellation=null
                    remoteTotal=maxOf(remoteTotal,result.value.total)
                    if(remote.size==before){
                        remotePageLoadGate.blockPagination()
                        remoteError=if(LanguageManager.rtl(this))"توقّف التحميل: الصفحة التالية لم تضف عناصر جديدة." else "Loading stopped: the next page added no new items."
                    }else remotePageLoadGate.complete()
                    renderSection()
                }
                is ApiResult.Failure->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    val failure=result.cause?:IllegalStateException(result.message)
                    val presentation=RemoteListingFailurePresentationMapper.resolve(failure,LanguageManager.rtl(this))
                    connectionState=presentation.state
                    remoteError=presentation.message
                    renderSection()
                }
                ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                    if(remoteRequestEpoch.isCurrent(generation)){
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                    }
                }
            }
        }.start()
    }
    private fun loadRemote(url:String,token:String,refresh:Boolean=false){
        remoteRequestEpoch.invalidate()
        remoteListingCancellation?.cancel()
        remoteListingCancellation=null
        remotePageLoadGate.startNewRequest()
        remoteSearchActive=false
        remoteSearchText=""
        localSearchResults=null
        localSearchOffset=0
        remoteListingPage=1
        if(url!=activeUrl||repository==null){
            remotePageLoadGate.complete()
            remoteError=if(LanguageManager.rtl(this))"اتصل بحساب أولاً." else "Connect an account first."
            renderSection()
            return
        }
        val preserveCurrentListing=refresh&&remoteListingAvailable
        if(!preserveCurrentListing)remoteListingAvailable=false
        remoteStale=false
        remoteError=null
        if(!preserveCurrentListing){
            remote.clear()
            remoteTotal=0
        }
        connectionState=ConnectionState.CONNECTING
        renderSection()
        val requestedPath=remotePath
        val repo=repository!!
        val generation=remoteRequestEpoch.begin()
        val cancellation=RequestCancellation()
        remoteListingCancellation=cancellation
        Thread{
            when(val result=repo.list(requestedPath,1,UiKit.pageSize,refresh,cancellation)){
                is ApiResult.Success->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remote=result.value.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)}.toMutableList()
                    remoteTotal=result.value.total
                    directoryWritable=result.value.writable
                    sortRemote()
                    remoteListingPage=1
                    remoteListingAvailable=true
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    remoteStale=result.value.fromStaleCache
                    connectionState=if(remoteStale)ConnectionState.OFFLINE else ConnectionState.CONNECTED
                    remoteError=if(remoteStale)if(LanguageManager.rtl(this))"تعرض نسخة محفوظة من هذا المجلد." else "Showing a saved copy of this folder." else null
                    db.addRecent(activeUrl,requestedPath)
                    renderSection()
                }
                is ApiResult.Failure->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    val failure=result.cause?:IllegalStateException(result.message)
                    val presentation=RemoteListingFailurePresentationMapper.resolve(failure,LanguageManager.rtl(this))
                    connectionState=presentation.state
                    remoteError=if(preserveCurrentListing){
                        if(LanguageManager.rtl(this))"تعذر تحديث القائمة؛ ما زالت القائمة السابقة معروضة. ${presentation.message}" else "Refresh failed; the previous listing remains visible. ${presentation.message}"
                    }else presentation.message
                    remoteStale=preserveCurrentListing
                    AppLog.error("listDirectory",failure)
                    renderSection()
                }
                ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                    if(remoteRequestEpoch.isCurrent(generation)){
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                    }
                }
            }
        }.start()
    }
    private fun showError(error:Throwable){
        AppLog.error("remote operation",error)
        val arabic=LanguageManager.rtl(this)
        val message=AppErrorMapper.userMessage(AppErrorMapper.classify(error),arabic)
        runOnUiThread{
            DialogThemes.builder(this)
                .setTitle(if(arabic)"تعذر تنفيذ العملية" else "Operation failed")
                .setMessage(message)
                .setPositiveButton(Tr.text(this,"done"),null)
                .setNeutralButton(Tr.text(this,"copy")){_,_->copyText(AppLog.redact(error.message?:""))}
                .show()
        }
    }
    private fun copyText(text:String){(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(ClipData.newPlainText("Samavod",text))}
    private fun remoteItemMenu(item:RemoteEntry){val ar=LanguageManager.rtl(this);val names=if(ar)listOf("فتح المجلد","نسخ","قص","لصق هنا","نقل إلى حساب…","تنزيل","تشغيل / فتح","نسخ المسار","إضافة للمفضلة","التفاصيل","مشاركة الرابط")else listOf("Open folder","Copy","Cut","Paste here","Move to account…","Download","Play / Open","Copy path","Add favorite","Details","Share link");val available=names.filterIndexed{i,_->when(i){0->item.isDir;1,2,4,6,10->!item.isDir||i==1||i==2||i==4;3->remoteClipboard.isNotEmpty();else->true}};val dialog=DialogThemes.builder(this).setTitle(item.name).setItems(available.toTypedArray()){_,which->when(available[which]){names[0]->{remotePath=item.path;remoteSelected.clear();loadRemote(activeUrl,activeToken)};names[1]->{remoteSelected.clear();remoteSelected.add(item.path);saveSelectionToClipboard(false)};names[2]->{remoteSelected.clear();remoteSelected.add(item.path);saveSelectionToClipboard(true)};names[3]->{remotePath=if(item.isDir)item.path else item.path.substringBeforeLast('/',"/").ifBlank{"/"};pasteClipboard()};names[4]->{remoteSelected.clear();remoteSelected.add(item.path);transferDialog(true)};names[5]->{pendingRemote=item;startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mimeFor(item.name)).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,item.name),45)};names[6]->playRemote(item);names[7]->copyText(item.path);names[8]->{db.favorite(activeUrl,item.path,item.name,if(item.isDir)"folder" else "file");Toast.makeText(this,if(ar)"أضيفت للمفضلة" else "Added to favorites",Toast.LENGTH_SHORT).show()};names[9]->remoteDetails(item);names[10]->resolveLink(item){link->startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,link),if(ar)"مشاركة الرابط" else "Share link"))}}}.create();dialog.setOnShowListener{dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Ds.card()));dialog.listView?.apply{setBackgroundColor(Ds.card());for(i in 0 until childCount)(getChildAt(i) as? TextView)?.apply{setTextColor(Ds.ink());typeface=UiKit.font(this@MainActivity)}}};dialog.show()}
    private fun uploadRemote(uri:Uri){val meta=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME,android.provider.OpenableColumns.SIZE),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) to if(c.isNull(1))-1L else c.getLong(1)else null}?:return;val name=meta.first?:"Upload";val size=meta.second;if(size<0){Toast.makeText(this,if(LanguageManager.rtl(this))"تعذر معرفة حجم الملف، لم يبدأ الرفع." else "File size is unavailable; upload was not started.",Toast.LENGTH_LONG).show();return};Thread{var page=1;var exists=false;while(page<=20){when(val r=repository?.list(remotePath,page,100,true)){is ApiResult.Success->{exists=exists||r.value.items.any{it.name.equals(name,true)};if(page*100>=r.value.total)break;page++};is ApiResult.Failure->{showError(IllegalStateException(r.message));return@Thread};else->return@Thread}};runOnUiThread{if(exists){DialogThemes.builder(this).setMessage(if(LanguageManager.rtl(this))"يوجد عنصر بهذا الاسم؛ لن نستبدله." else "An item with this name exists. It will not be overwritten.").setPositiveButton(Tr.text(this,"done"),null).show();return@runOnUiThread};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تأكيد الرفع" else "Confirm upload").setMessage("$name • ${insights.readable(size)}\n→ $remotePath").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(LanguageManager.rtl(this))"رفع" else "Upload"){_,_->val target=remotePath.trimEnd('/')+"/"+name;try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};val payload=org.json.JSONObject().put("kind","upload").put("account",activeUrl).put("uri",uri.toString()).put("path",target).put("size",size).put("mime",contentResolver.getType(uri)?:"application/octet-stream").put("safeRetryAfterProgress",true).toString();operationQueue.enqueue("Upload",uri.toString(),target,1,true,payload,accountUrls=setOf(activeUrl)){ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();val input=contentResolver.openInputStream(uri)?:throw IllegalStateException("Cannot read selected file");api?.upload(target,input,size,contentResolver.getType(uri)?:"application/octet-stream",cancellation)?:throw IllegalStateException("Not connected");ctx.progress(1)};renderSection()}.show()}}.start()}
    private fun exportSelectedRemote(){
        val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;val ar=LanguageManager.rtl(this);val formats=if(ar)arrayOf("JSON","CSV","TXT")else arrayOf("JSON","CSV","TXT")
        DialogThemes.builder(this).setTitle(if(ar)"تصدير المحدد" else "Export selected items").setItems(formats){_,index->val ext=formats[index].lowercase(Locale.ROOT);val text=when(ext){"json"->org.json.JSONArray().apply{items.forEach{put(org.json.JSONObject().put("name",it.name).put("path",it.path).put("directory",it.isDir).put("size",it.size).put("modified",it.modified).put("type",it.type).put("hash",it.hash?:""))}}.toString(2);"csv"->buildString{append("name,path,directory,size,modified,type,hash\n");items.forEach{item->append(listOf(item.name,item.path,item.isDir.toString(),item.size.toString(),item.modified,item.type.toString(),item.hash.orEmpty()).joinToString(","){value->"\"${value.replace("\"","\"\"")}\""});append('\n')}};else->items.joinToString("\n"){ "${it.path}\t${if(it.isDir)"folder" else it.size}\t${it.modified}" }};pendingExport=text.toByteArray(Charsets.UTF_8);startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(when(ext){"json"->"application/json";"csv"->"text/csv";else->"text/plain"}).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-selection.$ext"),48)}.show()
    }
    private fun writeExport(uri:Uri){val bytes=pendingExport?:return;pendingExport=null;Thread{try{contentResolver.openOutputStream(uri)?.use{it.write(bytes)}?:throw IllegalStateException("Cannot write the export file");runOnUiThread{Toast.makeText(this,if(LanguageManager.rtl(this))"اكتمل التصدير" else "Export complete",Toast.LENGTH_SHORT).show()}}catch(e:Exception){showError(e)}}.start()}
    private fun downloadRemote(target:Uri){val item=pendingRemote?:return;val remoteApi=api?:return;val account=activeUrl;try{contentResolver.takePersistableUriPermission(target,Intent.FLAG_GRANT_WRITE_URI_PERMISSION)}catch(_:Exception){};val payload=org.json.JSONObject().put("kind","download").put("account",account).put("path",item.path).put("uri",target.toString()).put("safeRetryAfterProgress",true).toString();operationQueue.enqueue("Download",item.path,target.toString(),1,true,payload,accountUrls=setOf(activeUrl)){ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();SafDownload.downloadTo(this,target,item.size){remoteApi.download(item.path,it,cancellation)};db.addRecentFile(account,item.path,item.name,mimeFor(item.name));ctx.progress(1)};renderSection()}
    private fun resolveLink(item:RemoteEntry,done:(String)->Unit){Thread{try{val link=item.url.ifBlank{api?.resolveDownload(item.path)?:throw IllegalStateException("Not connected")};runOnUiThread{done(link)}}catch(e:Exception){showError(e)}}.start()}
    private fun remoteDetails(item:RemoteEntry){
        val repo=repository?:return
        Thread{try{
            val detail=when(val result=repo.details(item.path)){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("File details are unavailable")}
            var fileCount=0;var folderCount=0;var totalBytes=0L;var inspected=0;var partial=false;var reachedPageCap=false
            if(detail.item.isDirectory){val pending=java.util.ArrayDeque<String>();pending.add(item.path);while(pending.isNotEmpty()&&inspected<50000){val folder=pending.removeFirst();var page=1;var total:Int;do{val listing=when(val result=repo.list(folder,page,200,false)){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("Folder size scan did not finish")};listing.items.forEach{child->if(child.isDirectory){folderCount++;pending.add(child.path)}else{fileCount++;totalBytes+=child.size};inspected++};total=listing.total;page++;if(inspected>=50000){if((page-1)*200<total)reachedPageCap=true;break}}while((page-1)*200<total&&inspected<50000)};partial=pending.isNotEmpty()||reachedPageCap}
            val text=buildString{append("${detail.item.name}\n${detail.item.path}\n");if(detail.item.isDirectory){append(if(LanguageManager.rtl(this@MainActivity))"المجلدات: $folderCount\nالملفات: $fileCount\nالحجم المفهرس: ${insights.readable(totalBytes)}" else "Folders: $folderCount\nFiles: $fileCount\nIndexed size: ${insights.readable(totalBytes)}");if(partial)append(if(LanguageManager.rtl(this@MainActivity))"\nتوقف التقرير عند 50,000 عنصر." else "\nReport capped at 50,000 items.")}else append(insights.readable(detail.item.size));append("\n${detail.item.modified}\n${detail.provider}\n${detail.hashInfo?:"Hash: unknown"}\n${detail.item.rawUrl?:""}")}
            runOnUiThread{val view=UiKit.text(this,text,13f,Ds.ink()).apply{setTextIsSelectable(true)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تفاصيل العنصر" else "Item details").setView(ScrollView(this).apply{addView(view);setPadding(dp(18),dp(8),dp(18),dp(8))}).setPositiveButton(Tr.text(this,"copy")){_,_->copyText(text)}.setNeutralButton(Tr.text(this,"done"),null).show()}
        }catch(e:Exception){showError(e)}}.start()
    }
    private fun renameRemoteSelected(){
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
    private fun bulkRenameRemote(){val ar=LanguageManager.rtl(this);val modes=arrayOf(if(ar)"بادئة" else "Prefix",if(ar)"لاحقة" else "Suffix",if(ar)"استبدال نص" else "Find and replace",if(ar)"ترقيم" else "Numbering",if(ar)"الأوامر المحفوظة" else "Saved commands");DialogThemes.builder(this).setTitle(if(ar)"إعادة تسمية جماعية" else "Bulk rename").setItems(modes){_,which->if(which==4)chooseSavedBatchCommand()else bulkRenameForm(which)}.show()}
    private fun bulkRenameForm(mode:Int,defaults:SavedBatchCommand?=null){val fields=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(8))};val commandName=EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=if(LanguageManager.rtl(this@MainActivity))"اسم الأمر (اختياري للحفظ)" else "Command name (optional)";setText(defaults?.name.orEmpty())};val first=EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=when(mode){0->"Prefix";1->"Suffix";2->"Find";else->"Prefix e.g. S01E"};setText(defaults?.first.orEmpty())};val second=if(mode==2||mode==3)EditText(this).apply{setSingleLine();UiKit.styleInput(this);hint=if(mode==2)"Replace with" else "Starting number (1)";setText(defaults?.second.orEmpty())}else null;fields.addView(commandName);fields.addView(first);second?.let(fields::addView);val dialog=DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"إعدادات الأسماء" else "Rename pattern").setView(fields).setNegativeButton(Tr.text(this,"cancel"),null).setNeutralButton(if(LanguageManager.rtl(this))"حفظ الأمر" else "Save command"){_,_->val name=commandName.text.toString().trim();val value=first.text.toString();if(name.isBlank()||value.isBlank()){Toast.makeText(this,if(LanguageManager.rtl(this))"أدخل اسم الأمر والنمط أولاً." else "Enter a command name and pattern first.",Toast.LENGTH_LONG).show()}else{db.saveBatchCommand(name,mode,value,second?.text.toString().orEmpty());Toast.makeText(this,if(LanguageManager.rtl(this))"تم حفظ الأمر" else "Command saved",Toast.LENGTH_SHORT).show()}}.setPositiveButton(if(LanguageManager.rtl(this))"معاينة" else "Preview"){_,_->val changes=buildBulkRenameChanges(mode,first.text.toString(),second?.text.toString().orEmpty());showBulkRenamePreview(changes)}.create();dialog.show()}
    private fun chooseSavedBatchCommand(){val commands=db.batchCommands();if(commands.isEmpty()){Toast.makeText(this,if(LanguageManager.rtl(this))"لا توجد أوامر محفوظة." else "No saved commands.",Toast.LENGTH_SHORT).show();return};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"اختر أمرًا" else "Choose a command").setItems(commands.map{it.name}.toTypedArray()){_,index->val command=commands[index];bulkRenameForm(command.mode,command)}.setNeutralButton(if(LanguageManager.rtl(this))"إدارة" else "Manage"){_,_->DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"حذف أمر محفوظ" else "Remove saved command").setItems(commands.map{it.name}.toTypedArray()){_,i->val command=commands[i];val ar=LanguageManager.rtl(this);deleteWithConfirmation(DeleteKind.SAVED_ITEM,if(ar)"حذف الأمر المحفوظ «${command.name}»؟" else "Delete saved command \"${command.name}\"?"){db.removeBatchCommand(command.id);Toast.makeText(this,if(ar)"تم الحذف" else "Removed",Toast.LENGTH_SHORT).show()}}.show()}.show()}
    private fun buildBulkRenameChanges(mode:Int,first:String,second:String):List<Pair<String,String>>{
        val chosen=remote.filter{it.path in remoteSelected}
        return chosen.mapIndexedNotNull{index,item->
            val extension=item.name.substringAfterLast('.',"").takeIf{item.name.lastIndexOf('.')>0&&item.name.lastIndexOf('.')<item.name.lastIndex}
            val base=if(extension==null)item.name else item.name.removeSuffix(".$extension")
            val changed=when(mode){0->first+base;1->base+first;2->base.replace(first,second,ignoreCase=true);else->first+((second.toIntOrNull()?:1)+index).toString().padStart(2,'0')}
            val proposed=if(extension!=null&&!changed.endsWith(".$extension",true))"$changed.$extension" else changed
            if(proposed==item.name)null else item.name to proposed
        }
    }
    private fun listAllRemoteNames(repo:OpenListRepository,path:String,cancellation:RequestCancellation?=null):Set<String>{
        val names=mutableSetOf<String>();var page=1;var total:Int
        do{cancellation?.throwIfCancelled();val result=repo.list(path,page,200,true,cancellation);cancellation?.throwIfCancelled();val listing=when(result){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException("Cannot verify destination names: ${result.message}");else->throw IllegalStateException("Destination name check did not finish")};names+=listing.items.map{it.name.lowercase(Locale.ROOT)};total=listing.total;page++;if(page>1000&&((page-1)*200<total))throw IllegalStateException("This folder has too many entries to verify safely") }while((page-1)*200<total)
        return names
    }
    private fun listAllRemoteEntriesRecursive(repo:OpenListRepository,root:String,cancellation:RulePreviewCancellation?=null):List<RemoteEntry>{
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
    private fun listAllRemoteEntries(repo:OpenListRepository,path:String,cancellation:RulePreviewCancellation?=null):List<RemoteEntry>{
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

    private fun showBulkRenamePreview(changes:List<Pair<String,String>>){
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
    private fun confirmAccountDestructiveAction(account:AccountProfile,action:String,onCancelled:(()->Unit)?=null,proceed:()->Unit){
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

    private fun confirmAccountsForDestructiveAction(accounts:List<AccountProfile>,action:String,proceed:()->Unit){
        val unique=accounts.distinctBy{it.baseUrl}
        fun next(index:Int){if(index>=unique.size){proceed();return};confirmAccountDestructiveAction(unique[index],action){next(index+1)}}
        next(0)
    }

    private fun deleteRemoteSelected(){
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
    private fun transferDialog(move:Boolean){val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;chooseTransferTarget(items,accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return,remotePath,move)}
    private fun saveSelectionToClipboard(cut:Boolean){val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;fileClipboard.put(activeUrl,remotePath,items,cut);syncClipboard();Toast.makeText(this,if(LanguageManager.rtl(this))"${items.size} عناصر جاهزة للصق" else "${items.size} items ready to paste",Toast.LENGTH_LONG).show();renderSection()}
    private fun syncClipboard(){val clip=fileClipboard.current();remoteClipboard=clip?.items.orEmpty();clipboardAccount=clip?.sourceAccount.orEmpty();clipboardPath=clip?.sourcePath?:"/";clipboardMove=clip?.operation=="MOVE"}
    private fun pasteClipboard(){val clip=fileClipboard.current()?:return;val source=accountsRepo.all().firstOrNull{it.baseUrl==clip.sourceAccount}?:run{Toast.makeText(this,if(LanguageManager.rtl(this))"أعد إضافة الحساب المصدر قبل اللصق." else "Reconnect the source account before pasting.",Toast.LENGTH_LONG).show();return};chooseTransferTarget(clip.items,source,clip.sourcePath,clip.operation=="MOVE",true)}
    private fun browseRemoteFolder(account:AccountProfile,initialPath:String,onSelected:(String)->Unit){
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

    private fun chooseTransferTarget(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,move:Boolean,clipboardPaste:Boolean=false){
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
    private fun preflightAccountTransfer(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,target:AccountProfile,targetPath:String,move:Boolean,clipboardPaste:Boolean=false,onAccepted:((Long)->Unit)?=null,onItemResult:((Long,RemoteEntry,Boolean,String?)->Unit)?=null,onCancelled:(()->Unit)?=null){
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

    private fun transferPayload(sourceUrl:String,targetUrl:String,move:Boolean,entries:List<CrossAccountTransfer.PathEntry>,safeRetryAfterProgress:Boolean=false,kind:String="cloud_transfer",conflictAction:TransferConflictAction=TransferConflictAction.SKIP,replaceConfirmed:Boolean=false):String {
        val array=org.json.JSONArray();entries.forEach{entry->val item=entry.item;array.put(org.json.JSONObject().put("name",item.name).put("path",item.path).put("directory",item.isDirectory).put("size",item.size).put("modified",item.modified).put("type",item.type).put("hash",item.hash?:"").put("url",item.rawUrl?:"").put("sourceParent",entry.sourceParent).put("targetParent",entry.targetParent).put("targetName",entry.targetName))}
        return org.json.JSONObject().put("kind",kind).put("sourceUrl",sourceUrl).put("targetUrl",targetUrl).put("account",sourceUrl).put("move",move).put("safeRetryAfterProgress",safeRetryAfterProgress).put("conflictAction",conflictAction.name).put("replaceConfirmed",replaceConfirmed).put("start",0).put("items",array).toString()
    }
    private fun restoreTransferWork(task:FileOperation):OperationWork? {
        val payload=try{org.json.JSONObject(task.resumePayload)}catch(_:Exception){return null};val kind=payload.optString("kind")
        if(kind=="remote_scan")return restoreRemoteScan(task,payload)
        if(kind=="cloud_transfer")return restoreCloudTransfer(task,payload)
        if(kind=="same_copy"||kind=="same_move")return restoreCloudTransfer(task,payload)?:restoreSameServerTransfer(task,payload)
        if(kind=="same_delete")return restoreSameServerDelete(task,payload)
        if(kind=="same_create_folder")return restoreSameServerCreateFolder(task,payload)
        if(kind=="upload")return restoreUpload(payload)
        if(kind=="download")return restoreDownload(payload)
        return null
    }
    private fun restoreRemoteScan(task:FileOperation,payload:org.json.JSONObject):OperationWork? {
        val mode=payload.optString("mode");if(mode !in setOf("FULL","UPDATE","SMART","TEMP"))return null
        val rootPath=payload.optString("root",task.source).ifBlank{"/"};val runId=payload.optLong("runId",-1L);if(runId<=0)return null
        val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account",task.target)}?:return null
        val token=accountsRepo.token(account);if(token.isBlank())return null
        val api=OpenListApi(ConnectionConfig(account.baseUrl,token));val repo=OpenListRepository(api,cache,account.baseUrl)
        return OperationWork{ctx->
            val scanner=RemoteLibraryScanner(account.baseUrl,repo,db);ctx.onCancel{scanner.cancel()}
            try{val result=scanner.scan(rootPath,mode,runId){_,_->ctx.checkpoint()};ctx.checkpoint();db.finishScan(runId,result.size,"Completed",diff=scanner.lastDiff)}
            catch(error:Exception){db.finishScan(runId,db.remoteScanCheckpointCount(runId),if(error is InterruptedException)"Cancelled" else "Failed",error.message.orEmpty());throw error}
        }
    }
    private fun restoreUpload(payload:org.json.JSONObject):OperationWork?{val uri=try{Uri.parse(payload.getString("uri"))}catch(_:Exception){return null};val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account")}?:return null;if(accountsRepo.token(account).isBlank()||contentResolver.persistedUriPermissions.none{it.uri==uri&&it.isReadPermission})return null;val path=payload.optString("path");val size=payload.optLong("size",-1);if(path.isBlank()||size<0)return null;val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl);return OperationWork{ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();if(repo.details(path) is ApiResult.Success)throw IllegalStateException("Destination already exists; check it before retrying");val input=contentResolver.openInputStream(uri)?:throw IllegalStateException("Original upload file is unavailable");api.upload(path,input,size,payload.optString("mime","application/octet-stream"),cancellation);ctx.progress(1)}}
    private fun restoreDownload(payload:org.json.JSONObject):OperationWork?{val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account")}?:return null;val uri=try{Uri.parse(payload.getString("uri"))}catch(_:Exception){return null};if(accountsRepo.token(account).isBlank()||contentResolver.persistedUriPermissions.none{it.uri==uri&&it.isWritePermission})return null;val path=payload.optString("path");if(path.isBlank())return null;val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));return OperationWork{ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();SafDownload.downloadTo(this,uri,-1){api.download(path,it,cancellation)};ctx.progress(1)}}
    private fun restoreCloudTransfer(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
        val sourceUrl=payload.optString("sourceUrl");val targetUrl=payload.optString("targetUrl");val move=payload.optBoolean("move");val array=payload.optJSONArray("items")?:return null
        val entries=mutableListOf<CrossAccountTransfer.PathEntry>();for(i in 0 until array.length()){val item=array.optJSONObject(i)?:continue;entries+=CrossAccountTransfer.PathEntry(FileItem(item.optString("name"),item.optString("path"),item.optBoolean("directory"),item.optLong("size"),item.optString("modified"),item.optInt("type"),item.optString("hash").ifBlank{null},item.optString("url").ifBlank{null}),item.optString("sourceParent"),item.optString("targetParent"),item.optString("targetName").ifBlank{item.optString("name")})}
        if(entries.isEmpty())return null
        val source=accountsRepo.all().firstOrNull{it.baseUrl==sourceUrl}?:return null;val target=accountsRepo.all().firstOrNull{it.baseUrl==targetUrl}?:return null
        if(accountsRepo.token(source).isBlank()||accountsRepo.token(target).isBlank())return null
        return OperationWork{ctx->val sourceApi=OpenListApi(ConnectionConfig(source.baseUrl,accountsRepo.token(source)));val targetApi=OpenListApi(ConnectionConfig(target.baseUrl,accountsRepo.token(target)));val sourceRepo=OpenListRepository(sourceApi,cache,source.baseUrl);val targetRepo=OpenListRepository(targetApi,cache,target.baseUrl)
            if(source.baseUrl!=target.baseUrl){val restoredConfirmed=payload.optBoolean("replaceConfirmed");val restored=BulkTransferConflictPolicy.restoredAction(payload.optString("conflictAction"),restoredConfirmed);SafDownload.downloadBlockMessage(this)?.let{throw IllegalStateException(it)};CrossAccountTransfer(sourceRepo,sourceApi,targetRepo,targetApi).transferPaths(entries,move,{ctx.isCancelled},{ctx.progress(it)},conflictResolver=BulkTransferConflictResolver(restored,restoredConfirmed,entries.map{it.targetName.lowercase(Locale.ROOT)}.toSet()).asFunction())}else entries.forEachIndexed{index,entry->ctx.checkpoint();val result=if(move)sourceRepo.move(entry.sourceParent,entry.targetParent,listOf(entry.item.name))else sourceRepo.copy(entry.sourceParent,entry.targetParent,listOf(entry.item.name));if(result !is ApiResult.Success)throw IllegalStateException((result as? ApiResult.Failure)?.message?:"OpenList transfer failed");val detail=targetRepo.details(entry.targetParent.trimEnd('/')+"/"+entry.item.name);if(detail !is ApiResult.Success||(!entry.item.isDirectory&&detail.value.item.size!=entry.item.size))throw IllegalStateException("Transfer verification failed: ${entry.item.name}");ctx.progress(index+1)}
        }
    }
    private fun restoreSameServerTransfer(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
        val move=payload.optBoolean("move");val path=payload.optString("path");val array=payload.optJSONArray("names")?:return null;val start=payload.optInt("start",0)
        val names=mutableListOf<String>();for(i in 0 until array.length()){val n=array.optString(i);if(n.isNotBlank())names+=n}
        if(names.isEmpty())return null
        val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account").ifBlank{activeUrl}}?:return null
        if(accountsRepo.token(account).isBlank())return null
        val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
        return OperationWork{ctx->names.forEachIndexed{index,name->if(index<start)return@forEachIndexed;ctx.checkpoint();val result=if(move)repo.move(path,path,listOf(name))else repo.copy(path,path,listOf(name));if(result !is ApiResult.Success)throw IllegalStateException((result as? ApiResult.Failure)?.message?:"OpenList transfer failed");ctx.progress(start+index+1)}}
    }
    private fun restoreSameServerDelete(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
        val path=payload.optString("path");val array=payload.optJSONArray("names")?:return null;val start=payload.optInt("start",0)
        val names=mutableListOf<String>();for(i in 0 until array.length()){val n=array.optString(i);if(n.isNotBlank())names+=n}
        if(names.isEmpty())return null
        val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account").ifBlank{activeUrl}}?:return null
        if(accountsRepo.token(account).isBlank())return null
        val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
        return OperationWork{ctx->names.forEachIndexed{index,name->if(index<start)return@forEachIndexed;ctx.checkpoint();when(val r=repo.deleteIfPresent(path,name)){is ApiResult.Success->ctx.progress(start+index+1);is ApiResult.Failure->throw IllegalStateException(r.message);else->throw IllegalStateException("Delete did not finish")}}}
    }
    private fun restoreSameServerCreateFolder(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
        val path=payload.optString("path")?:return null
        val account=accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return null
        if(accountsRepo.token(account).isBlank())return null
        val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
        return OperationWork{ctx->ctx.checkpoint();when(val r=repo.createFolder(path)){is ApiResult.Success->ctx.progress(1);is ApiResult.Failure->throw IllegalStateException(r.message);else->throw IllegalStateException("Create folder did not finish")}}
    }
    private fun enqueueAccountTransfer(items:List<RemoteEntry>,source:AccountProfile,sourcePath:String,target:AccountProfile,targetPath:String,move:Boolean,targetApi:OpenListApi,targetRepo:OpenListRepository,clearCutClipboard:Boolean=false,onItemResult:((Long,RemoteEntry,Boolean,String?)->Unit)?=null,targetNames:Map<String,String> = emptyMap(),conflictAction:TransferConflictAction=TransferConflictAction.SKIP,replaceConfirmed:Boolean=false,existingNames:Set<String> = emptySet()):Long{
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
    private fun showTransferProgress(id:Long,title:String){
        transferDialog?.dismiss()
        val ar=LanguageManager.rtl(this)
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(10),dp(20),dp(8))}
        val status=UiKit.text(this,if(ar)"جارٍ تجهيز النقل…" else "Preparing transfer…",14f,Ds.muted())
        val bar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{isIndeterminate=true;progressTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Ds.outline())}
        box.addView(status);box.addView(bar,LinearLayout.LayoutParams(-1,dp(10)).apply{topMargin=dp(12)})
        val dialog=themedDialog(DialogThemes.builder(this).setTitle(title).setView(box).setNegativeButton(if(ar)"إخفاء" else "Hide"){d,_->d.dismiss()} )
        transferDialog=dialog;dialog.show()
        val handler=android.os.Handler(android.os.Looper.getMainLooper())
        val poll=object:Runnable{override fun run(){
            val task=db.tasks().firstOrNull{it.id==id}?:return
            val percent=if(task.total>0)task.completed*100/task.total else 0
            when(task.status){
                "Completed"->{handler.removeCallbacks(this);if(dialog.isShowing)dialog.dismiss();if(section==Sections.FILE_MANAGER&&connectionState==ConnectionState.CONNECTED)loadRemote(activeUrl,activeToken,true);return}
                "Failed"->{handler.removeCallbacks(this);if(dialog.isShowing){bar.isIndeterminate=false;bar.progress=percent;bar.progressTintList=android.content.res.ColorStateList.valueOf(Ds.RED);status.setTextColor(Ds.RED);status.text="${if(ar)"فشلت العملية" else "Operation failed"}: ${task.error}";dialog.setButton(AlertDialog.BUTTON_NEGATIVE,if(ar)"إخفاء" else "Hide"){d,_->d.dismiss()}}else themedDialog(DialogThemes.builder(this@MainActivity).setTitle(if(ar)"فشل النسخ أو النقل" else "Copy or move failed").setMessage(task.error.ifBlank{if(ar)"تعذر إكمال العملية." else "The operation could not be completed."}).setPositiveButton(if(ar)"إخفاء" else "Hide",null)).show();return}
                "Cancelled"->{handler.removeCallbacks(this);if(dialog.isShowing){status.text=if(ar)"أُلغي النقل" else "Transfer cancelled";status.setTextColor(Ds.muted())};return}
                else->{if(dialog.isShowing){bar.isIndeterminate=false;bar.progress=percent;status.text="$percent%  •  ${task.completed}/${task.total}  •  ${if(ar)"جارٍ التنفيذ" else "In progress"}"}}
            }
            handler.postDelayed(this,350)
        }}
        handler.post(poll)
    }
    private fun showRemoteScanModes(){if(remoteScanActive){RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL);return};val options=if(LanguageManager.rtl(this))arrayOf("فحص كامل • اعتماد الفهرس بعد اكتمال كل الصفحات","فحص تحديثي • يعيد قراءة المكتبة كاملة؛ API OpenList الحالي لا يوفر التغييرات فقط","فحص ذكي • يتجاوز المجلدات الثابتة ببصمات البيانات الوصفية","فحص مؤقت • المجلد الحالي دون تعديل الفهرس")else arrayOf("Full scan • commit only after all pages succeed","Update comparison • rereads the library; current OpenList API has no change-only endpoint","Smart scan • skip unchanged subfolders using metadata fingerprints","Temporary scan • current folder, no index changes");themedDialog(DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"نوع الفحص" else "Scan type").setItems(options){_,which->beginRemoteVodScan(arrayOf("FULL","UPDATE","SMART","TEMP")[which])}).show()}
    private fun createRemoteFolder(){val input=EditText(this).apply{hint=if(LanguageManager.rtl(this@MainActivity))"اسم المجلد" else "Folder name";setSingleLine();UiKit.styleInput(this)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"مجلد جديد" else "New folder").setView(input).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"done")){_,_->val name=input.text.toString().trim();if(name.isBlank()||name.contains('/')){input.error="Invalid folder name";return@setPositiveButton};val path=remotePath.trimEnd('/')+"/"+name;val repo=repository?:return@setPositiveButton;operationQueue.enqueue("Create folder",remotePath,path,1,accountUrls=setOf(activeUrl)){ctx->ctx.checkpoint();when(val result=repo.createFolder(path)){is ApiResult.Success->{AppLog.info("mkdir",path);ctx.progress(1);runOnUiThread{if(section!=Sections.OPERATIONS)loadRemote(activeUrl,activeToken,true)}};is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("Create folder did not finish")}};section=Sections.OPERATIONS;renderSection()}.show()}
    private fun searchScreen(){globalSearch=true;fileManager()}
    private fun operations(){body.addView(OperationsCenter(this,db,operationQueue){source->val account=accountsRepo.all().firstOrNull{source==it.baseUrl||source.startsWith(it.name+":")};account?.name?:source}.view(),LinearLayout.LayoutParams(-1,-1))}
    private fun compareAccounts(){
        val ar=LanguageManager.rtl(this);val profiles=accountsRepo.all();val comparisonPrefs=getSharedPreferences("account_comparison",MODE_PRIVATE);val excludedAccounts=comparisonPrefs.getStringSet("excluded_accounts",emptySet()).orEmpty().toMutableSet();val includedAccountIds=AccountComparisonSelection.includedAccountIds(profiles.map{it.baseUrl},excludedAccounts);val includedProfiles=profiles.filter{it.baseUrl in includedAccountIds};val p=page(if(ar)"مقارنة الحسابات" else "Compare accounts",if(ar)"قارن بيانات كل حساب بصورة مستقلة." else "Compare each account independently.")
        if(profiles.isEmpty()){p.addView(UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,if(ar)"لم تتم إضافة أي حساب بعد." else "No accounts have been added yet.",14f,Ds.muted()))});scroll(p);return}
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
        fun spinner(initial:Int)=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,includedProfiles.map{it.name});setSelection(initial)}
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
            results.removeAllViews();results.addView(ProgressBar(this));Thread{val under:(FileItem,String)->String?={item,root->if(root=="/")item.path.trimStart('/') else item.path.removePrefix(root).trimStart('/').takeIf{item.path==root||item.path.startsWith("$root/")}};val inventoryA=db.remoteInventory(a.baseUrl);val inventoryB=db.remoteInventory(b.baseUrl);cacheIndexedSizes(a,inventoryA);cacheIndexedSizes(b,inventoryB);val rowsA=inventoryA.mapNotNull{item->under(item,rootA)?.let{it to item}}.toMap();val rowsB=inventoryB.mapNotNull{item->under(item,rootB)?.let{it to item}}.toMap();val onlyA=rowsA.filterKeys{it !in rowsB};val onlyB=rowsB.filterKeys{it !in rowsA};val both=rowsA.keys.intersect(rowsB.keys);val sizeDiff=both.filter{rowsA[it]?.size!=rowsB[it]?.size};runOnUiThread{results.removeAllViews();results.addView(UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,"${if(ar)"في A فقط" else "Only in A"}: ${onlyA.size}    •    ${if(ar)"في B فقط" else "Only in B"}: ${onlyB.size}",15f,Ds.ink(),true));addView(UiKit.text(this@MainActivity,"${if(ar)"مشتركة" else "In both"}: ${both.size}    •    ${if(ar)"اختلاف الحجم" else "Size differs"}: ${sizeDiff.size}",13f,Ds.teal(),true))});onlyA.entries.take(100).forEach{(relative,item)->results.addView(UiKit.text(this@MainActivity,"A  •  $relative  •  ${insights.readable(indexedSize(a,item))}",12f,Ds.muted()))};onlyB.entries.take(100).forEach{(relative,item)->results.addView(UiKit.text(this@MainActivity,"B  •  $relative  •  ${insights.readable(indexedSize(b,item))}",12f,Ds.muted()))};sizeDiff.take(100).forEach{relative->results.addView(UiKit.text(this@MainActivity,"≠  $relative  •  ${insights.readable(rowsA[relative]?.size?:0)} / ${insights.readable(rowsB[relative]?.size?:0)}",12f,Ds.BRAND))};val missingKeys=onlyA.keys;val topMissing=onlyA.filterKeys{key->val parts=key.split('/').filter{it.isNotBlank()};(1 until parts.size).none{parts.take(it).joinToString("/") in missingKeys}};if(topMissing.isNotEmpty())results.addView(UiKit.button(this@MainActivity,if(ar)"معاينة نسخ العناصر الناقصة إلى B (${topMissing.size})" else "Preview copy of missing items to B (${topMissing.size})",true){val totalBytes=topMissing.values.sumOf{indexedSize(a,it)};val detail=topMissing.entries.take(25).joinToString("\n"){ "${it.key} • ${insights.readable(indexedSize(a,it.value))}" }+if(topMissing.size>25)"\n…" else "";DialogThemes.builder(this@MainActivity).setTitle(if(ar)"تأكيد نسخ العناصر الناقصة" else "Confirm copy of missing items").setMessage("${topMissing.size} entries • ${insights.readable(totalBytes)}\n${a.name}: $rootA\n→ ${b.name}: $rootB\n\n$detail\n\n${if(ar)"لن يتم استبدال أي عنصر موجود." else "Existing items will never be overwritten."}").setNegativeButton(Tr.text(this@MainActivity,"cancel"),null).setPositiveButton(if(ar)"نسخ" else "Copy"){_,_->enqueueIndexedCopy(a,b,rootA,rootB,topMissing)}.show()})}}.start()
        });addCard(p,results);scroll(p)
    }
    private fun refreshComparisonAccount(account:AccountProfile,statusView:TextView){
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
    private fun indexedSize(account:AccountProfile,item:FileItem):Long=if(!item.isDirectory)item.size else cloudIndexedSizes[account.baseUrl+"::"+item.path]?:item.size
    private fun cacheIndexedSizes(account:AccountProfile,items:List<FileItem>){val prefix=account.baseUrl+"::";cloudIndexedSizes.keys.filter{it.startsWith(prefix)}.forEach{cloudIndexedSizes.remove(it)};items.filterNot{it.isDirectory}.forEach{item->cloudIndexedSizes[prefix+item.path]=item.size;var parent=item.path.substringBeforeLast('/').ifBlank{ "/" };while(parent!="/"){cloudIndexedSizes.merge(prefix+parent,item.size,Long::plus);parent=parent.substringBeforeLast('/').ifBlank{ "/" }};cloudIndexedSizes.merge(prefix+"/",item.size,Long::plus)}}
    private fun enqueueIndexedCopy(source:AccountProfile,target:AccountProfile,sourceRoot:String,targetRoot:String,items:Map<String,FileItem>){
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

    private fun automationRules() {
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

    private fun editAutomationRule(existing: AutomationRule?) {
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
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, profiles.map { it.name + " • " + it.baseUrl })
            val selected = profiles.indexOfFirst { it.baseUrl == (existing?.accountUrl?.takeIf { url -> url.isNotBlank() } ?: activeUrl) }
            setSelection(if (selected >= 0) selected else 0)
        }
        val action = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, if (ar) arrayOf("نسخ", "نقل") else arrayOf("Copy", "Move"))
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

    private fun previewAutomationRule(rule: AutomationRule) {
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

    private fun batchWorkflowSection(page:LinearLayout){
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
    private fun editWorkflow(existing:SavedWorkflow?){
        val ar=LanguageManager.rtl(this);val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(8))}
        fun field(hint:String,value:String="")=EditText(this).apply{this.hint=hint;setSingleLine();setText(value);UiKit.styleInput(this)}
        val name=field(if(ar)"اسم الأمر" else "Workflow name",existing?.name.orEmpty())
        val ext=field(if(ar)"الامتداد (اختياري)" else "Extension (optional)",existing?.extension.orEmpty())
        val contains=field(if(ar)"الاسم يحتوي (اختياري)" else "Name contains (optional)",existing?.containsText.orEmpty())
        val rename=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,if(ar)arrayOf("بدون إعادة تسمية","إضافة بادئة","إضافة لاحقة","استبدال نص")else arrayOf("Keep names","Add prefix","Add suffix","Find and replace"));setSelection((existing?.renameMode?:-1)+1)}
        val first=field(if(ar)"بادئة / لاحقة / النص المطلوب" else "Prefix / suffix / text to find",existing?.first.orEmpty())
        val second=field(if(ar)"النص البديل (للاستبدال)" else "Replacement text (for replace)",existing?.second.orEmpty())
        val action=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,if(ar)arrayOf("بدون نقل أو نسخ","نسخ إلى الوجهة","نقل إلى الوجهة")else arrayOf("No transfer","Copy to destination","Move to destination"));setSelection(when(existing?.action){"COPY"->1;"MOVE"->2;else->0})}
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
    private fun previewWorkflow(workflow:SavedWorkflow){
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
    private fun vodAddedAtByPath():Map<String,Long>{
        if(activeUrl.isBlank())return emptyMap()
        val result=HashMap<String,Long>()
        for(row in db.remoteInventoryRecentlyAdded(activeUrl)){
            result[RemoteInventoryPolicy.canonicalPath(row.path)]=row.addedAt
        }
        return result
    }
    private fun localVod():VodLibraryReport{val items=db.items().map{FileItem(it.name,it.uri,false,it.size,it.modified.toString(),hash=it.hash)};val cloud=if(activeUrl.isNotBlank())db.remoteInventory(activeUrl)else emptyList();return VodScanner.analyze((items+cloud+transientScanItems).distinctBy{it.path})}
    private fun beginRemoteVodScan(mode:String="FULL"){
        if(remoteScanActive){RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL);return}
        if(connectionState!=ConnectionState.CONNECTED||activeUrl.isBlank()){Toast.makeText(this,if(LanguageManager.rtl(this))"اتصل بحساب OpenList أولاً." else "Connect to OpenList first.",Toast.LENGTH_SHORT).show();return}
        remoteScanActive=true;remoteScanMode=mode;remoteScanCount=0;remoteScanLastUiUpdate=0L;transientScanItems=emptyList();val rootPath=if(mode=="TEMP")remotePath else "/";val runId=db.beginScan(activeUrl,mode);remoteScanPath=rootPath
        try{RemoteScanService.start(this,runId,activeUrl,mode,rootPath);startRemoteScanMonitor(runId,mode,rootPath)}catch(error:Exception){remoteScanActive=false;db.finishScan(runId,0,"Failed",error.message?:"Could not start background scan");showError(error)}
        renderSection()
    }
    private fun startRemoteScanMonitor(runId:Long,mode:String,rootPath:String){
        remoteScanMonitor?.let{searchHandler.removeCallbacks(it)}
        val tick=object:Runnable{override fun run(){if(isFinishing)return;val resumable=db.resumableScan();if(resumable?.id==runId){remoteScanCount=resumable.count;remoteScanPath=resumable.activePath.ifBlank{rootPath};remoteScanActive=resumable.status in setOf("Running","Paused");body.findViewWithTag<TextView>("dashboard_live_monitor")?.text="${resumable.mode} • ${resumable.status} • ${resumable.count} items • ${resumable.activePath}";body.findViewWithTag<TextView>("remote_scan_progress")?.text="${if(LanguageManager.rtl(this@MainActivity))"تم فحص" else "Scanned"} $remoteScanCount • $remoteScanPath";if(remoteScanActive)searchHandler.postDelayed(this,900)}else{remoteScanActive=false;searchHandler.removeCallbacks(this);remoteScanMonitor=null;val last=db.lastScan(activeUrl)?.split('|');val success=last?.getOrNull(3)=="Completed";if(success&&mode=="FULL"&&getSharedPreferences("samavod_settings",0).getBoolean("auto_backup_after_full",false))Thread{try{writeInternalBackup("Automatic")}catch(error:Exception){AppLog.error("automatic backup",error)}}.start();if(mode=="TEMP"&&success){val items=activeUrl.let{db.remoteInventory(it)};transientScanItems=items;runOnUiThread{if(section==Sections.SCAN)offerTemporaryReport(rootPath)}};if(section in setOf(Sections.SERIES,Sections.MOVIES,Sections.FILE_MANAGER,Sections.SCAN))renderSection()}}}
        remoteScanMonitor=tick;searchHandler.post(tick)
    }
    private fun writeInternalBackup(kind:String){val bytes=BackupManager(db,this).export().toByteArray(Charsets.UTF_8);val json=org.json.JSONObject(String(bytes,Charsets.UTF_8));val file=java.io.File(noBackupFilesDir,"samavod-$kind-${System.currentTimeMillis()}.json");java.io.FileOutputStream(file).use{it.write(bytes);it.fd.sync()};if(kind!="PreRestore")BackupManager(db,this).rememberFullBaseline(String(bytes,Charsets.UTF_8));db.recordBackup(json.optString("backupId",java.util.UUID.randomUUID().toString()),json.optLong("createdAt",System.currentTimeMillis()),bytes.size.toLong(),json.optString("sha256"),file.absolutePath,kind)}
    private fun offerTemporaryReport(path:String){val ar=LanguageManager.rtl(this);DialogThemes.builder(this).setTitle(if(ar)"اكتمل الفحص المؤقت" else "Temporary scan complete").setMessage("${transientScanItems.count{!it.isDirectory}} ${if(ar)"ملف" else "files"} • ${transientScanItems.count{it.isDirectory}} ${if(ar)"مجلد" else "folders"}\n$path\n\n${if(ar)"لم يتغير الفهرس الرئيسي. هل تريد حفظ تقرير JSON؟" else "The main index was not changed. Save a JSON report?"}").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"حفظ التقرير" else "Save report"){_,_->pendingExport=org.json.JSONObject().put("format","samavod-temporary-scan-report").put("account",activeUrl).put("path",path).put("createdAt",System.currentTimeMillis()).put("files",org.json.JSONArray().apply{transientScanItems.forEach{item->put(org.json.JSONObject().put("name",item.name).put("path",item.path).put("directory",item.isDirectory).put("size",item.size).put("modified",item.modified).put("type",item.type))}}).toString(2).toByteArray(Charsets.UTF_8);startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-temporary-scan.json"),48)}.show()}
    private fun seriesScreen(){
        val report=localVod()
        val ar=LanguageManager.rtl(this)
        val addedAtByPath=vodAddedAtByPath()
        val cards=VodLibraryPresentation.series(report.series,report.videos,seriesSearchQuery,seriesSort,addedAtByPath)
        val p=page(Tr.text(this,"series"),"${cards.size} ${if(ar)"مسلسل" else "series"} • ${report.videos.size} ${if(ar)"ملف فيديو مفهرس" else "indexed videos"}")
        p.addView(UiKit.button(this,if(remoteScanActive)"■  ${if(ar)"إلغاء الفحص" else "Cancel scan"} • $remoteScanCount" else if(ar)"فحص مكتبة OpenList" else "Scan OpenList library",true){showRemoteScanModes()})
        p.addView(UiKit.text(this,if(ar)"تعرض هذه الصفحة المسلسلات المكتشفة من أنماط أسماء الحلقات داخل ملفات OpenList المفهرسة." else "Shows series detected from episode filename patterns in the indexed OpenList files.",13f,Ds.muted()))
        var renderCards: (() -> Unit)? = null
        val search=EditText(this).apply{
            hint=if(ar)"ابحث باسم المسلسل أو الحلقة أو المسار" else "Search series, episodes or paths"
            setSingleLine();setText(seriesSearchQuery);UiKit.styleInput(this)
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){seriesSearchQuery=s?.toString().orEmpty();renderCards?.invoke()}
                override fun afterTextChanged(s:Editable?){}
            })
        }
        p.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(8)})
        val sort=Spinner(this).apply{
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,if(ar)listOf("الاسم","آخر تعديل","الحجم","الأحدث إضافة")else listOf("Name","Last modified","Size","Recently added"))
            setSelection(seriesSort.ordinal)
            onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
                override fun onNothingSelected(parent:AdapterView<*>?){}
                override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){seriesSort=VodLibrarySort.values()[position];renderCards?.invoke()}
            }
        }
        p.addView(sort,LinearLayout.LayoutParams(-1,dp(48)))
        p.addView(UiKit.text(this,if(ar)"الأحدث إضافة يستخدم تاريخ أول ظهور في الفهرس المحفوظ؛ العناصر بلا تاريخ معروف تظهر أخيرًا." else "Recently added uses the first-seen date in the saved index; items with no known date appear last.",11f,Ds.muted()))
        val grid=GridLayout(this).apply{columnCount=2;useDefaultMargins=true}
        p.addView(grid,LinearLayout.LayoutParams(-1,-2))
        p.addView(UiKit.text(this,if(ar)"فيديوهات غير مصنفة" else "Unclassified video files",16f,Ds.ink(),true).apply{setPadding(0,dp(14),0,dp(6))})
        val unclassifiedResults=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        p.addView(unclassifiedResults)
        renderCards = {
            grid.removeAllViews()
            val visible=VodLibraryPresentation.series(report.series,report.videos,seriesSearchQuery,seriesSort,addedAtByPath)
            if(visible.isEmpty()){
                val empty=UiKit.text(this,if(ar)"لا توجد مسلسلات مطابقة. افحص المكتبة أو غيّر البحث." else "No matching series. Scan the library or change your search.",14f,Ds.muted())
                grid.addView(empty,GridLayout.LayoutParams().apply{width=-1;height=-2;columnSpec=GridLayout.spec(0,2)})
            } else {
                visible.forEachIndexed{index,item->
                val card=UiKit.card(this).apply{setPadding(dp(12),dp(12),dp(12),dp(12))}
                card.addView(UiKit.text(this@MainActivity,"📺",30f,Ds.teal(),true).apply{gravity=Gravity.CENTER})
                card.addView(UiKit.text(this@MainActivity,item.report.title,15f,Ds.ink(),true).apply{maxLines=2})
                card.addView(UiKit.text(this@MainActivity,"${item.seasonCount} ${if(ar)"مواسم" else "seasons"} • ${item.episodeCount} ${if(ar)"حلقة" else "episodes"}",12f,Ds.muted()))
                card.addView(UiKit.text(this@MainActivity,insights.readable(item.totalBytes),12f,Ds.teal(),true))
                card.addView(UiKit.text(this@MainActivity,if(item.latestModifiedMillis!=null)java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.latestModifiedMillis)) else if(ar)"تاريخ التعديل غير متاح" else "Modified date unavailable",10f,Ds.muted()))
                card.addView(UiKit.text(this@MainActivity,if(connectionState==ConnectionState.CONNECTED)if(ar)"سجل مفهرس • لم يتم التحقق المباشر من كل ملف" else "Indexed records • files not individually live-checked" else if(ar)"غير متصل • الفهرس المحفوظ فقط" else "Offline • saved index only",10f,Ds.muted()))
                card.addView(UiKit.button(this@MainActivity,if(ar)"التفاصيل والحلقات" else "Details & episodes"){showSeriesDetails(item)})
                val params=GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(index%2,1f);rowSpec=GridLayout.spec(index/2);setMargins(dp(4),dp(4),dp(4),dp(4))}
                grid.addView(card,params)
                }
            }
            unclassifiedResults.removeAllViews()
            val unclassified = VodLibraryPresentation.movies(report.unclassifiedVideos, seriesSearchQuery, seriesSort, addedAtByPath)
            if (unclassified.isEmpty()) {
                unclassifiedResults.addView(
                    UiKit.text(
                        this,
                        if (ar) "لا توجد ملفات فيديو غير مصنفة مطابقة." else "No matching unclassified video files.",
                        12f,
                        Ds.muted()
                    )
                )
            } else {
                unclassified.forEach { item ->
                    unclassifiedResults.addView(
                        UiKit.button(this, "⚠  ${item.name} • ${insights.readable(item.size)}\n${item.path}") {
                            openVodFile(item)
                        }
                    )
                }
            }
        }
        search.setTag("vod_series_search")
        renderCards?.invoke()
        scroll(p)
    }

    private fun showSeriesDetails(series:VodSeriesCard){
        val ar=LanguageManager.rtl(this)
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(8),dp(16),dp(8))}
        content.addView(UiKit.text(this,if(ar)"${series.seasonCount} مواسم • ${series.episodeCount} حلقة • ${insights.readable(series.totalBytes)}" else "${series.seasonCount} seasons • ${series.episodeCount} episodes • ${insights.readable(series.totalBytes)}",13f,Ds.teal(),true))
        content.addView(UiKit.text(this,if(connectionState==ConnectionState.CONNECTED)if(ar)"بيانات الفهرس محفوظة؛ لم يتم فحص وجود كل حلقة مباشرة." else "Saved index records; individual episode existence has not been live-checked." else if(ar)"غير متصل؛ يعرض التطبيق آخر فهرس محفوظ." else "Offline; showing the last saved index.",11f,Ds.muted()))
        series.report.seasons.toSortedMap().forEach{(season,refs)->
            val missing=series.report.missingBySeason[season].orEmpty()
            content.addView(UiKit.text(this,if(ar)"الموسم $season • ${refs.size} حلقة${if(missing.isNotEmpty())" • ناقص: ${missing.joinToString()}" else ""}" else "Season $season • ${refs.size} episodes${if(missing.isNotEmpty())" • Missing: ${missing.joinToString()}" else ""}",14f,if(missing.isEmpty())Ds.teal() else Ds.RED,true))
            refs.sortedBy{it.episode}.forEach{ref->
                val file=series.episodes.firstOrNull{it.path==ref.path}
                if(file!=null){
                    content.addView(UiKit.text(this,"${file.path} • ${VodLibraryPresentation.format(file.name)} • ${insights.readable(file.size)}",10f,Ds.muted()))
                    VodLibraryPresentation.quality(file.name)?.let{content.addView(UiKit.text(this,it,10f,Ds.teal()))}
                    content.addView(UiKit.button(this,ref.name){openVodFile(file)})
                }else content.addView(UiKit.text(this,ref.name,12f,Ds.muted()))
            }
        }
        if(series.report.unseasoned.isNotEmpty()){
            content.addView(UiKit.text(this,if(ar)"حلقات دون موسم محدد" else "Episodes without a detected season",14f,Ds.muted(),true))
            series.report.unseasoned.forEach{ref->
                val file=series.episodes.firstOrNull{it.path==ref.path}
                if(file!=null){
                    content.addView(UiKit.text(this,"${file.path} • ${VodLibraryPresentation.format(file.name)} • ${insights.readable(file.size)}",10f,Ds.muted()))
                    content.addView(UiKit.button(this,ref.name){openVodFile(file)})
                }
            }
        }
        val scroll=ScrollView(this).apply{addView(content)}
        DialogThemes.builder(this).setTitle(series.report.title).setView(scroll).setPositiveButton(Tr.text(this,"done"),null).show()
    }

    private fun openVodFile(item:FileItem){
        when(val target=VodPlaybackTargetResolver.resolve(item,db.items(),activeUrl,connectionState==ConnectionState.CONNECTED)){
            is VodPlaybackTarget.Local->playItem(target.item)
            is VodPlaybackTarget.Remote->playRemote(target.entry)
            is VodPlaybackTarget.RequiresConnection->{
                val ar=LanguageManager.rtl(this)
                DialogThemes.builder(this).setTitle(if(ar)"الاتصال مطلوب" else "Connection required")
                    .setMessage(if(ar)"هذا الملف من فهرس OpenList المحفوظ. اتصل بالحساب المرتبط لفتح المسار الحقيقي." else "This file is from the saved OpenList index. Connect to the associated account to open its live path.")
                    .setNegativeButton(Tr.text(this,"cancel"),null)
                    .setPositiveButton(if(ar)"الحسابات" else "Accounts"){_,_->section=Sections.SOURCES;renderSection()}.show()
            }
        }
    }
    private fun moviesScreen(){
        val report=localVod()
        val ar=LanguageManager.rtl(this)
        val addedAtByPath=vodAddedAtByPath()
        val p=page(Tr.text(this,"movies"),"${report.movies.size} ${if(ar)"أفلام مصنفة" else "classified movies"} • ${report.unclassifiedVideos.size} ${if(ar)"فيديو غير مصنف" else "unclassified videos"}")
        p.addView(UiKit.button(this,if(remoteScanActive)"■  $remoteScanCount" else if(ar)"فحص مكتبة OpenList" else "Scan OpenList library",true){showRemoteScanModes()})
        p.addView(UiKit.text(this,if(ar)"يُصنف الفيلم عند وجود مجلد أفلام واضح أو سنة في الاسم. الملفات التي لا تكفي بياناتها للتصنيف تظهر منفصلة أدناه." else "Movies require a clear Movies/Films folder or a year in the filename. Files without enough evidence are shown separately below.",13f,Ds.muted()))
        var renderCards: (() -> Unit)? = null
        val search=EditText(this).apply{
            hint=if(ar)"ابحث باسم الفيلم أو المسار" else "Search movie name or path"
            setSingleLine();setText(movieSearchQuery);UiKit.styleInput(this)
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){movieSearchQuery=s?.toString().orEmpty();renderCards?.invoke()}
                override fun afterTextChanged(s:Editable?){}
            })
        }
        p.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(8)})
        val sort=Spinner(this).apply{
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,if(ar)listOf("الاسم","آخر تعديل","الحجم","الأحدث إضافة")else listOf("Name","Last modified","Size","Recently added"))
            setSelection(movieSort.ordinal)
            onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
                override fun onNothingSelected(parent:AdapterView<*>?){}
                override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){movieSort=VodLibrarySort.values()[position];renderCards?.invoke()}
            }
        }
        p.addView(sort,LinearLayout.LayoutParams(-1,dp(48)))
        p.addView(UiKit.text(this,if(ar)"الأحدث إضافة يستخدم تاريخ أول ظهور في الفهرس المحفوظ؛ العناصر بلا تاريخ معروف تظهر أخيرًا." else "Recently added uses the first-seen date in the saved index; items with no known date appear last.",11f,Ds.muted()))
        val grid=GridLayout(this).apply{columnCount=2;useDefaultMargins=true}
        p.addView(grid,LinearLayout.LayoutParams(-1,-2))
        p.addView(UiKit.text(this,if(ar)"فيديوهات غير مصنفة" else "Unclassified video files",16f,Ds.ink(),true).apply{setPadding(0,dp(14),0,dp(6))})
        val unclassifiedResults=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        p.addView(unclassifiedResults)
        renderCards = {
            grid.removeAllViews()
            unclassifiedResults.removeAllViews()
            val visible=VodLibraryPresentation.movies(report.movies,movieSearchQuery,movieSort,addedAtByPath)
            if(visible.isEmpty()){
                val empty=UiKit.text(this,if(ar)"لا توجد أفلام مطابقة. افحص المكتبة أو غيّر البحث." else "No matching movies. Scan the library or change your search.",14f,Ds.muted())
                grid.addView(empty,GridLayout.LayoutParams().apply{width=-1;height=-2;columnSpec=GridLayout.spec(0,2)})
            } else {
                visible.forEachIndexed{index,item->
                val card=UiKit.card(this).apply{setPadding(dp(12),dp(12),dp(12),dp(12))}
                card.addView(UiKit.text(this@MainActivity,"🎬",30f,Ds.teal(),true).apply{gravity=Gravity.CENTER})
                card.addView(UiKit.text(this@MainActivity,VodLibraryPresentation.title(item.name).ifBlank{item.name},15f,Ds.ink(),true).apply{maxLines=2})
                val year=VodLibraryPresentation.year(item.name)
                if(year!=null)card.addView(UiKit.text(this@MainActivity,year.toString(),12f,Ds.muted()))
                val quality=VodLibraryPresentation.quality(item.name)
                if(quality!=null)card.addView(UiKit.text(this@MainActivity,quality,11f,Ds.teal()))
                card.addView(UiKit.text(this@MainActivity,"${insights.readable(item.size)} • ${VodLibraryPresentation.format(item.name)}",12f,Ds.muted()))
                card.addView(UiKit.text(this@MainActivity,item.modified.ifBlank{if(ar)"تاريخ التعديل غير متاح" else "Modified date unavailable"},10f,Ds.muted()))
                card.addView(UiKit.text(this@MainActivity,if(ar)"مسجل في الفهرس" else "Indexed record",10f,Ds.muted()))
                card.setOnClickListener{showMovieDetails(item)}
                val params=GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(index%2,1f);rowSpec=GridLayout.spec(index/2);setMargins(dp(4),dp(4),dp(4),dp(4))}
                grid.addView(card,params)
                }
            }
            val unclassified=VodLibraryPresentation.movies(report.unclassifiedVideos,movieSearchQuery,movieSort,addedAtByPath)
            if(unclassified.isEmpty()){
                unclassifiedResults.addView(UiKit.text(this,if(ar)"لا توجد ملفات فيديو غير مصنفة مطابقة." else "No matching unclassified video files.",12f,Ds.muted()))
            }else unclassified.forEach{item->
                unclassifiedResults.addView(UiKit.button(this,"⚠  ${item.name} • ${insights.readable(item.size)}\n${item.path}"){openVodFile(item)})
            }
        }
        renderCards?.invoke()
        scroll(p)
    }

    private fun showMovieDetails(item:FileItem){
        val ar=LanguageManager.rtl(this)
        val year=VodLibraryPresentation.year(item.name)?.toString()?:if(ar)"غير متاح" else "Not available"
        val quality=VodLibraryPresentation.quality(item.name)?:if(ar)"غير متاحة" else "Not available"
        val local=db.items().any{it.uri==item.path}
        val availability=if(local)if(ar)"ملف محلي مفهرس" else "Indexed local file" else if(connectionState==ConnectionState.CONNECTED)if(ar)"سجل OpenList مفهرس؛ لم يتم فحص وجود الملف مباشرة" else "OpenList index record; file existence not live-checked" else if(ar)"سجل محفوظ فقط؛ يلزم الاتصال للتحقق من وجود الملف" else "Saved index only; connect to verify live availability"
        val message=buildString{
            append("${if(ar)"العنوان" else "Title"}: ${VodLibraryPresentation.title(item.name)}")
            append("\n${if(ar)"السنة" else "Year"}: $year")
            append("\n${if(ar)"المسار" else "Path"}: ${item.path}")
            append("\n${if(ar)"الحجم" else "Size"}: ${insights.readable(item.size)}")
            append("\n${if(ar)"الصيغة" else "Format"}: ${VodLibraryPresentation.format(item.name)}")
            append("\n${if(ar)"الجودة المستخرجة من الاسم" else "Quality parsed from filename"}: $quality")
            append("\n${if(ar)"آخر تعديل" else "Last modified"}: ${item.modified.ifBlank{if(ar)"غير متاح" else "Unavailable"}}")
            append("\n${if(ar)"التوفر" else "Availability"}: $availability")
        }
        DialogThemes.builder(this).setTitle(VodLibraryPresentation.title(item.name)).setMessage(message)
            .setNegativeButton(Tr.text(this,"cancel"),null)
            .setPositiveButton(if(ar)"فتح / تشغيل" else "Open / Play"){_,_->openVodFile(item)}.show()
    }
    private fun analyticsScreen(){
        val ar=LanguageManager.rtl(this)
        val generation=analyticsRequestGate.begin()
        val loading=page(if(ar)"التحليلات" else "Analytics",if(ar)"جارٍ تحميل ملخص الفهارس المحفوظة في الخلفية…" else "Loading saved index summaries in the background…")
        loading.addView(UiKit.text(this,if(ar)"لن تتوقف الواجهة أثناء قراءة الفهارس الكبيرة وتحليلها." else "The interface remains responsive while large indexes are read and analyzed.",13f,Ds.muted()))
        scroll(loading)
        Thread({
            try{
                val profiles=accountsRepo.all()
                val local=db.items()
                val cloud=profiles.flatMap{profile->db.remoteInventory(profile.baseUrl).map{profile to it}}
                val counts=AnalyticsSnapshotBuilder.build(
                    localItems=local,
                    cloudItems=cloud.map{(profile,item)->AnalyticsCloudFile(profile.baseUrl,item.name,item.isDirectory,item.size,item.path)},
                    mimeForName=::mimeFor
                )
                val duplicateCandidates=DuplicateManager().remoteGroups(cloud).sumOf{(it.items.size-1).coerceAtLeast(0)}
                val largestFiles=AnalyticsLargestFiles.top(local,cloud.map{(profile,item)->profile.name to AnalyticsCloudFile(profile.baseUrl,item.name,item.isDirectory,item.size,item.path)})
                val records=local.map{AnalyticsFileRecord("Device",it.name,it.uri,it.size,it.mime,it.modified,false)}+cloud.map{(profile,item)->AnalyticsFileRecord(profile.name,item.name,item.path,item.size,mimeFor(item.name),AnalyticsDashboardBuilder.parseModified(item.modified),item.isDirectory)}
                val snapshot=AnalyticsSnapshot(
                    profiles=profiles,
                    files=counts.files,
                    folders=counts.folders,
                    localFileCount=counts.localFileCount,
                    cloudEntryCount=counts.cloudEntryCount,
                    totalBytes=counts.totalBytes,
                    duplicateCandidates=duplicateCandidates,
                    videoCount=counts.videoCount,
                    audioCount=counts.audioCount,
                    imageCount=counts.imageCount,
                    documentCount=counts.documentCount,
                    otherCount=counts.otherCount,
                    accountFileCounts=profiles.map{profile->profile to cloud.count{it.first.baseUrl==profile.baseUrl&&!it.second.isDirectory}},
                    largestFiles=largestFiles,
                    records=records,
                    generatedAt=System.currentTimeMillis(),
                    tasks=db.tasks(),
                    scanSummaries=profiles.map{profile->profile.name to (db.lastScan(profile.baseUrl)?.split('|')?.getOrNull(2)?:if(ar)"لم يُفحص بعد" else "Not scanned")}
                )
                runOnUiThread{
                    if(!isFinishing&&section==Sections.ANALYTICS&&analyticsRequestGate.isCurrent(generation)){
                        renderAnalyticsContent(snapshot)
                    }
                }
            }catch(error:Exception){
                AppLog.error("analytics load",error)
                runOnUiThread{
                    if(!isFinishing&&section==Sections.ANALYTICS&&analyticsRequestGate.isCurrent(generation)){
                        val failed=page(if(ar)"تعذر تحميل التحليلات" else "Analytics unavailable")
                        failed.addView(UiKit.text(this,error.message?:if(ar)"حدث خطأ أثناء قراءة الفهرس." else "The index could not be read.",13f,Ds.muted()))
                        failed.addView(UiKit.button(this,if(ar)"إعادة المحاولة" else "Retry"){renderSection()})
                        AnalyticsPageHost.replace(body){scroll(failed)}
                    }
                }
            }
        },"samavod-analytics-load").start()
    }

    /**
     * Filtering, grouping, sorting and aggregation can be expensive for large OpenList
     * inventories. Keep all of that work off the main thread and only render the latest
     * request for the currently visible Analytics screen.
     */
    private fun renderAnalyticsContent(snapshot:AnalyticsSnapshot){
        val generation=analyticsRequestGate.begin()
        val filterSnapshot=analyticsFilter.copy()
        val periodDays=analyticsPeriodDays
        Thread({
            try{
                val filtered=AnalyticsDashboardBuilder.filter(snapshot.records,filterSnapshot)
                val summary=AnalyticsDashboardBuilder.summarize(filtered)
                val activity=AnalyticsDashboardBuilder.recentOperationActivity(snapshot.tasks,snapshot.generatedAt)
                runOnUiThread{
                    if(!isFinishing&&section==Sections.ANALYTICS&&analyticsRequestGate.isCurrent(generation)){
                        renderAnalyticsContent(snapshot,filterSnapshot,periodDays,summary,activity)
                    }
                }
            }catch(error:Exception){
                AppLog.error("analytics aggregation",error)
                runOnUiThread{
                    if(!isFinishing&&section==Sections.ANALYTICS&&analyticsRequestGate.isCurrent(generation)){
                        val failed=page(if(LanguageManager.rtl(this))"تعذر تحليل البيانات" else "Analytics unavailable")
                        failed.addView(UiKit.text(this,error.message?:if(LanguageManager.rtl(this))"تعذر تحليل الفهرس." else "The index could not be analyzed.",13f,Ds.muted()))
                        failed.addView(UiKit.button(this,if(LanguageManager.rtl(this))"إعادة المحاولة" else "Retry"){renderAnalyticsContent(snapshot)})
                        AnalyticsPageHost.replace(body){scroll(failed)}
                    }
                }
            }
        },"samavod-analytics-aggregate").start()
    }

    private fun renderAnalyticsContent(
        snapshot:AnalyticsSnapshot,
        filterSnapshot:AnalyticsFilter,
        periodDays:Int,
        summary:AnalyticsFilteredSummary,
        activity:List<AnalyticsActivityDay>
    ){
        val ar=LanguageManager.rtl(this)
        val p=page(if(ar)"التحليلات" else "Analytics",if(ar)"ملخص مبني على الفهارس المحفوظة على هذا الجهاز." else "A view of indexes saved on this device.")
        val activeFilters=buildList{
            filterSnapshot.account?.let{add(it)}
            filterSnapshot.type?.let{add(if(ar)when(it){"video"->"فيديو";"audio"->"صوت";"image"->"صور";"document"->"مستندات";"archive"->"أرشيف";"folder"->"مجلدات";else->"أخرى"}else it)}
            if(filterSnapshot.pathQuery.isNotBlank())add(filterSnapshot.pathQuery)
            if(periodDays>0)add(if(ar)"آخر $periodDays يوم" else "Last $periodDays days")
        }.joinToString(" • ").ifBlank{if(ar)"بدون فلاتر" else "No filters"}
        val filterCard=UiKit.card(this)
        filterCard.addView(UiKit.text(this,if(ar)"تصفية التحليلات" else "Analytics filters",16f,Ds.ink(),true))
        filterCard.addView(UiKit.text(this,activeFilters,12f,Ds.muted()))
        filterCard.addView(UiKit.button(this,if(ar)"تعديل الفلاتر" else "Edit filters"){showAnalyticsFilters(snapshot)})
        addCard(p,filterCard)

        val overview=UiKit.card(this)
        overview.addView(UiKit.text(this,if(ar)"ملخص المكتبة" else "Library overview",18f,Ds.ink(),true))
        overview.addView(UiKit.text(this,"${summary.files} ${if(ar)"ملف" else "files"}  •  ${summary.folders} ${if(ar)"مجلد" else "folders"}  •  ${insights.readable(summary.totalBytes)}",14f,Ds.teal(),true))
        overview.addView(UiKit.text(this,"${if(ar)"الحسابات" else "Accounts"}: ${summary.accountCounts.size}  •  ${if(ar)"التكرارات المحتملة" else "Duplicate candidates"}: ${snapshot.duplicateCandidates}",12f,Ds.muted()))
        overview.addView(UiKit.text(this,"${if(ar)"آخر تحديث" else "Last updated"}: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(snapshot.generatedAt))}",11f,Ds.muted()))
        addCard(p,overview)

        val typeLabels=mapOf("video" to if(ar)"فيديو" else "Video","audio" to if(ar)"صوت" else "Audio","image" to if(ar)"صور" else "Images","document" to if(ar)"مستندات" else "Documents","archive" to if(ar)"أرشيف" else "Archives","other" to if(ar)"أخرى" else "Other")
        val types=UiKit.card(this)
        types.addView(UiKit.text(this,if(ar)"توزيع أنواع الملفات" else "File type distribution",18f,Ds.ink(),true))
        summary.byType.forEach{row->analyticsBar(types,typeLabels[row.key]?:row.key,row.count,summary.files,Ds.teal())}
        addCard(p,types)

        val sizes=UiKit.card(this)
        sizes.addView(UiKit.text(this,if(ar)"توزيع أحجام الملفات" else "File size distribution",18f,Ds.ink(),true))
        val sizeLabels=mapOf("under_10_mb" to if(ar)"أقل من 10 MB" else "Under 10 MB","10_to_100_mb" to "10–100 MB","100_mb_to_1_gb" to "100 MB–1 GB","1_gb_plus" to if(ar)"1 GB فأكثر" else "1 GB and above")
        summary.bySize.forEach{row->
            analyticsBar(sizes,sizeLabels[row.key]?:row.key,row.count,summary.files,Ds.BRAND)
            sizes.addView(UiKit.text(this,insights.readable(row.bytes),11f,Ds.muted()))
        }
        addCard(p,sizes)

        val accountCard=UiKit.card(this)
        accountCard.addView(UiKit.text(this,if(ar)"حسب الحساب" else "By account",18f,Ds.ink(),true))
        if(summary.accountCounts.isEmpty())accountCard.addView(UiKit.text(this,if(ar)"لا توجد ملفات مطابقة للفلاتر." else "No files match the selected filters.",13f,Ds.muted()))
        else summary.accountCounts.forEach{(account,count)->analyticsBar(accountCard,account,count,summary.files,Ds.BRAND)}
        addCard(p,accountCard)

        val largestCard=UiKit.card(this)
        largestCard.addView(UiKit.text(this,if(ar)"أكبر الملفات المطابقة" else "Largest matching files",18f,Ds.ink(),true))
        if(summary.largestFiles.isEmpty())largestCard.addView(UiKit.text(this,if(ar)"لا توجد ملفات مفهرسة لعرضها." else "No indexed files to rank.",13f,Ds.muted()))
        else summary.largestFiles.forEachIndexed{index,item->
            largestCard.addView(UiKit.text(this,"${index+1}. ${item.name}",13f,Ds.ink(),true))
            largestCard.addView(UiKit.text(this,"${item.account} • ${insights.readable(item.size)}\\n${item.path}",11f,Ds.muted()).apply{maxLines=2;setEllipsize(android.text.TextUtils.TruncateAt.END)})
        }
        addCard(p,largestCard)

        val opCard=UiKit.card(this)
        opCard.addView(UiKit.text(this,if(ar)"حالة العمليات" else "Operation status",18f,Ds.ink(),true))
        listOf("Running","Waiting","Paused","Completed","Failed","Cancelled").forEach{state->
            val count=snapshot.tasks.count{it.status==state}
            if(count>0)analyticsBar(opCard,if(ar)when(state){"Running"->"قيد التنفيذ";"Waiting"->"بانتظار";"Paused"->"متوقفة مؤقتًا";"Completed"->"مكتملة";"Failed"->"فاشلة";else->"ملغاة"}else state,count,snapshot.tasks.size,if(state=="Failed")Ds.RED else if(state=="Completed")Ds.teal() else Ds.BRAND)
        }
        if(snapshot.tasks.isEmpty())opCard.addView(UiKit.text(this,if(ar)"لا توجد عمليات مسجلة." else "No recorded operations.",13f,Ds.muted()))
        addCard(p,opCard)

        val activityCard=UiKit.card(this)
        activityCard.addView(UiKit.text(this,if(ar)"نشاط العمليات — آخر 7 أيام" else "Operation activity — last 7 days",18f,Ds.ink(),true))
        if(activity.isEmpty())activityCard.addView(UiKit.text(this,if(ar)"لا يوجد سجل عمليات حديث كافٍ لعرض اتجاه زمني." else "No recent operation history is available for a time trend.",13f,Ds.muted()))
        else activity.forEach{day->analyticsBar(activityCard,day.label,day.count,activity.maxOf{it.count}.coerceAtLeast(1),Ds.teal())}
        addCard(p,activityCard)

        val indexCard=UiKit.card(this)
        indexCard.addView(UiKit.text(this,if(ar)"الفهرسة" else "Index coverage",18f,Ds.ink(),true))
        indexCard.addView(UiKit.text(this,"${if(ar)"ملفات الجهاز" else "Device files"}: ${snapshot.localFileCount}  •  ${if(ar)"عناصر OpenList المفهرسة" else "Indexed OpenList entries"}: ${snapshot.cloudEntryCount}",13f,Ds.muted()))
        snapshot.scanSummaries.forEach{(name,status)->indexCard.addView(UiKit.text(this,"$name: $status",12f,Ds.teal()))}
        addCard(p,indexCard)
        AnalyticsPageHost.replace(body){scroll(p)}
    }

    private fun showAnalyticsFilters(snapshot:AnalyticsSnapshot){
        val ar=LanguageManager.rtl(this)
        val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(8),dp(18),dp(4))}
        fun addLabel(value:String){panel.addView(UiKit.text(this,value,13f,Ds.muted()).apply{setPadding(0,dp(8),0,dp(3))})}
        val accounts=listOf(if(ar)"كل الحسابات" else "All accounts")+snapshot.records.map{it.account}.distinct().sorted()
        val accountSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,accounts)}
        accountSpinner.setSelection(analyticsFilter.account?.let{accounts.indexOf(it).coerceAtLeast(0)}?:0)
        addLabel(if(ar)"الحساب" else "Account");panel.addView(accountSpinner)
        val typeKeys=listOf("all","video","audio","image","document","archive","other","folder")
        val typeLabels=if(ar)listOf("كل الأنواع","فيديو","صوت","صور","مستندات","أرشيف","أخرى","مجلدات")else listOf("All types","Video","Audio","Images","Documents","Archives","Other","Folders")
        val typeSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,typeLabels)}
        typeSpinner.setSelection(typeKeys.indexOf(analyticsFilter.type?: "all").coerceAtLeast(0))
        addLabel(if(ar)"نوع العنصر" else "Item type");panel.addView(typeSpinner)
        val periods=listOf(0,7,30,90)
        val periodLabels=if(ar)listOf("كل الفترات","آخر 7 أيام","آخر 30 يوماً","آخر 90 يوماً")else listOf("All time","Last 7 days","Last 30 days","Last 90 days")
        val periodSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,periodLabels)}
        periodSpinner.setSelection(periods.indexOf(analyticsPeriodDays).coerceAtLeast(0))
        addLabel(if(ar)"الفترة حسب تاريخ تعديل الملف" else "Period by file modification date");panel.addView(periodSpinner)
        val pathInput=EditText(this).apply{hint=if(ar)"تصفية حسب المسار أو الاسم" else "Filter by path or name";setSingleLine();setText(analyticsFilter.pathQuery);UiKit.styleInput(this)}
        addLabel(if(ar)"المسار أو الاسم" else "Path or name");panel.addView(pathInput)
        DialogThemes.builder(this).setTitle(if(ar)"فلاتر التحليلات" else "Analytics filters").setView(panel)
            .setNegativeButton(Tr.text(this,"cancel"),null)
            .setNeutralButton(if(ar)"مسح الفلاتر" else "Clear filters"){_,_->analyticsFilter=AnalyticsFilter();analyticsPeriodDays=0;renderAnalyticsContent(snapshot)}
            .setPositiveButton(Tr.text(this,"apply")){_,_->
                val accountIndex=accountSpinner.selectedItemPosition
                val typeIndex=typeSpinner.selectedItemPosition
                analyticsPeriodDays=periods[periodSpinner.selectedItemPosition.coerceIn(periods.indices)]
                analyticsFilter=AnalyticsFilter(
                    account=accounts.getOrNull(accountIndex)?.takeIf{accountIndex>0},
                    type=typeKeys[typeIndex.coerceIn(typeKeys.indices)].takeIf{it!="all"},
                    pathQuery=pathInput.text.toString(),
                    modifiedAfterMillis=if(analyticsPeriodDays>0)System.currentTimeMillis()-analyticsPeriodDays*24L*60*60*1000 else null
                )
                renderAnalyticsContent(snapshot)
            }.show()
    }
    private fun analyticsBar(parent:LinearLayout,label:String,count:Int,total:Int,color:Int){val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};row.addView(UiKit.text(this,label,13f,Ds.ink()),LinearLayout.LayoutParams(0,-2,1f));row.addView(UiKit.text(this,count.toString(),13f,Ds.teal(),true));parent.addView(row);val track=android.widget.FrameLayout(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.subtle());cornerRadius=dp(5).toFloat()}};val ratio=if(total>0)count.toFloat()/total else 0f;val fill=View(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(5).toFloat()}};track.addView(fill,android.widget.FrameLayout.LayoutParams(0,dp(7)));track.addOnLayoutChangeListener{view,_,_,_,_,_,_,_,_->val lp=fill.layoutParams as android.widget.FrameLayout.LayoutParams;lp.width=(view.width*ratio.coerceIn(0f,1f)).toInt().coerceAtLeast(if(count>0)dp(4)else 0);fill.layoutParams=lp};parent.addView(track,LinearLayout.LayoutParams(-1,dp(7)).apply{topMargin=dp(5);bottomMargin=dp(10)})}
    private fun favoritesScreen(){
        val ar=LanguageManager.rtl(this)
        val p=page(Tr.text(this,"favorites"))
        val search=EditText(this).apply{hint=if(ar)"ابحث في المفضلة" else "Search favorites";setSingleLine();UiKit.styleInput(this)}
        p.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(8)})
        var sortMode=FavoriteSort.Mode.NAME_ASC
        var refreshRows:(()->Unit)?=null
        val results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val sort=UiKit.button(this,""){sortMode=FavoriteSort.next(sortMode);refreshRows?.invoke()}
        p.addView(sort);p.addView(results)
        fun renderRows(){
            sort.text=FavoriteSort.label(sortMode,ar)
            results.removeAllViews()
            val query=search.text.toString().trim()
            val rows=db.favoriteEntries().filter{it.label.contains(query,true)||it.path.contains(query,true)||it.account.contains(query,true)}
            val sorted=FavoriteSort.sorted(rows,sortMode,System.currentTimeMillis())
            sorted.forEach{favorite->
                val profile=accountsRepo.all().firstOrNull{it.baseUrl==favorite.account}
                val entry=UiKit.button(this,"★  ${favorite.label}\n${profile?.name?:favorite.account}  •  ${favorite.path}"){
                    if(profile!=null){if(favorite.kind=="file")openRecentFile(profile,favorite.path)else connect(profile,false,favorite.path)}
                    else Toast.makeText(this,if(ar)"الحساب غير متاح؛ يمكنك إزالة هذه المفضلة." else "Account unavailable; you can remove this favorite.",Toast.LENGTH_LONG).show()
                }
                entry.setOnLongClickListener{DialogThemes.builder(this).setMessage(if(ar)"إزالة ${favorite.label} من المفضلة؟" else "Remove ${favorite.label} from favorites?").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"إزالة" else "Remove"){_,_->db.removeFavorite(favorite.account,favorite.path);renderRows()}.show();true}
                results.addView(entry)
            }
            if(sorted.isEmpty())results.addView(UiKit.text(this,if(ar)if(query.isBlank())"لا توجد مفضلات بعد." else "لا توجد نتائج." else if(query.isBlank())"No favorites yet." else "No results.",14f,Ds.muted()))
        }
        refreshRows={renderRows()}
        search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){renderRows()};override fun afterTextChanged(s:Editable?){}})
        renderRows();scroll(p)
    }
    /**
     * UI-only seam for the unavailable remote-path dialog. Keeping the dialog separate
     * lets tests verify that dismissing it preserves history and each removal action
     * affects only its own local record.
     */
    private fun showRecentFileUnavailableDialog(accountUrl:String,path:String){
        val ar=LanguageManager.rtl(this)
        DialogThemes.builder(this).setTitle(if(ar)"تعذر الوصول إلى الملف" else "File unavailable")
            .setMessage((if(ar)"لم نتمكن من فتح هذا المسار: " else "Could not open this path: ")+path+"\n"+(if(ar)"قد يكون الملف نُقل أو حُذف، أو قد تكون هناك مشكلة اتصال أو صلاحيات. لم نحذف السجل تلقائياً." else "The file may have been moved or deleted, or the server connection/permissions may be unavailable. The history entry was not removed automatically."))
            .setNegativeButton(Tr.text(this,"done"),null)
            .setNeutralButton(if(ar)"إزالة من المفضلة" else "Remove favorite"){_,_->db.removeFavorite(accountUrl,path);if(section==Sections.FAVORITES)renderSection()}
            .setPositiveButton(if(ar)"إزالة من السجل" else "Remove from history"){_,_->db.removeRecentFile(accountUrl,path);if(section==Sections.RECENT)renderSection()}
            .show()
    }

    private fun openRecentFile(profile:AccountProfile,path:String){
        Thread{try{val client=OpenListApi(ConnectionConfig(profile.baseUrl,accountsRepo.token(profile)));val details=OpenListRepository(client,cache,profile.baseUrl).details(path);val item=when(details){is ApiResult.Success->details.value.item;is ApiResult.Failure->throw IllegalStateException(details.message);else->throw IllegalStateException("File details are unavailable")};if(item.isDirectory){runOnUiThread{connect(profile,false,path)};return@Thread};val link=item.rawUrl?:client.resolveDownload(path);db.addRecentFile(profile.baseUrl,path,item.name,mimeFor(item.name));runOnUiThread{try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(link),mimeFor(item.name)))}catch(e:Exception){copyText(link);Toast.makeText(this,if(LanguageManager.rtl(this))"نسخنا الرابط؛ لا يوجد تطبيق مناسب لفتح الملف." else "Link copied; no compatible app could open it.",Toast.LENGTH_LONG).show()}}}catch(e:Exception){runOnUiThread{
            showRecentFileUnavailableDialog(profile.baseUrl,path)
        }}}.start()
    }
    private fun recentScreen(){
        val ar=LanguageManager.rtl(this)
        val p=page(Tr.text(this,"recent"))
        p.addView(UiKit.button(this,if(ar)"مسح سجل آخر الملفات والمجلدات" else "Clear recent history"){confirmClearRecentHistory(ar)})
        val search=EditText(this).apply{hint=if(ar)"ابحث في السجل" else "Search history";setSingleLine();UiKit.styleInput(this)}
        p.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{topMargin=dp(8);bottomMargin=dp(10)})
        val results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};p.addView(results)
        fun renderRows(){
            results.removeAllViews()
            val query=search.text.toString().trim()
            val folders=db.recent().filter{it.second.contains(query,true)||it.first.contains(query,true)}
            results.addView(UiKit.text(this,if(ar)"المجلدات الأخيرة" else "Recent folders",17f,Ds.ink(),true))
            folders.forEach{(account,path,time)->
                val profile=accountsRepo.all().firstOrNull{it.baseUrl==account}
                results.addView(UiKit.button(this,"📁  $path\n${profile?.name?:account}  •  ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(time))}"){profile?.let{connect(it,false,path)}?:Toast.makeText(this,if(ar)"الحساب غير متاح؛ ربما حُذف." else "Account unavailable; it may have been removed.",Toast.LENGTH_LONG).show()})
            }
            results.addView(UiKit.text(this,if(ar)"الملفات الأخيرة" else "Recent files",17f,Ds.ink(),true).apply{setPadding(0,dp(12),0,dp(4))})
            val files=db.recentFileEntries().filter{it.label.contains(query,true)||it.path.contains(query,true)||it.account.contains(query,true)}
            files.forEach{entry->
                val profile=accountsRepo.all().firstOrNull{it.baseUrl==entry.account}
                val kind=when{entry.kind=="folder"->if(ar)"مجلد" else "Folder";entry.kind.startsWith("video/")->if(ar)"فيديو" else "Video";entry.kind.startsWith("audio/")->if(ar)"صوت" else "Audio";entry.kind.startsWith("image/")->if(ar)"صورة" else "Image";entry.kind=="application/pdf"->"PDF";entry.kind=="text/plain"->if(ar)"نص" else "Text";else->if(ar)"ملف" else "File"}
                val row=UiKit.button(this,"▶  ${entry.label} • $kind\n${profile?.name?:entry.account}  •  ${entry.path}\n${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(entry.opened))}"){
                    if(profile!=null)openRecentFile(profile,entry.path) else Toast.makeText(this,if(ar)"الحساب غير متاح؛ ربما نُقل الملف أو حُذف." else "Account unavailable; the file may have moved or been deleted.",Toast.LENGTH_LONG).show()
                }
                row.setOnLongClickListener{DialogThemes.builder(this).setMessage(if(ar)"إزالة ${entry.label} من السجل؟" else "Remove ${entry.label} from history?").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"إزالة" else "Remove"){_,_->db.removeRecentFile(entry.account,entry.path);renderRows()}.show();true}
                results.addView(row)
            }
            if(folders.isEmpty()&&files.isEmpty())results.addView(UiKit.text(this,if(ar)if(query.isBlank())"لا توجد عناصر حديثة." else "لا توجد نتائج." else if(query.isBlank())"No recent items." else "No results.",14f,Ds.muted()))
        }
        search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){renderRows()};override fun afterTextChanged(s:Editable?){}})
        renderRows();scroll(p)
    }
    private fun offlineIndex(){
        val ar=LanguageManager.rtl(this)
        val profiles=accountsRepo.all()
        val p=page(if(ar)"الفهرس دون اتصال" else "Offline index",if(ar)"تصفح البيانات الوصفية المحفوظة محلياً دون تنزيل محتوى الملفات." else "Browse locally saved metadata without downloading file contents.")
        val total=profiles.sumOf{db.remoteCount(it.baseUrl)}
        val folders=db.remoteFolderCount()
        val files=total-folders
        val last=profiles.mapNotNull{profile->db.lastSuccessfulIndexedScan(profile.baseUrl)?.let{profile to it.first}}.maxByOrNull{it.second}
        val summary=UiKit.card(this)
        summary.addView(UiKit.text(this,if(ar)"ملخص الفهرس المحلي" else "Local index summary",18f,Ds.ink(),true))
        summary.addView(UiKit.text(this,"${if(ar)"الملفات" else "Files"}: $files  •  ${if(ar)"المجلدات" else "Folders"}: $folders  •  ${if(ar)"الحسابات" else "Accounts"}: ${profiles.size}",14f,Ds.teal(),true))
        summary.addView(UiKit.text(this,if(last!=null)"${if(ar)"آخر حساب تمت مزامنته" else "Last synced account"}: ${last.first.name} • ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(last.second))}" else if(ar)"لم تتم مزامنة أي حساب بعد." else "No account has been indexed yet.",12f,Ds.muted()))
        summary.addView(UiKit.text(this,if(ar)"الفهرس يحفظ الاسم والمسار والحجم والامتداد والتاريخ والحساب فقط؛ لا ينزّل الفيديوهات أو الملفات." else "The index stores name, path, size, extension, date and account only. It does not download videos or files.",12f,Ds.muted()))
        summary.addView(UiKit.button(this,if(ar)"تحديث الفهرس" else "Refresh index",true){if(connectionState==ConnectionState.CONNECTED)showRemoteScanModes()else{section=Sections.SOURCES;renderSection()}})
        addCard(p,summary)
        profiles.forEach{profile->
            val latestAttempt=db.lastIndexedScan(profile.baseUrl)?.split('|')
            val latestStatus=latestAttempt?.getOrNull(3)
            val successful=db.hasSuccessfulIndexedScan(profile.baseUrl)
            val lastSuccessful=db.lastSuccessfulIndexedScan(profile.baseUrl)
            val hasActiveScan=db.hasActiveScan(profile.baseUrl)
            val isConnected=if(profile.baseUrl!=activeUrl)null else when(connectionState){ConnectionState.CONNECTED->true;ConnectionState.OFFLINE,ConnectionState.ERROR->false;else->null}
            val state=OfflineIndexFreshnessPolicy.resolve(db.remoteCount(profile.baseUrl),latestStatus,successful,isConnected)
            val stateLabel=when(state){
                OfflineIndexState.EMPTY->if(ar)"فارغ • لا توجد عناصر مفهرسة" else "Empty • no indexed entries"
                OfflineIndexState.INDEXING->if(ar)"جارٍ فهرسة البيانات" else "Indexing"
                OfflineIndexState.UP_TO_DATE->if(ar)"آخر فحص مكتمل" else "Up to date • latest scan completed"
                OfflineIndexState.OUTDATED->if(ar)"قديم • تم الاحتفاظ بآخر فهرس ناجح" else "Outdated • previous index retained"
                OfflineIndexState.SYNC_FAILED->if(ar)"فشلت المزامنة • لا يوجد فهرس ناجح" else "Sync failed • no successful index"
                OfflineIndexState.OFFLINE->if(ar)"غير متصل • يعرض الفهرس المحفوظ" else "Offline • showing saved index"
            }
            val color=when(state){OfflineIndexState.UP_TO_DATE->Ds.success();OfflineIndexState.SYNC_FAILED->Ds.RED;OfflineIndexState.OUTDATED,OfflineIndexState.OFFLINE->Ds.BRAND;else->Ds.teal()}
            val stateCard=UiKit.card(this)
            stateCard.addView(UiKit.text(this,profile.name,15f,Ds.ink(),true))
            stateCard.addView(UiKit.text(this,stateLabel,13f,color,true))
            stateCard.addView(UiKit.text(this,"${if(ar)"العناصر المفهرسة" else "Indexed entries"}: ${db.remoteCount(profile.baseUrl)}",11f,Ds.muted()))
            if(lastSuccessful!=null)stateCard.addView(UiKit.text(this,"${if(ar)"آخر مزامنة ناجحة" else "Last successful sync"}: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastSuccessful.first))} • ${lastSuccessful.second}",11f,Ds.muted()))
            else stateCard.addView(UiKit.text(this,if(ar)"لا توجد مزامنة ناجحة محفوظة لهذا الحساب." else "No successful indexed sync is recorded for this account.",11f,Ds.muted()))
            if(latestAttempt!=null){
                val attemptTime=latestAttempt.getOrNull(1)?.toLongOrNull()
                if(attemptTime!=null&&attemptTime>0L)stateCard.addView(UiKit.text(this,"${if(ar)"آخر محاولة" else "Latest attempt"}: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(attemptTime))} • ${latestStatus.orEmpty()}",10f,Ds.muted()))
            }
            if(state in setOf(OfflineIndexState.OUTDATED,OfflineIndexState.SYNC_FAILED,OfflineIndexState.OFFLINE))stateCard.addView(UiKit.text(this,if(ar)"تنبيه: نتائج البحث تعكس آخر فهرس محفوظ وقد لا تطابق الحالة الحالية للخادم." else "Warning: search results reflect the saved index and may not match the current server state.",11f,Ds.BRAND))
            if(!hasActiveScan)stateCard.addView(UiKit.button(this,if(ar)"حذف الفهرس المحلي" else "Delete local index"){themedDialog(DialogThemes.builder(this).setMessage(if(ar)"حذف البيانات الوصفية وسجل فحوصات الفهرس لهذا الحساب؟" else "Delete this account's indexed metadata and scan history?").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"حذف" else "Delete"){_,_->try{db.clearRemoteIndex(profile.baseUrl);renderSection()}catch(error:IllegalStateException){Toast.makeText(this,if(ar)"لا يمكن حذف الفهرس أثناء فحص جارٍ." else "The index cannot be deleted while a scan is active.",Toast.LENGTH_LONG).show();renderSection()}}).show()})
            else stateCard.addView(UiKit.text(this,if(ar)"لا يمكن حذف الفهرس أثناء فحص جارٍ." else "Index deletion is unavailable while a scan is active.",11f,Ds.BRAND))
            addCard(p,stateCard)
        }
        p.addView(UiKit.text(this,if(ar)"نتائج البحث محصورة بالبيانات التي تمت مزامنتها؛ قد لا تعكس أحدث حالة للخادم." else "Search is limited to synchronized metadata and may not reflect the latest server state.",11f,Ds.muted()))
        val search=EditText(this).apply{hint=if(ar)"ابحث في الفهرس المحفوظ" else "Search indexed metadata";setSingleLine();setText(offlineIndexQuery);UiKit.styleInput(this);addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){offlineIndexQuery=s?.toString().orEmpty()};override fun afterTextChanged(s:Editable?){}});setOnEditorActionListener{_,_,_->renderSection();true}}
        p.addView(search,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(10)})
        val results=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        p.addView(results)
        scroll(p)
        Thread{
            try{
                val all=profiles.flatMap{profile->db.remoteInventory(profile.baseUrl).map{profile to it}}
                val entries=OfflineIndexSearch.filter(all,offlineIndexQuery)
                runOnUiThread{
                    if(isFinishing||section!=Sections.OFFLINE_INDEX)return@runOnUiThread
                    results.removeAllViews()
                    if(entries.isEmpty())results.addView(UiKit.text(this,if(ar)"لا توجد نتائج في الفهرس المحلي. اتصل بحساب وشغّل فحصاً أولاً." else "No indexed results. Connect an account and run a scan first.",14f,Ds.muted()))
                    entries.forEach{(account,item)->
                        val row=UiKit.card(this);row.setPadding(dp(12),dp(9),dp(12),dp(9))
                        row.addView(UiKit.text(this,"${if(item.isDirectory)"📁" else "▤"}  ${item.name}",14f,Ds.ink(),true).apply{maxLines=2})
                        row.addView(UiKit.text(this,"${account.name} • ${item.path}",11f,Ds.muted()).apply{maxLines=2})
                        row.addView(UiKit.text(this,"${if(item.isDirectory)if(ar)"مجلد" else "Folder" else insights.readable(item.size)} • ${item.modified}",11f,Ds.teal()))
                        row.setOnClickListener{if(connectionState==ConnectionState.CONNECTED&&activeUrl==account.baseUrl)remoteDetails(RemoteEntry(item.name,item.path,item.isDirectory,item.size,item.modified,hash=item.hash))else Toast.makeText(this,if(ar)"هذه بيانات فهرس محفوظة؛ اتصل بالحساب لفتح العنصر." else "Saved metadata only; connect to open this item.",Toast.LENGTH_LONG).show()}
                        addCard(results,row)
                    }
                    if(all.size>entries.size)results.addView(UiKit.text(this,if(ar)"يتم عرض أول ${entries.size} عنصر لتقليل استهلاك الذاكرة. استخدم البحث لتضييق النتائج." else "Showing the first ${entries.size} entries to limit memory use. Search to narrow results.",11f,Ds.muted()))
                }
            }catch(error:Exception){runOnUiThread{if(section==Sections.OFFLINE_INDEX){results.removeAllViews();results.addView(UiKit.text(this,error.message?:Tr.text(this,"error"),13f,Ds.RED))}}}
        }.start()
    }

    private fun scanCenter(){
        val ar=LanguageManager.rtl(this);val p=page(if(ar)"الفحص والنسخ الاحتياطي" else "Scan & backup",if(ar)"افحص مكتبتك واحفظ الفهرس للعودة إليه لاحقاً." else "Scan your library and keep a backup of its index.")
        val profiles=accountsRepo.all();val indexed=profiles.sumOf{db.remoteCount(it.baseUrl)};val folders=db.remoteFolderCount();val files=db.remoteFileCount();val scanErrors=db.scanHistory().count{it.split('|').getOrNull(4) in setOf("Failed","Completed With Errors")};val stats=UiKit.card(this);stats.addView(UiKit.text(this,if(ar)"ملخص الفهرسة" else "Index overview",18f,Ds.ink(),true));stats.addView(UiKit.text(this,"${if(ar)"الحسابات النشطة" else "Active accounts"}: ${profiles.count{it.active}} / ${profiles.size}     •     ${if(ar)"الحسابات المفهرسة" else "Indexed accounts"}: ${profiles.count{db.remoteCount(it.baseUrl)>0}}",13f,Ds.teal(),true));stats.addView(UiKit.text(this,"${if(ar)"الملفات" else "Files"}: $files     •     ${if(ar)"المجلدات" else "Folders"}: $folders     •     ${if(ar)"الأخطاء الأخيرة" else "Recent scan errors"}: $scanErrors",13f,Ds.muted()));val size=db.totalRemoteSizeAll();stats.addView(UiKit.text(this,"${if(ar)"إجمالي الحجم المتاح" else "Known total size"}: ${insights.readable(size)}     •     ${if(ar)"حالة الفهرس" else "Index DB"}: ${if(indexed>0)if(ar)"جاهزة" else "Ready" else if(ar)"فارغة" else "Empty"}",12f,Ds.muted()));val history=db.scanHistory(1).firstOrNull();if(history!=null){val fields=history.split('|');stats.addView(UiKit.text(this,"${if(ar)"آخر فحص" else "Last scan"}: ${fields.getOrNull(1)} • ${fields.getOrNull(4)} • ${fields.getOrNull(3)} items",12f,Ds.BRAND,true));stats.addView(UiKit.text(this,"${if(ar)"جديد" else "New"}: ${fields.getOrNull(6)?:"0"}  •  ${if(ar)"معدّل" else "Changed"}: ${fields.getOrNull(7)?:"0"}  •  ${if(ar)"محذوف مؤكد" else "Confirmed deleted"}: ${fields.getOrNull(8)?:"0"}",12f,Ds.muted()))};val duplicateCount=db.localDuplicateCount();stats.addView(UiKit.text(this,"${if(ar)"نسخ الجهاز المكررة" else "Device duplicates"}: $duplicateCount",12f,Ds.muted()));val latestBackupRecord=db.lastBackup()?.split('|');if(latestBackupRecord!=null)stats.addView(UiKit.text(this,"${if(ar)"آخر نسخة" else "Latest backup"}: ${latestBackupRecord.getOrNull(5)} • ${insights.readable(latestBackupRecord.getOrNull(2)?.toLongOrNull()?:0L)}",12f,Ds.teal(),true));addCard(p,stats)
        val media=UiKit.card(this);media.addView(UiKit.text(this,if(ar)"ملخص الوسائط المفهرسة" else "Indexed media overview",18f,Ds.ink(),true));val mediaSummary=UiKit.text(this,if(ar)"جارٍ حساب الوسائط المفهرسة…" else "Calculating indexed media…",14f,Ds.muted()).apply{tag="scan_media_summary"};media.addView(mediaSummary);addCard(p,media)
        Thread{try{val indexedItems=profiles.flatMap{db.remoteInventory(it.baseUrl)}+db.items().map{FileItem(it.name,it.uri,false,it.size,it.modified.toString(),hash=it.hash)};val report=VodScanner.analyze(indexedItems.distinctBy{it.path});val summary="${if(ar)"الأفلام" else "Movies"}: ${report.movies.size}  •  ${if(ar)"المسلسلات" else "Series"}: ${report.series.size}  •  ${if(ar)"الحلقات" else "Episodes"}: ${report.series.sumOf{it.seasons.values.sumOf{eps->eps.size}+it.unseasoned.size}}";runOnUiThread{if(!isFinishing)body.findViewWithTag<TextView>("scan_media_summary")?.apply{text=summary;setTextColor(Ds.teal())}}}catch(error:Exception){AppLog.error("scan dashboard media summary",error)}}.start()
        val local=UiKit.card(this);local.addView(UiKit.text(this,if(ar)"فحص ملفات الجهاز" else "Scan device folders",18f,Ds.ink(),true));local.addView(UiKit.text(this,"${db.count()} ${if(ar)"ملف محفوظ" else "indexed files"} • ${insights.readable(db.totalSize())}",13f,Ds.muted()));space(local,8);local.addView(UiKit.button(this,"▣  ${Tr.text(this,"choose")}",true){pickFolder()});if(scanning){local.addView(UiKit.text(this,"${Tr.text(this,"loading")} $scanCount ${Tr.text(this,"scanProgress")}",13f,Ds.teal(),true).apply{tag="scan_progress"});local.addView(UiKit.row(this,UiKit.button(this,if(scanPaused)"▶  ${if(ar)"متابعة" else "Resume"}" else "Ⅱ  ${if(ar)"إيقاف مؤقت" else "Pause"}"){scanPaused=!scanPaused;engine.pause(scanPaused);renderSection()},UiKit.button(this,"■  ${if(ar)"إلغاء" else "Cancel"}"){engine.cancel();scanning=false;scanPaused=false;renderSection()}))};addCard(p,local)
        val cloud=UiKit.card(this);cloud.addView(UiKit.text(this,if(ar)"فحص مكتبة OpenList" else "Scan OpenList library",18f,Ds.ink(),true));cloud.addView(UiKit.text(this,if(activeUrl.isBlank())if(ar)"اتصل بحساب لبدء الفحص السحابي." else "Connect an account to scan cloud storage." else "${accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?.name} • ${connectionLabel()}",13f,Ds.muted()));val last=if(activeUrl.isNotBlank())db.lastScan(activeUrl) else null;if(last!=null){val f=last.split('|');cloud.addView(UiKit.text(this,if(ar)"آخر فحص: ${f.getOrNull(3)} • ${f.getOrNull(2)} عنصر" else "Last scan: ${f.getOrNull(3)} • ${f.getOrNull(2)} items",13f,Ds.teal(),true))};space(cloud,8);cloud.addView(UiKit.button(this,if(remoteScanActive)"■  $remoteScanCount" else if(ar)"اختيار نوع الفحص" else "Choose scan type",true){if(remoteScanActive)RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL) else if(connectionState==ConnectionState.CONNECTED)showRemoteScanModes()else{section=Sections.SOURCES;renderSection()}});if(remoteScanActive){cloud.addView(UiKit.text(this,"${if(ar)"تم فحص" else "Scanned"} $remoteScanCount • $remoteScanPath",12f,Ds.teal(),true).apply{tag="remote_scan_progress"});val state=db.resumableScan()?.status;cloud.addView(UiKit.row(this,UiKit.button(this,if(state=="Paused")if(ar)"متابعة" else "Resume" else if(ar)"إيقاف مؤقت" else "Pause"){RemoteScanService.control(this,if(state=="Paused")RemoteScanService.ACTION_RESUME else RemoteScanService.ACTION_PAUSE);renderSection()},UiKit.button(this,if(ar)"إلغاء الفحص" else "Cancel scan"){RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL)}))};addCard(p,cloud)
        val live=UiKit.card(this);live.addView(UiKit.text(this,if(ar)"مراقب الفحص المباشر" else "Live Scan Monitor",18f,Ds.ink(),true));val activeRun=db.resumableScan();if(activeRun==null){live.addView(UiKit.text(this,if(ar)"لا توجد عملية فحص جارية. تعرض الحالة آخر سجل محفوظ عند توفره." else "No scan is currently running. Latest persisted status is shown when available.",13f,Ds.muted()))}else{live.addView(UiKit.text(this,"${activeRun.mode} • ${activeRun.status} • ${activeRun.count} ${if(ar)"عنصر" else "items"} • ${activeRun.activePath}",13f,Ds.teal(),true).apply{tag="dashboard_live_monitor"});val telemetry=db.scanTelemetry(activeRun.id)?.split('|');if(telemetry!=null)live.addView(UiKit.text(this,"${if(ar)"الطلبات" else "Requests"}: ${telemetry.getOrNull(0)} • ${if(ar)"إعادات" else "Retries"}: ${telemetry.getOrNull(3)} • ${if(ar)"المجلدات المتجاوزة" else "Folders skipped"}: ${telemetry.getOrNull(1)} • ${if(ar)"طلبات موفرة" else "Requests avoided"}: ${telemetry.getOrNull(2)}",12f,Ds.muted()))};addCard(p,live)
        val scanLog=UiKit.card(this);scanLog.addView(UiKit.text(this,if(ar)"سجل الفحوصات" else "Scan history",18f,Ds.ink(),true));val rows=db.scanHistory(8);if(rows.isEmpty())scanLog.addView(UiKit.text(this,if(ar)"لا توجد فحوصات مسجلة." else "No scans recorded yet.",13f,Ds.muted())) else rows.forEach{entry->val f=entry.split('|');val account=accountsRepo.all().firstOrNull{it.baseUrl==f.getOrNull(0)}?.name?:f.getOrNull(0).orEmpty();val status=f.getOrNull(4).orEmpty();val stamp=f.getOrNull(2)?.toLongOrNull()?:0L;val state=if(ar)when(status){"Completed"->"مكتمل";"Failed"->"فشل";"Cancelled"->"أُلغي";"Completed With Errors"->"اكتمل مع أخطاء";else->"قيد التنفيذ"}else status;scanLog.addView(UiKit.text(this,"${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(stamp))} • $account • ${f.getOrNull(1)} • ${f.getOrNull(3)} ${if(ar)"عنصر" else "items"} • $state${if(status=="Completed"&&f.size>8)" • +${f[6]} / ~${f[7]} / −${f[8]}" else ""}",13f,if(status=="Failed")Ds.RED else Ds.ink(),true));if(f.getOrNull(5).orEmpty().isNotBlank())scanLog.addView(UiKit.text(this,f[5],12f,Ds.muted()));if(f.size>12)scanLog.addView(UiKit.text(this,"${if(ar)"الطلبات" else "Requests"}: ${f[9]}  •  ${if(ar)"مجلدات تم تجاوزها" else "Folders skipped"}: ${f[10]}  •  ${if(ar)"طلبات موفرة" else "Requests avoided"}: ${f[11]}  •  ${if(ar)"إعادات المحاولة" else "Retries"}: ${f[12]}",11f,Ds.teal()));space(scanLog,6)};addCard(p,scanLog)
        val analytics=UiKit.card(this);analytics.addView(UiKit.text(this,if(ar)"تحليلات الفحص (آخر 50 فحصاً)" else "Scan Analytics (last 50 runs)",18f,Ds.ink(),true));val historyMetrics=db.scanHistory(50).map{it.split('|')};val completed=historyMetrics.count{it.getOrNull(4)=="Completed"};val failed=historyMetrics.count{it.getOrNull(4) in setOf("Failed","Completed With Errors")};val added=historyMetrics.sumOf{it.getOrNull(6)?.toIntOrNull()?:0};val changed=historyMetrics.sumOf{it.getOrNull(7)?.toIntOrNull()?:0};val deleted=historyMetrics.sumOf{it.getOrNull(8)?.toIntOrNull()?:0};val requests=historyMetrics.sumOf{it.getOrNull(9)?.toIntOrNull()?:0};val avoided=historyMetrics.sumOf{it.getOrNull(11)?.toIntOrNull()?:0};val retries=historyMetrics.sumOf{it.getOrNull(12)?.toIntOrNull()?:0};analytics.addView(UiKit.text(this,"${if(ar)"الفحوصات المكتملة" else "Completed scans"}: $completed • ${if(ar)"الأخطاء" else "Errors"}: $failed",13f,Ds.teal(),true));analytics.addView(UiKit.text(this,"${if(ar)"إضافة" else "Added"}: $added • ${if(ar)"تعديل" else "Modified"}: $changed • ${if(ar)"حذف" else "Deleted"}: $deleted",13f,Ds.muted()));analytics.addView(UiKit.text(this,"${if(ar)"طلبات فعلية" else "Requests made"}: $requests • ${if(ar)"طلبات متجنبة مسجلة" else "Recorded avoided requests"}: $avoided • ${if(ar)"إعادات المحاولة" else "Retries"}: $retries",12f,Ds.muted()));addCard(p,analytics)
        val timeline=UiKit.card(this);timeline.addView(UiKit.text(this,if(ar)"الخط الزمني للنشاط" else "Activity Timeline",18f,Ds.ink(),true));val events=mutableListOf<Triple<Long,String,String>>();val activity=db.activitySnapshot();for(i in activity.length()-1 downTo 0){val e=activity.optJSONObject(i)?:continue;events+=Triple(e.optLong("time"),e.optString("action"),e.optString("detail"))};db.scanHistory(8).forEach{f->val x=f.split('|');events+=Triple(x.getOrNull(2)?.toLongOrNull()?:0L,"SCAN ${x.getOrNull(1)}", "${x.getOrNull(4)} • ${x.getOrNull(3)} items")};db.backupHistoryList(8).forEach{f->val x=f.split('|');events+=Triple(x.getOrNull(1)?.toLongOrNull()?:0L,"BACKUP ${x.getOrNull(5)}", "${insights.readable(x.getOrNull(2)?.toLongOrNull()?:0L)} • ${x.getOrNull(4)}")};if(events.isEmpty())timeline.addView(UiKit.text(this,if(ar)"لا توجد أحداث مسجلة بعد." else "No recorded events yet.",13f,Ds.muted()))else events.sortedByDescending{it.first}.take(10).forEach{e->timeline.addView(UiKit.text(this,"${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(e.first))} • ${e.second}\n${e.third}",12f,Ds.ink()))};addCard(p,timeline)
        val backup=UiKit.card(this).apply{setPadding(dp(20),dp(20),dp(20),dp(20));background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(Ds.subtle(),Ds.card())).apply{cornerRadius=dp(22).toFloat()}}
        backup.addView(View(this).apply{setBackgroundColor(Ds.BRAND)},LinearLayout.LayoutParams(dp(42),dp(4)))
        space(backup,12)
        backup.addView(UiKit.text(this,if(ar)"النسخ الاحتياطي والاستعادة" else "Backup & restore",20f,Ds.ink(),true))
        space(backup,8)
        backup.addView(UiKit.text(this,if(ar)"يحفظ فهارس الفحص والمفضلة والمسارات والأوامر الجماعية. لا ينسخ ملفات الفيديو ولا كلمات مرور الحسابات؛ ستحتاج لإعادة إدخال رموز الدخول عند الاستعادة على جهاز جديد." else "Saves scan indexes, favorites, locations and saved workflows. It does not copy video files or account passwords; re-enter account tokens after restoring on a new device.",13f,Ds.muted()))
        backup.addView(UiKit.text(this,if(ar)"تنبيه: ملف JSON العادي غير مشفر؛ استخدم خيار النسخة المحمية بكلمة مرور للنسخ المحمولة الحساسة." else "Standard JSON backups are not encrypted; use the password-protected option for sensitive portable copies.",12f,Ds.muted()))
        val autoBackup=Switch(this).apply{ text=if(ar)"إنشاء نسخة داخلية بعد نجاح الفحص الكامل" else "Create an app backup after a successful full scan";isChecked=getSharedPreferences("samavod_settings",0).getBoolean("auto_backup_after_full",false);setTextColor(Ds.ink());setOnCheckedChangeListener{_,checked->getSharedPreferences("samavod_settings",0).edit().putBoolean("auto_backup_after_full",checked).apply()} };backup.addView(autoBackup)
        backup.addView(UiKit.button(this,if(ar)"نسخ التطبيق والنسخ السابقة" else "View app and safety backups"){showInternalBackups()})
        backup.addView(UiKit.button(this,if(ar)"جدولة النسخ الاحتياطي" else "Set backup schedule"){chooseBackupSchedule()})
        val indexedCloud=accountsRepo.all().sumOf{db.remoteCount(it.baseUrl)};backup.addView(UiKit.text(this,"${if(ar)"الفهرس المحلي" else "Local index"}: ${db.count()}  •  ${if(ar)"فهرس الحسابات" else "Account indexes"}: $indexedCloud  •  ${if(ar)"الحسابات" else "Accounts"}: ${accountsRepo.all().size}",12f,Ds.teal(),true))
        space(backup,16)
        val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val createBtn=UiKit.button(this,if(ar)"⬇  إنشاء نسخة" else "⬇  Create backup",true){createBackup()}.apply{background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(Ds.BRAND,0xFFA87A14.toInt())).apply{cornerRadius=dp(14).toFloat()};setTextColor(0xFFF1F5EE.toInt())}
        val incBtn=UiKit.button(this,if(ar)"⬇  نسخة تزايدية" else "⬇  Incremental backup",true){createIncrementalBackup()}.apply{background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,intArrayOf(Ds.teal(),0xFF16B8A5.toInt())).apply{cornerRadius=dp(14).toFloat()};setTextColor(0xFFF1F5EE.toInt());textSize=12f}
        val restoreBtn=UiKit.button(this,if(ar)"↥  استعادة" else "↥  Restore backup"){chooseBackup()}
        actions.addView(createBtn,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(5)})
        actions.addView(incBtn,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(5);marginEnd=dp(5)})
        actions.addView(restoreBtn,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(8)})
        backup.addView(actions)
        backup.addView(UiKit.button(this,if(ar)"إنشاء نسخة مشفرة بكلمة مرور" else "Create password-encrypted backup"){createEncryptedBackup()})
        space(backup,14)
        val prefs=getSharedPreferences("samavod_settings",0);val lastBackup=prefs.getLong("last_backup",0L);val backupRow=db.lastBackup();if(backupRow!=null){val fields=backupRow.split('|');backup.addView(UiKit.text(this,"${if(ar)"آخر نسخة:" else "Last backup:"} ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(fields.getOrNull(1)?.toLongOrNull()?:0))} • ${insights.readable(fields.getOrNull(2)?.toLongOrNull()?:0)} • ${fields.getOrNull(5)}",12f,Ds.teal(),true));if(fields.getOrNull(4).orEmpty().isNotBlank())backup.addView(UiKit.text(this,fields.getOrNull(4).orEmpty(),11f,Ds.muted()))}else if(lastBackup>0)backup.addView(UiKit.text(this,"${if(ar)"آخر نسخة:" else "Last backup:"} ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastBackup))}",12f,Ds.teal(),true))
        val backupRows=db.backupHistoryList(8);backup.addView(UiKit.text(this,if(ar)"سجل النسخ الاحتياطية" else "Backup History",16f,Ds.ink(),true));if(backupRows.isEmpty())backup.addView(UiKit.text(this,if(ar)"لا توجد نسخ محفوظة في السجل." else "No backups recorded.",12f,Ds.muted()))else backupRows.forEach{row->val f=row.split('|');backup.addView(UiKit.text(this,"${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(f.getOrNull(1)?.toLongOrNull()?:0))} • ${f.getOrNull(5)} • ${insights.readable(f.getOrNull(2)?.toLongOrNull()?:0)}\n${f.getOrNull(3)?.take(16)}…",11f,Ds.muted()))};addCard(p,backup);scroll(p)
    }
    private fun createBackup(){Thread{try{val raw=BackupManager(db,this).export();val bytes=raw.toByteArray(Charsets.UTF_8);runOnUiThread{pendingBackup=bytes;pendingBackupBaseline=raw;startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-backup.json"),46)}}catch(e:Exception){showError(e)}}.start()}
    private fun createEncryptedBackup(){
        val ar=LanguageManager.rtl(this)
        val password=EditText(this).apply{hint=if(ar)"كلمة مرور قوية (8 أحرف على الأقل)" else "Strong password (at least 8 characters)";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;setSingleLine();UiKit.styleInput(this)}
        val confirmation=EditText(this).apply{hint=if(ar)"تأكيد كلمة المرور" else "Confirm password";inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;setSingleLine();UiKit.styleInput(this)}
        val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(4));addView(password);addView(confirmation)}
        val dialog=DialogThemes.builder(this).setTitle(if(ar)"إنشاء نسخة مشفرة" else "Create encrypted backup")
            .setMessage(if(ar)"تُشفّر النسخة باستخدام AES-256-GCM واشتقاق مفتاح PBKDF2. احتفظ بكلمة المرور؛ لا يمكن استعادتها." else "The backup is encrypted with AES-256-GCM and PBKDF2 key derivation. Keep the password; it cannot be recovered.")
            .setView(form).setNegativeButton(Tr.text(this,"cancel"),null)
            .setPositiveButton(if(ar)"إنشاء" else "Create",null).create()
        dialog.setOnShowListener{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                val secret=password.text.toString()
                val repeated=confirmation.text.toString()
                if(secret.length<8){password.error=if(ar)"استخدم 8 أحرف على الأقل" else "Use at least 8 characters";return@setOnClickListener}
                if(secret!=repeated){confirmation.error=if(ar)"كلمتا المرور غير متطابقتين" else "Passwords do not match";return@setOnClickListener}
                password.text.clear();confirmation.text.clear();dialog.dismiss()
                Thread{
                    try{
                        val manager=BackupManager(db,this)
                        val plain=manager.export()
                        val encrypted=manager.encryptBackup(plain,secret)
                        val bytes=encrypted.toByteArray(Charsets.UTF_8)
                        runOnUiThread{
                            pendingBackup=bytes;pendingBackupBaseline=plain
                            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
                                .addCategory(Intent.CATEGORY_OPENABLE)
                                .putExtra(Intent.EXTRA_TITLE,"samavod-encrypted-backup.json"),46)
                        }
                    }catch(e:Exception){showError(e)}
                }.start()
            }
        }
        dialog.show()
    }
    private fun createIncrementalBackup(){val last=db.lastBackup()?.split('|');val since=last?.getOrNull(1)?.toLongOrNull()?:0L;Thread{try{val bytes=BackupManager(db,this).exportIncremental(since).toByteArray(Charsets.UTF_8);runOnUiThread{pendingBackup=bytes;pendingBackupBaseline=null;startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-incremental-backup.json"),46)}}catch(e:Exception){showError(e)}}.start()}
    private fun writeBackup(uri:Uri){val bytes=pendingBackup?:return;val baselineRaw=pendingBackupBaseline;pendingBackup=null;pendingBackupBaseline=null;Thread{try{contentResolver.openOutputStream(uri)?.use{it.write(bytes);it.flush()}?:throw IllegalStateException("Cannot open selected backup destination");val json=org.json.JSONObject(String(bytes,Charsets.UTF_8));val sourceJson=baselineRaw?.let{org.json.JSONObject(it)}?:json;val created=sourceJson.optLong("createdAt",System.currentTimeMillis());val fmt=sourceJson.optString("format");val encrypted=BackupEncryption.isEncrypted(String(bytes,Charsets.UTF_8));val manager=BackupManager(db,this);if(baselineRaw!=null&&fmt=="samavod-library-backup")manager.rememberFullBaseline(baselineRaw) else if(fmt=="samavod-library-backup")manager.rememberFullBaseline(String(bytes,Charsets.UTF_8)) else if(fmt=="samavod-library-backup-incremental")manager.advanceBaselineAfterIncremental(String(bytes,Charsets.UTF_8));db.recordBackup(sourceJson.optString("backupId",java.util.UUID.randomUUID().toString()),created,bytes.size.toLong(),sourceJson.optString("sha256"),uri.toString(),if(encrypted)"Encrypted Manual" else if(fmt=="samavod-library-backup-incremental")"Incremental" else "Manual");getSharedPreferences("samavod_settings",0).edit().putLong("last_backup",created).apply();runOnUiThread{Toast.makeText(this,if(LanguageManager.rtl(this))"تم حفظ النسخة الاحتياطية والتحقق من سلامتها" else "Backup saved with integrity protection",Toast.LENGTH_LONG).show();if(section==Sections.SCAN)renderSection()}}catch(e:Exception){showError(e)}}.start()}
    private fun chooseBackup(){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),47)}
    private fun readBackup(uri:Uri){Thread{try{val raw=contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use{it.readText()}?:throw IllegalStateException("Cannot read backup");runOnUiThread{openBackupText(raw)}}catch(e:Exception){showError(e)}}.start()}
    private fun openBackupText(raw:String){
        if(!BackupEncryption.isEncrypted(raw)){showBackupPreview(raw);return}
        val ar=LanguageManager.rtl(this)
        val password=EditText(this).apply{
            hint=if(ar)"كلمة مرور النسخة الاحتياطية" else "Backup password"
            inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine();UiKit.styleInput(this)
        }
        val dialog=DialogThemes.builder(this).setTitle(if(ar)"فك تشفير النسخة" else "Unlock encrypted backup")
            .setMessage(if(ar)"أدخل كلمة المرور التي استُخدمت عند إنشاء النسخة." else "Enter the password used to create this backup.")
            .setView(password).setNegativeButton(Tr.text(this,"cancel"),null)
            .setPositiveButton(if(ar)"فتح" else "Unlock",null).create()
        dialog.setOnShowListener{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                val secret=password.text.toString()
                if(secret.isEmpty()){password.error=if(ar)"أدخل كلمة المرور" else "Enter the password";return@setOnClickListener}
                password.text.clear();dialog.dismiss()
                Thread{
                    try{
                        val plain=BackupManager(db,this).decryptEncryptedBackup(raw,secret)
                        runOnUiThread{showBackupPreview(plain,true)}
                    }catch(e:Exception){showError(e)}
                }.start()
            }
        }
        dialog.show()
    }
    private fun showBackupPreview(raw:String,encrypted:Boolean=false){Thread{try{val summary=BackupManager(db).preview(raw);runOnUiThread{val ar=LanguageManager.rtl(this);val integrity=if(encrypted){if(ar)"مشفرة ومصادق عليها (AES-256-GCM)" else "Encrypted and authenticated (AES-256-GCM)"}else when(summary.checksumValid){true->if(ar)"سليم (SHA-256)" else "Valid (SHA-256)";false->if(ar)"غير سليم" else "Invalid";null->if(ar)"نسخة قديمة بلا بصمة تحقق" else "Legacy backup without checksum"};val created=if(summary.createdAt>0)java.text.DateFormat.getDateTimeInstance().format(java.util.Date(summary.createdAt)) else if(ar)"غير متاح" else "Unavailable";DialogThemes.builder(this).setTitle(if(ar)"معاينة واستعادة النسخة" else "Preview and restore backup").setMessage("${if(ar)"تاريخ النسخة" else "Backup date"}: $created\n${if(summary.incremental)if(ar)"تغييرات فهرس الجهاز" else "Local delta entries" else if(ar)"الفهرس المحلي" else "Local index"}: ${summary.localFiles}\n${if(summary.incremental)if(ar)"تغييرات OpenList" else "OpenList delta entries" else if(ar)"ملفات OpenList" else "OpenList entries"}: ${summary.cloudFiles}\n${if(ar)"المجلدات" else "Folders"}: ${summary.folders}\n${if(ar)"الحسابات" else "Accounts"}: ${summary.accounts}\n${if(ar)"سلامة الملف" else "Integrity"}: $integrity\n\n${if(ar)"ستستبدل المجموعات المحددة بياناتها الحالية. لا تتضمن النسخة كلمات المرور أو رموز الدخول؛ تُحفظ بيانات الاعتماد الموجودة محلياً." else "Selected groups replace their current data. Passwords and access tokens are excluded; existing local credentials are preserved."}").setNegativeButton(Tr.text(this,"cancel"),null).setNeutralButton(if(ar)"استعادة انتقائية" else "Select data"){_,_->selectiveRestore(raw)}.setPositiveButton(if(ar)"استعادة الكل" else "Restore all"){_,_->restoreBackupData(raw,setOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings"))}.show()}}catch(e:Exception){showError(e)}}.start()}
    private fun chooseBackupSchedule(){val ar=LanguageManager.rtl(this);val prefs=getSharedPreferences("samavod_settings",0);val current=prefs.getLong(BackupScheduler.PREF_INTERVAL,0L);val options=if(ar)arrayOf("إيقاف الجدولة","نسخة يومية","نسخة أسبوعية")else arrayOf("Off","Daily backup","Weekly backup");val selected=when(current){BackupScheduler.DAILY->1;BackupScheduler.WEEKLY->2;else->0};DialogThemes.builder(this).setTitle(if(ar)"جدولة النسخ الاحتياطي" else "Backup schedule").setSingleChoiceItems(options,selected){dialog,which->val interval=when(which){1->BackupScheduler.DAILY;2->BackupScheduler.WEEKLY;else->0L};val ok=BackupScheduler.setInterval(this,interval);if(!ok){BackupScheduler.setInterval(this,0L);Toast.makeText(this,if(ar)"تعذر جدولة النسخ على هذا الجهاز." else "Could not schedule backups on this device.",Toast.LENGTH_LONG).show()}else{Toast.makeText(this,if(interval==0L)if(ar)"تم إيقاف الجدولة" else "Schedule disabled" else if(ar)"تم حفظ الجدول؛ سيعمل Android عندما تسمح ظروف الجهاز." else "Schedule saved; Android runs it when device conditions allow.",Toast.LENGTH_LONG).show();renderSection()};dialog.dismiss()}.setNegativeButton(Tr.text(this,"cancel"),null).show()}
    private fun showInternalBackups(){val files=(noBackupFilesDir.listFiles().orEmpty().toList()+filesDir.listFiles().orEmpty().toList()).toTypedArray().filter{it.isFile&&it.name.startsWith("samavod-")&&it.name.endsWith(".json")}.orEmpty().sortedByDescending{it.lastModified()};if(files.isEmpty()){Toast.makeText(this,if(LanguageManager.rtl(this))"لا توجد نسخ داخلية بعد." else "No internal backups yet.",Toast.LENGTH_SHORT).show();return};val labels=files.map{"${it.name} • ${insights.readable(it.length())}"}.toTypedArray();DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"النسخ المحفوظة داخل التطبيق" else "App backups").setItems(labels){_,which->Thread{try{val raw=files[which].readText(Charsets.UTF_8);runOnUiThread{openBackupText(raw)}}catch(e:Exception){showError(e)}}.start()}.setNegativeButton(Tr.text(this,"cancel"),null).show()}
    private fun selectiveRestore(raw:String){val ar=LanguageManager.rtl(this);if(org.json.JSONObject(raw).optString("format")=="samavod-library-backup-incremental"){DialogThemes.builder(this).setTitle(if(ar)"تطبيق النسخة التزايدية" else "Apply incremental backup").setMessage(if(ar)"تطبيق Delta يتطلب سلسلة كاملة من المجموعات حتى لا تنفصل عن النسخة الأساسية." else "Applying a delta requires all groups together to keep it chained to its base snapshot.").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"تطبيق" else "Apply"){_,_->restoreBackupData(raw,setOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings"))}.show();return};val keys=arrayOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings");val labels=if(ar)arrayOf("فهرس ملفات الجهاز","الحسابات غير السرية","فهرس OpenList","المفضلة","المسارات الأخيرة","الأوامر وقواعد التنظيم","سجل الفحص والبصمات","سجل النشاط","إعدادات التطبيق")else arrayOf("Device file index","Non-secret account records","OpenList index","Favorites","Recent paths","Saved commands and rules","Scan history and fingerprints","Activity history","App settings");val selected=BooleanArray(keys.size){true};DialogThemes.builder(this).setTitle(if(ar)"حدد ما تريد استعادته" else "Choose data to restore").setMultiChoiceItems(labels,selected){_,which,checked->selected[which]=checked}.setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"متابعة" else "Continue"){_,_->val groups=keys.indices.filter{selected[it]}.map{keys[it]}.toSet();if(groups.isEmpty()){Toast.makeText(this,if(ar)"حدد نوع بيانات واحداً على الأقل" else "Select at least one data type",Toast.LENGTH_SHORT).show()}else restoreBackupData(raw,groups)}.show()}
    private fun restoreBackupData(raw:String,groups:Set<String>){Thread{try{BackupManager(db,this).restore(raw,groups);runOnUiThread{Toast.makeText(this,if(LanguageManager.rtl(this))"اكتملت الاستعادة وحُفظت نسخة أمان قبلها" else "Restore complete; a safety backup was saved first",Toast.LENGTH_LONG).show();renderSection()}}catch(e:Exception){showError(e)}}.start()}
    private fun library(){val p=page(if(section==Sections.SCAN)Tr.text(this,"scan") else Tr.text(this,"library"),"${db.count()} ${Tr.text(this,"scanProgress")}");space(p,12);val controls=UiKit.card(this);controls.addView(UiKit.button(this,"＋   ${Tr.text(this,"choose")}",true){pickFolder()});if(scanning){space(controls,8);controls.addView(UiKit.text(this,"${Tr.text(this,"loading")} $scanCount ${Tr.text(this,"scanProgress")}",14f,Ds.BRAND,true).apply{tag="scan_progress"});controls.addView(UiKit.row(this,UiKit.button(this,if(scanPaused)"▶  ${if(LanguageManager.rtl(this))"متابعة" else "Resume"}" else "Ⅱ  ${if(LanguageManager.rtl(this))"إيقاف مؤقت" else "Pause"}"){scanPaused=!scanPaused;engine.pause(scanPaused);renderSection()},UiKit.button(this,"■  ${if(LanguageManager.rtl(this))"إلغاء" else "Cancel"}"){engine.cancel();scanning=false;scanPaused=false;renderSection()}))};addCard(p,controls)
        val search=EditText(this).apply{hint=Tr.text(this@MainActivity,"search");textSize=15f;UiKit.styleInput(this);setSingleLine();setText(query);addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){query=s?.toString().orEmpty();renderList(p)};override fun afterTextChanged(s:Editable?){}})};p.addView(search,LinearLayout.LayoutParams(-1,dp(48)));val chips=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};listOf("all","video","audio").forEach{k->chips.addView(UiKit.button(this,Tr.text(this,k),filter==k){filter=k;renderSection()},LinearLayout.LayoutParams(0,dp(48),1f))};p.addView(chips);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="items"};p.addView(list);fillItems(list);scroll(p)}
    private fun renderList(page:LinearLayout){(page.findViewWithTag<LinearLayout>("items"))?.let(::fillItems)}
    private fun fillItems(list:LinearLayout){list.removeAllViews();val items=db.items(query,filter);if(items.isEmpty()){addCard(list,UiKit.card(this).apply{addView(UiKit.text(this@MainActivity,Tr.text(this@MainActivity,"empty"),14f,Ds.muted()))});return};if(selected.isNotEmpty())list.addView(UiKit.row(this,UiKit.button(this,"✎  ${if(LanguageManager.rtl(this))"إعادة تسمية" else "Rename"}"){renameSelected()},UiKit.button(this,"⇄  ${if(LanguageManager.rtl(this))"تنظيم" else "Organize"}"){organizeSelected()},UiKit.button(this,"⌫  ${Tr.text(this,"delete")} (${selected.size})",true){confirmDelete(selected.toSet())}))
        items.forEach{item->val c=UiKit.card(this);val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};val box=CheckBox(this).apply{isChecked=selected.contains(item.uri);buttonTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);setOnCheckedChangeListener{_,checked->if(checked)selected.add(item.uri)else selected.remove(item.uri);if(body.childCount>0)renderSection()}};row.addView(box);val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};details.addView(UiKit.text(this@MainActivity,item.name,15f,Ds.ink(),true));details.addView(UiKit.text(this@MainActivity,"${item.mime}  ·  ${insights.readable(item.size)}",12f,Ds.muted()));row.addView(details,LinearLayout.LayoutParams(0,-2,1f));c.addView(row);addCard(list,c)}}
    private fun pickFolder(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,41)}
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
    private fun duplicates(){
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

    private fun List<RemoteDuplicateGroup>.flattenItems(keys:Set<String>):List<CloudDuplicateItem> = flatMap{it.items}.filter{it.account.baseUrl+"::"+it.file.path in keys}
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
    private fun sources(){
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
    private fun connectionLabel()=when(connectionState){ConnectionState.CONNECTED->if(LanguageManager.rtl(this))"متصل" else "Connected";ConnectionState.CONNECTING->if(LanguageManager.rtl(this))"جارٍ الاتصال…" else "Connecting…";ConnectionState.OFFLINE->if(LanguageManager.rtl(this))"غير متصل" else "Offline";ConnectionState.ERROR->if(LanguageManager.rtl(this))"تعذر الاتصال" else "Connection error"}
    private fun connect(account:AccountProfile,automatic:Boolean,initialPath:String?=null){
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
    private fun logs(){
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

    private fun helpCenter(){
        HelpCenterDialog(this).show()
    }

    private fun settings(){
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
    private fun refreshTheme(){applySystemBars();root.setBackgroundColor(Ds.bg());footer.setBackgroundColor(Ds.card());renderSection()}
}
