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

// Item 13 section 1 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.render(){window.decorView.viewTreeObserver.addOnGlobalLayoutListener(object:android.view.ViewTreeObserver.OnGlobalLayoutListener{override fun onGlobalLayout(){val decor=window.decorView;decor.viewTreeObserver.removeOnGlobalLayoutListener(this);fun style(view:View){if(view is TextView){view.typeface=UiKit.font(this@render);val c=view.currentTextColor;val keep=c==android.graphics.Color.WHITE||c==0xFFFFFFFF.toInt()||c==Ds.BRAND||c==Ds.teal()||c==Ds.RED||c==Ds.GREEN||c==0xFFF1F5EE.toInt()||c==0xFF102A24.toInt(); if(!keep) view.setTextColor(Ds.ink())};if(view is ViewGroup)for(i in 0 until view.childCount)style(view.getChildAt(i))};style(decor)}});root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=if(LanguageManager.rtl(this@render))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR;setBackgroundColor(Ds.bg());ViewCompat.setOnApplyWindowInsetsListener(this){v,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets}};val bar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(6),dp(16),dp(6));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.bg())}};val menu=TextView(this).apply{text="≡";textSize=28f;gravity=Gravity.CENTER;setTextColor(Ds.ink());typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL);setOnClickListener{openDrawer()}};bar.addView(menu,LinearLayout.LayoutParams(dp(44),dp(48)));val titleBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};titleBox.addView(UiKit.text(this,"SAMAVOD",18f,Ds.ink(),true).apply{gravity=if(LanguageManager.rtl(this@render))Gravity.RIGHT else Gravity.LEFT});titleBox.addView(UiKit.text(this,if(LanguageManager.rtl(this))"لوحة التحكم" else "Dashboard",11f,Ds.muted()));bar.addView(titleBox,LinearLayout.LayoutParams(0,-2,1f));val status=UiKit.text(this,if(connectionState==ConnectionState.CONNECTED)"●" else "○",14f,if(connectionState==ConnectionState.CONNECTED)Ds.success() else Ds.BRAND,true).apply{gravity=Gravity.CENTER;setOnClickListener{section=Sections.SOURCES;renderSection()}};bar.addView(status,LinearLayout.LayoutParams(dp(28),dp(40)));val quick=TextView(this).apply{text="⚡";textSize=20f;gravity=Gravity.CENTER;setTextColor(Ds.BRAND);contentDescription=if(LanguageManager.rtl(this@render))"إجراءات سريعة" else "Quick actions";setOnClickListener{showQuickActions(this)}};bar.addView(quick,LinearLayout.LayoutParams(dp(40),dp(48)));val lang=TextView(this).apply{text=if(LanguageManager.rtl(this@render))"EN" else "ع";textSize=13f;gravity=Gravity.CENTER;setTextColor(Ds.teal());typeface=UiKit.font(this@render);setOnClickListener{LanguageManager.set(this@render,if(LanguageManager.rtl(this@render))"en" else "ar");recreate()}};bar.addView(lang,LinearLayout.LayoutParams(dp(40),dp(48)));root.addView(bar);body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=if(LanguageManager.rtl(this@render))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR};root.addView(body,LinearLayout.LayoutParams(-1,0,1f));footer=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;setPadding(dp(6),dp(2),dp(6),dp(2));setBackgroundColor(Ds.card())};root.addView(footer,LinearLayout.LayoutParams(-1,dp(62)));setContentView(root);renderSection()}

internal fun MainActivity.showQuickActions(anchor:View){val ar=LanguageManager.rtl(this);val menu=android.widget.PopupMenu(this,anchor);val labels=if(ar)listOf("مجلد جديد","رفع ملف","لصق العناصر","بحث","تحديث المجلد","إدارة الحسابات")else listOf("New folder","Upload file","Paste items","Search","Refresh folder","Manage accounts");labels.forEachIndexed{index,label->menu.menu.add(0,index+1,index,label)};menu.setOnMenuItemClickListener{item->when(item.itemId){1->{if(connectionState==ConnectionState.CONNECTED)createRemoteFolder()else{section=Sections.SOURCES;renderSection()}};2->{if(connectionState==ConnectionState.CONNECTED)startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),44)else{section=Sections.SOURCES;renderSection()}};3->if(fileClipboard.current()!=null)pasteClipboard()else Toast.makeText(this,if(ar)"الحافظة فارغة." else "Clipboard is empty.",Toast.LENGTH_SHORT).show();4->{section=Sections.SEARCH;renderSection()};5->{if(connectionState==ConnectionState.CONNECTED)loadRemote(activeUrl,activeToken,true)else Toast.makeText(this,if(ar)"اتصل بحساب أولاً." else "Connect an account first.",Toast.LENGTH_SHORT).show()};6->{section=Sections.SOURCES;renderSection()}};true};menu.show()}

