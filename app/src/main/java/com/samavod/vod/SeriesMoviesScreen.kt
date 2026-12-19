package com.samavod.vod

import android.content.Intent
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner

// Item 13 section 10: series, movies, their details and the VOD scan/backup
// helpers (vodAddedAtByPath, localVod, beginRemoteVodScan,
// startRemoteScanMonitor, writeInternalBackup, offerTemporaryReport),
// extracted verbatim
// from MainActivity as extension functions (no behavior, text or ordering
// change). Members they use were widened private -> internal.

internal fun MainActivity.vodAddedAtByPath():Map<String,Long>{
    if(activeUrl.isBlank())return emptyMap()
    val result=HashMap<String,Long>()
    for(row in db.remoteInventoryRecentlyAdded(activeUrl)){
        result[RemoteInventoryPolicy.canonicalPath(row.path)]=row.addedAt
    }
    return result
}
internal fun MainActivity.localVod():VodLibraryReport{val items=db.items().map{FileItem(it.name,it.uri,false,it.size,it.modified.toString(),hash=it.hash)};val cloud=if(activeUrl.isNotBlank())db.remoteInventory(activeUrl)else emptyList();return VodScanner.analyze((items+cloud+transientScanItems).distinctBy{it.path})}
internal fun MainActivity.beginRemoteVodScan(mode:String="FULL"){
    if(remoteScanActive){RemoteScanService.control(this,RemoteScanService.ACTION_CANCEL);return}
    if(connectionState!=ConnectionState.CONNECTED||activeUrl.isBlank()){Toast.makeText(this,if(LanguageManager.rtl(this))"اتصل بحساب OpenList أولاً." else "Connect to OpenList first.",Toast.LENGTH_SHORT).show();return}
    remoteScanActive=true;remoteScanMode=mode;remoteScanCount=0;remoteScanLastUiUpdate=0L;transientScanItems=emptyList();val rootPath=if(mode=="TEMP")remotePath else "/";val runId=db.beginScan(activeUrl,mode);remoteScanPath=rootPath
    try{RemoteScanService.start(this,runId,activeUrl,mode,rootPath);startRemoteScanMonitor(runId,mode,rootPath)}catch(error:Exception){remoteScanActive=false;db.finishScan(runId,0,"Failed",error.message?:"Could not start background scan");showError(error)}
    renderSection()
}
internal fun MainActivity.startRemoteScanMonitor(runId:Long,mode:String,rootPath:String){
    remoteScanMonitor?.let{searchHandler.removeCallbacks(it)}
    val tick=object:Runnable{override fun run(){if(isFinishing)return;val resumable=db.resumableScan();if(resumable?.id==runId){remoteScanCount=resumable.count;remoteScanPath=resumable.activePath.ifBlank{rootPath};remoteScanActive=resumable.status in setOf("Running","Paused");body.findViewWithTag<TextView>("dashboard_live_monitor")?.text="${resumable.mode} • ${resumable.status} • ${resumable.count} items • ${resumable.activePath}";body.findViewWithTag<TextView>("remote_scan_progress")?.text="${if(LanguageManager.rtl(this@startRemoteScanMonitor))"تم فحص" else "Scanned"} $remoteScanCount • $remoteScanPath";if(remoteScanActive)searchHandler.postDelayed(this,900)}else{remoteScanActive=false;searchHandler.removeCallbacks(this);remoteScanMonitor=null;val last=db.lastScan(activeUrl)?.split('|');val success=last?.getOrNull(3)=="Completed";if(success&&mode=="FULL"&&getSharedPreferences("samavod_settings",0).getBoolean("auto_backup_after_full",false))Thread{try{writeInternalBackup("Automatic")}catch(error:Exception){AppLog.error("automatic backup",error)}}.start();if(mode=="TEMP"&&success){val items=activeUrl.let{db.remoteInventory(it)};transientScanItems=items;runOnUiThread{if(section==Sections.SCAN)offerTemporaryReport(rootPath)}};if(section in setOf(Sections.SERIES,Sections.MOVIES,Sections.FILE_MANAGER,Sections.SCAN))renderSection()}}}
    remoteScanMonitor=tick;searchHandler.post(tick)
}
internal fun MainActivity.writeInternalBackup(kind:String){val bytes=BackupManager(db,this).export().toByteArray(Charsets.UTF_8);val json=org.json.JSONObject(String(bytes,Charsets.UTF_8));val file=java.io.File(noBackupFilesDir,"samavod-$kind-${System.currentTimeMillis()}.json");java.io.FileOutputStream(file).use{it.write(bytes);it.fd.sync()};if(kind!="PreRestore")BackupManager(db,this).rememberFullBaseline(String(bytes,Charsets.UTF_8));db.recordBackup(json.optString("backupId",java.util.UUID.randomUUID().toString()),json.optLong("createdAt",System.currentTimeMillis()),bytes.size.toLong(),json.optString("sha256"),file.absolutePath,kind)}
internal fun MainActivity.offerTemporaryReport(path:String){val ar=LanguageManager.rtl(this);DialogThemes.builder(this).setTitle(if(ar)"اكتمل الفحص المؤقت" else "Temporary scan complete").setMessage("${transientScanItems.count{!it.isDirectory}} ${if(ar)"ملف" else "files"} • ${transientScanItems.count{it.isDirectory}} ${if(ar)"مجلد" else "folders"}\n$path\n\n${if(ar)"لم يتغير الفهرس الرئيسي. هل تريد حفظ تقرير JSON؟" else "The main index was not changed. Save a JSON report?"}").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(ar)"حفظ التقرير" else "Save report"){_,_->pendingExport=org.json.JSONObject().put("format","samavod-temporary-scan-report").put("account",activeUrl).put("path",path).put("createdAt",System.currentTimeMillis()).put("files",org.json.JSONArray().apply{transientScanItems.forEach{item->put(org.json.JSONObject().put("name",item.name).put("path",item.path).put("directory",item.isDirectory).put("size",item.size).put("modified",item.modified).put("type",item.type))}}).toString(2).toByteArray(Charsets.UTF_8);startActivityForResultInternal(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-temporary-scan.json"),48)}.show()}

internal fun MainActivity.seriesScreen(){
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
        adapter=ArrayAdapter(this@seriesScreen,android.R.layout.simple_spinner_dropdown_item,if(ar)listOf("الاسم","آخر تعديل","الحجم","الأحدث إضافة")else listOf("Name","Last modified","Size","Recently added"))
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
            card.addView(UiKit.text(this@seriesScreen,"📺",30f,Ds.teal(),true).apply{gravity=Gravity.CENTER})
            card.addView(UiKit.text(this@seriesScreen,item.report.title,15f,Ds.ink(),true).apply{maxLines=2})
            card.addView(UiKit.text(this@seriesScreen,"${item.seasonCount} ${if(ar)"مواسم" else "seasons"} • ${item.episodeCount} ${if(ar)"حلقة" else "episodes"}",12f,Ds.muted()))
            card.addView(UiKit.text(this@seriesScreen,insights.readable(item.totalBytes),12f,Ds.teal(),true))
            card.addView(UiKit.text(this@seriesScreen,if(item.latestModifiedMillis!=null)java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.latestModifiedMillis)) else if(ar)"تاريخ التعديل غير متاح" else "Modified date unavailable",10f,Ds.muted()))
            card.addView(UiKit.text(this@seriesScreen,if(connectionState==ConnectionState.CONNECTED)if(ar)"سجل مفهرس • لم يتم التحقق المباشر من كل ملف" else "Indexed records • files not individually live-checked" else if(ar)"غير متصل • الفهرس المحفوظ فقط" else "Offline • saved index only",10f,Ds.muted()))
            card.addView(UiKit.button(this@seriesScreen,if(ar)"التفاصيل والحلقات" else "Details & episodes"){showSeriesDetails(item)})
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

private fun MainActivity.showSeriesDetails(series:VodSeriesCard){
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

private fun MainActivity.openVodFile(item:FileItem){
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
internal fun MainActivity.moviesScreen(){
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
        adapter=ArrayAdapter(this@moviesScreen,android.R.layout.simple_spinner_dropdown_item,if(ar)listOf("الاسم","آخر تعديل","الحجم","الأحدث إضافة")else listOf("Name","Last modified","Size","Recently added"))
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
            card.addView(UiKit.text(this@moviesScreen,"🎬",30f,Ds.teal(),true).apply{gravity=Gravity.CENTER})
            card.addView(UiKit.text(this@moviesScreen,VodLibraryPresentation.title(item.name).ifBlank{item.name},15f,Ds.ink(),true).apply{maxLines=2})
            val year=VodLibraryPresentation.year(item.name)
            if(year!=null)card.addView(UiKit.text(this@moviesScreen,year.toString(),12f,Ds.muted()))
            val quality=VodLibraryPresentation.quality(item.name)
            if(quality!=null)card.addView(UiKit.text(this@moviesScreen,quality,11f,Ds.teal()))
            card.addView(UiKit.text(this@moviesScreen,"${insights.readable(item.size)} • ${VodLibraryPresentation.format(item.name)}",12f,Ds.muted()))
            card.addView(UiKit.text(this@moviesScreen,item.modified.ifBlank{if(ar)"تاريخ التعديل غير متاح" else "Modified date unavailable"},10f,Ds.muted()))
            card.addView(UiKit.text(this@moviesScreen,if(ar)"مسجل في الفهرس" else "Indexed record",10f,Ds.muted()))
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

private fun MainActivity.showMovieDetails(item:FileItem){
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
