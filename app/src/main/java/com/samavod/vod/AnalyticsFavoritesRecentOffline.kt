package com.samavod.vod

import android.content.Intent
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast

// Item 13 section 11: analytics, favorites, recent files and the offline index,
// extracted verbatim from MainActivity as extension functions (no behavior,
// text or ordering change). Members they use were widened private -> internal.

internal data class AnalyticsSnapshot(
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

internal fun MainActivity.analyticsScreen(){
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
private fun MainActivity.renderAnalyticsContent(snapshot:AnalyticsSnapshot){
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

private fun MainActivity.renderAnalyticsContent(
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

private fun MainActivity.showAnalyticsFilters(snapshot:AnalyticsSnapshot){
    val ar=LanguageManager.rtl(this)
    val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(8),dp(18),dp(4))}
    fun addLabel(value:String){panel.addView(UiKit.text(this,value,13f,Ds.muted()).apply{setPadding(0,dp(8),0,dp(3))})}
    val accounts=listOf(if(ar)"كل الحسابات" else "All accounts")+snapshot.records.map{it.account}.distinct().sorted()
    val accountSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@showAnalyticsFilters,android.R.layout.simple_spinner_dropdown_item,accounts)}
    accountSpinner.setSelection(analyticsFilter.account?.let{accounts.indexOf(it).coerceAtLeast(0)}?:0)
    addLabel(if(ar)"الحساب" else "Account");panel.addView(accountSpinner)
    val typeKeys=listOf("all","video","audio","image","document","archive","other","folder")
    val typeLabels=if(ar)listOf("كل الأنواع","فيديو","صوت","صور","مستندات","أرشيف","أخرى","مجلدات")else listOf("All types","Video","Audio","Images","Documents","Archives","Other","Folders")
    val typeSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@showAnalyticsFilters,android.R.layout.simple_spinner_dropdown_item,typeLabels)}
    typeSpinner.setSelection(typeKeys.indexOf(analyticsFilter.type?: "all").coerceAtLeast(0))
    addLabel(if(ar)"نوع العنصر" else "Item type");panel.addView(typeSpinner)
    val periods=listOf(0,7,30,90)
    val periodLabels=if(ar)listOf("كل الفترات","آخر 7 أيام","آخر 30 يوماً","آخر 90 يوماً")else listOf("All time","Last 7 days","Last 30 days","Last 90 days")
    val periodSpinner=Spinner(this).apply{adapter=android.widget.ArrayAdapter(this@showAnalyticsFilters,android.R.layout.simple_spinner_dropdown_item,periodLabels)}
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
private fun MainActivity.analyticsBar(parent:LinearLayout,label:String,count:Int,total:Int,color:Int){val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL};row.addView(UiKit.text(this,label,13f,Ds.ink()),LinearLayout.LayoutParams(0,-2,1f));row.addView(UiKit.text(this,count.toString(),13f,Ds.teal(),true));parent.addView(row);val track=android.widget.FrameLayout(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(Ds.subtle());cornerRadius=dp(5).toFloat()}};val ratio=if(total>0)count.toFloat()/total else 0f;val fill=View(this).apply{background=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(5).toFloat()}};track.addView(fill,android.widget.FrameLayout.LayoutParams(0,dp(7)));track.addOnLayoutChangeListener{view,_,_,_,_,_,_,_,_->val lp=fill.layoutParams as android.widget.FrameLayout.LayoutParams;lp.width=(view.width*ratio.coerceIn(0f,1f)).toInt().coerceAtLeast(if(count>0)dp(4)else 0);fill.layoutParams=lp};parent.addView(track,LinearLayout.LayoutParams(-1,dp(7)).apply{topMargin=dp(5);bottomMargin=dp(10)})}
internal fun MainActivity.favoritesScreen(){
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
private fun MainActivity.showRecentFileUnavailableDialog(accountUrl:String,path:String){
    val ar=LanguageManager.rtl(this)
    DialogThemes.builder(this).setTitle(if(ar)"تعذر الوصول إلى الملف" else "File unavailable")
        .setMessage((if(ar)"لم نتمكن من فتح هذا المسار: " else "Could not open this path: ")+path+"\n"+(if(ar)"قد يكون الملف نُقل أو حُذف، أو قد تكون هناك مشكلة اتصال أو صلاحيات. لم نحذف السجل تلقائياً." else "The file may have been moved or deleted, or the server connection/permissions may be unavailable. The history entry was not removed automatically."))
        .setNegativeButton(Tr.text(this,"done"),null)
        .setNeutralButton(if(ar)"إزالة من المفضلة" else "Remove favorite"){_,_->db.removeFavorite(accountUrl,path);if(section==Sections.FAVORITES)renderSection()}
        .setPositiveButton(if(ar)"إزالة من السجل" else "Remove from history"){_,_->db.removeRecentFile(accountUrl,path);if(section==Sections.RECENT)renderSection()}
        .show()
}

internal fun MainActivity.openRecentFile(profile:AccountProfile,path:String){
    Thread{try{val client=OpenListApi(ConnectionConfig(profile.baseUrl,accountsRepo.token(profile)));val details=OpenListRepository(client,cache,profile.baseUrl).details(path);val item=when(details){is ApiResult.Success->details.value.item;is ApiResult.Failure->throw IllegalStateException(details.message);else->throw IllegalStateException("File details are unavailable")};if(item.isDirectory){runOnUiThread{connect(profile,false,path)};return@Thread};val link=item.rawUrl?:client.resolveDownload(path);db.addRecentFile(profile.baseUrl,path,item.name,mimeFor(item.name));runOnUiThread{try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(link),mimeFor(item.name)))}catch(e:Exception){copyText(link);Toast.makeText(this,if(LanguageManager.rtl(this))"نسخنا الرابط؛ لا يوجد تطبيق مناسب لفتح الملف." else "Link copied; no compatible app could open it.",Toast.LENGTH_LONG).show()}}}catch(e:Exception){runOnUiThread{
        showRecentFileUnavailableDialog(profile.baseUrl,path)
    }}}.start()
}
internal fun MainActivity.recentScreen(){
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
internal fun MainActivity.offlineIndex(){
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