internal fun MainActivity.applySystemBars(){WindowCompat.setDecorFitsSystemWindows(window,false);window.statusBarColor=android.graphics.Color.TRANSPARENT;window.navigationBarColor=android.graphics.Color.TRANSPARENT;WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightStatusBars=DialogThemes.lightSystemBars();WindowInsetsControllerCompat(window,window.decorView).isAppearanceLightNavigationBars=DialogThemes.lightSystemBars()}

internal fun MainActivity.androidxIdAlertTitle()=resources.getIdentifier("alertTitle","id","android")

internal fun MainActivity.themedDialog(builder:AlertDialog.Builder):AlertDialog{val dialog=builder.create();dialog.setOnShowListener{dialog.window?.apply{setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Ds.card()));setLayout(minOf(resources.displayMetrics.widthPixels-dp(32),dp(560)),android.view.WindowManager.LayoutParams.WRAP_CONTENT)};val title=dialog.findViewById<TextView>(androidxIdAlertTitle());title?.apply{setTextColor(Ds.ink());typeface=UiKit.font(this@themedDialog)};val message=dialog.findViewById<TextView>(android.R.id.message);message?.apply{setTextColor(Ds.ink());typeface=UiKit.font(this@themedDialog)};listOf(AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL).forEach{which->dialog.getButton(which)?.apply{setTextColor(Ds.teal());typeface=UiKit.font(this@themedDialog)}}};return dialog}
// Item 138: the one production consumer of DeleteConfirmationPolicy.
// Ordinary deletions (remote/local files, saved rules/workflows/
// commands) follow the confirm-before-delete setting; safety
// reviews (duplicates, completed accounts, local index) keep their
// own always-ask dialogs and never pass through here.

// Item 138: the one production consumer of DeleteConfirmationPolicy.
// Ordinary deletions (remote/local files, saved rules/workflows/
// commands) follow the confirm-before-delete setting; safety
// reviews (duplicates, completed accounts, local index) keep their
// own always-ask dialogs and never pass through here.
internal fun MainActivity.deleteWithConfirmation(kind:DeleteKind,message:String,doDelete:()->Unit){
    if(DeleteConfirmationPolicy.requiresConfirmation(SettingsRepository(this).confirmBeforeDelete(),kind)){
        themedDialog(DialogThemes.builder(this).setMessage(message).setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(Tr.text(this,"delete")){_,_->doDelete()}).show()
    }else doDelete()
}
// Item 138: clear-recent-history confirmation, shared by the Recent
// screen and the privacy card. Bulk clearing always asks, whatever
// the confirm-before-delete setting says.

// Item 138: clear-recent-history confirmation, shared by the Recent
// screen and the privacy card. Bulk clearing always asks, whatever
// the confirm-before-delete setting says.
internal fun MainActivity.confirmClearRecentHistory(ar:Boolean){
    themedDialog(DialogThemes.builder(this).setTitle(if(ar)"مسح السجل؟" else "Clear history?")
        .setMessage(if(ar)"سيتم مسح السجل فقط؛ لن تُحذف الملفات أو المفضلة." else "Only history will be cleared; files and favorites will remain.")
        .setNegativeButton(Tr.text(this,"cancel"),null)
        .setPositiveButton(if(ar)"مسح" else "Clear"){_,_->db.clearRecentHistory();Toast.makeText(this,if(ar)"تم مسح سجل آخر الملفات والمجلدات." else "Recent history cleared.",Toast.LENGTH_SHORT).show();renderSection()}).show()
}

internal fun MainActivity.renderFooter(){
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
        val t=TextView(this).apply{text="$label${if(count>0)" • $count" else ""}";textSize=10f;gravity=Gravity.CENTER;setLineSpacing(0f,1f);setTextColor(if(chosen)Ds.teal() else Ds.muted());typeface=UiKit.font(this@renderFooter);maxLines=1}
        item.addView(icon);item.addView(t)
        if(chosen){val dot=View(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.teal());cornerRadius=dp(2).toFloat()}};item.addView(dot,LinearLayout.LayoutParams(dp(16),dp(3)).apply{topMargin=dp(2)})}
        footer.addView(item,LinearLayout.LayoutParams(0,-1,1f))
    }
    val more=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(dp(2),dp(6),dp(2),dp(4));setOnClickListener{openDrawer()}}
    more.addView(TextView(this).apply{text="•••";textSize=16f;gravity=Gravity.CENTER;setTextColor(if(section !in tabs.map{it.first})Ds.teal() else Ds.muted())})
    more.addView(TextView(this).apply{text=if(ar)"المزيد" else "More";textSize=10f;gravity=Gravity.CENTER;setTextColor(if(section !in tabs.map{it.first})Ds.teal() else Ds.muted());typeface=UiKit.font(this@renderFooter)})
    footer.addView(more,LinearLayout.LayoutParams(0,-1,1f))
}

internal fun MainActivity.addMoreHubProductionSection(panel:View){
    val scroll=panel as? ScrollView?:return
    val content=scroll.getChildAt(0) as? LinearLayout?:return
    val hub=MoreHubProductionRenderer.render(this,MoreHubProductionRoutes.available(),LanguageManager.rtl(this)){target->popup?.dismiss();section=target;renderSection()}
    content.addView(hub)
}

internal fun MainActivity.openDrawer(){val panel=SideDrawer(this,section,{target->when(target){Sections.HOME->0;Sections.FILE_MANAGER->if(activeUrl.isBlank())0 else db.remoteCount(activeUrl);Sections.OPERATIONS->db.tasks().count{it.status in setOf("Waiting","Running","Paused")};Sections.FAVORITES->db.favorites().size;Sections.RECENT->db.recentFiles().size;else->0}},{popup?.dismiss()}){s->popup?.dismiss();section=s;renderSection()}.view();addMoreHubProductionSection(panel);val animateDrawer=UiKit.shouldAnimate();panel.alpha=if(animateDrawer)0f else 1f;popup=PopupWindow(panel,(resources.displayMetrics.widthPixels*0.84f).toInt(),-1,true).apply{elevation=22f;setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Ds.card()));showAtLocation(root,if(LanguageManager.rtl(this@openDrawer))Gravity.RIGHT or Gravity.TOP else Gravity.LEFT or Gravity.TOP,0,0);if(animateDrawer)panel.animate().alpha(1f).setDuration(170).start()}}

internal fun MainActivity.renderSection(){body.removeAllViews();renderFooter();when(SectionScreens.screenOf(section)){Screens.HOME->home();Screens.FILE_MANAGER->fileManager();Screens.SEARCH->searchScreen();Screens.OPERATIONS->operations();Screens.DUPLICATES->duplicates();Screens.COMPARE->compareAccounts();Screens.AUTOMATION->automationRules();Screens.SERIES->seriesScreen();Screens.MOVIES->moviesScreen();Screens.ANALYTICS->analyticsScreen();Screens.FAVORITES->favoritesScreen();Screens.RECENT->recentScreen();Screens.LIBRARY->library();Screens.SCAN->scanCenter();Screens.OFFLINE_INDEX->offlineIndex();Screens.SOURCES->sources();Screens.LOGS->logs();Screens.SETTINGS->settings();Screens.HELP->helpCenter()}}

internal fun MainActivity.scroll(content:View){val direction=if(LanguageManager.rtl(this))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR;val s=ScrollView(this).apply{isFillViewport=true;layoutDirection=direction};s.addView(content);content.layoutDirection=direction;s.layoutDirection=direction;body.addView(s,LinearLayout.LayoutParams(-1,0,1f))}

internal fun MainActivity.page(title:String,subtitle:String?=null):LinearLayout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(18),dp(20),dp(28));addView(UiKit.text(this@page,title,26f,Ds.ink(),true));if(subtitle!=null){addView(UiKit.text(this@page,subtitle,14f,Ds.muted()));addView(View(this@page),LinearLayout.LayoutParams(1,dp(8)))};addView(View(this@page).apply{setBackgroundColor(Ds.BRAND)},LinearLayout.LayoutParams(dp(38),dp(3)).apply{bottomMargin=dp(18)})}

internal fun MainActivity.space(parent:LinearLayout,h:Int=12){parent.addView(View(this),LinearLayout.LayoutParams(dp(1),dp(h)))}

internal fun MainActivity.addCard(parent:LinearLayout,card:View){parent.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(14)})}

internal fun MainActivity.home(){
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
            val tile=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(12),dp(10),dp(12));background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.card());cornerRadius=dp(17).toFloat()};elevation=dp(1).toFloat();addView(UiKit.text(this@home,label,11f,Ds.muted(),true));space(this,5);addView(UiKit.text(this@home,value,if(value.length>9)17f else 24f,if(value!="0"&&value!="0 B")Ds.teal() else Ds.ink(),true));setOnClickListener{section=target;renderSection()}}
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
        titleRow.addView(UiKit.text(this@home,task.type,14f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
        titleRow.addView(UiKit.text(this@home,task.status,11f,if(task.status=="Running")Ds.teal() else Ds.muted(),true));line.addView(titleRow)
        space(line,4);line.addView(UiKit.text(this@home,"${task.completed}/${task.total}  ·  ${task.target}",11f,Ds.muted()).apply{maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END})
        activityCard.addView(line)
        if(index<latest.lastIndex)activityCard.addView(View(this@home).apply{setBackgroundColor(0x22333333.toInt())},LinearLayout.LayoutParams(-1,dp(1)))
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
            heading.addView(UiKit.text(this@home,task.source.substringAfterLast('/').ifBlank{task.source},13f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
            heading.addView(UiKit.text(this@home,statusLabel,11f,if(task.status=="Running")Ds.teal() else Ds.muted(),true))
            downloadsCard.addView(heading)
            downloadsCard.addView(UiKit.text(this@home,"${task.completed}/${task.total} ${if(ar)"عنصر" else "items"}",11f,Ds.muted()).apply{setPadding(0,dp(4),0,dp(3))})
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
        val empty=UiKit.card(this).apply{setPadding(dp(18),dp(18),dp(18),dp(18));addView(UiKit.text(this@home,if(LanguageManager.rtl(this@home))"مكتبتك جاهزة لتبدأ" else "Your screen is ready for a library",17f,Ds.ink(),true));addView(UiKit.text(this@home,if(LanguageManager.rtl(this@home))"أضف خادم OpenList أو افحص مجلدًا على جهازك." else "Connect an OpenList server or scan a folder on this device.",14f,Ds.muted()));space(this,12);addView(UiKit.row(this@home,UiKit.button(this@home,if(LanguageManager.rtl(this@home))"إضافة مصدر" else "Add source",true){section=Sections.SOURCES;renderSection()},UiKit.button(this@home,if(LanguageManager.rtl(this@home))"فحص الجهاز" else "Scan device"){section=Sections.SCAN;renderSection()}))}
        p.addView(empty,LinearLayout.LayoutParams(-1,-2))
    }
    space(p,24)
    p.addView(UiKit.text(this,if(LanguageManager.rtl(this))"مكتبتك" else "Your library",20f,Ds.ink(),true))
    space(p,8)
    p.addView(UiKit.button(this,"▣   ${if(LanguageManager.rtl(this))"كل الفيديوهات والملفات" else "All videos and files"}"){section=Sections.LIBRARY;renderSection()})
    scroll(p)
}

internal fun MainActivity.dp(value:Int)=(value*resources.displayMetrics.density).toInt()

internal fun MainActivity.playItem(item:MediaItem){try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(item.uri),item.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){Toast.makeText(this,if(LanguageManager.rtl(this))"لا يوجد مشغل مناسب لهذا الملف" else "No compatible player found",Toast.LENGTH_LONG).show()}}

internal fun MainActivity.copyText(text:String){(getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(ClipData.newPlainText("Samavod",text))}

internal fun MainActivity.refreshTheme(){applySystemBars();root.setBackgroundColor(Ds.bg());footer.setBackgroundColor(Ds.card());renderSection()}
