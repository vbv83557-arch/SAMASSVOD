package com.samavod.vod

import android.app.AlertDialog
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView

/** UI for persistent queue state and operation history; mutation remains in OperationQueue. */
class OperationsCenter(
    private val context:Context,
    private val db:ScanDatabase,
    private val queue:OperationQueue,
    private val openAccount:(String)->String,
){
    fun view():View{
        // Pin direction to the in-app language like LogsScreen/SideDrawer do;
        // inheriting from the host can leave this screen LTR in Arabic when
        // the system locale differs from the saved app language.
        val direction=if(LanguageManager.rtl(context))View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val scroll=ScrollView(context).apply{isFillViewport=true;layoutDirection=direction}
        val page=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;layoutDirection=direction;setPadding(dp(18),dp(16),dp(18),dp(24))}
        scroll.addView(page)
        val refresher=object:Runnable{override fun run(){if(scroll.isAttachedToWindow){val tasks=db.tasksForDisplay();val summary=OperationsCenterSummary.summarize(tasks);if(summary.signature!=lastSignature){render(page,tasks)};if(summary.hasActive)handler.postDelayed(this,900)}}}
        scroll.addOnAttachStateChangeListener(object:View.OnAttachStateChangeListener{override fun onViewAttachedToWindow(v:View){handler.post(refresher)};override fun onViewDetachedFromWindow(v:View){handler.removeCallbacks(refresher)}})
        render(page)
        return scroll
    }
    private val handler=Handler(Looper.getMainLooper())
    private var lastSignature=""
    private var statusFilter="ALL"
    private val lastProgress=mutableMapOf<Long,Pair<Int,Long>>()
    private val expanded=mutableMapOf<Long,Boolean>()
    private fun dp(value:Int)=UiKit.dp(context,value)
    private fun statusColor(status:String)=when(status){"Running"->Ds.teal();"Waiting"->Ds.brand();"Completed","Retried"->Ds.success();"Failed"->Ds.danger();"Paused"->Ds.muted();"Cancelled"->Ds.muted();else->Ds.muted()}
    private fun typeLabel(type:String,rtl:Boolean):String{
        if(type.startsWith("Workflow: "))return (if(rtl)"سير عمل: " else "Workflow: ")+type.removePrefix("Workflow: ")
        if(!rtl)return type.replace('_',' ')
        return when(type){"Upload"->"رفع";"Download"->"تنزيل";"Rename"->"إعادة تسمية";"Bulk rename"->"إعادة تسمية جماعية";"Delete"->"حذف";"Create folder"->"إنشاء مجلد";"Copy"->"نسخ";"Move"->"نقل";"Cross account copy"->"نسخ بين الحسابات";"Cross account move"->"نقل بين الحسابات";"Compare missing copy"->"نسخ الناقص بعد المقارنة";"Delete cloud duplicates"->"حذف مكررات السحابة";else->type.replace('_',' ')}
    }
    private fun render(page:LinearLayout,tasks:List<FileOperation> = db.tasksForDisplay()){
        val summary=OperationsCenterSummary.summarize(tasks);lastSignature=summary.signature
        page.removeAllViews();val rtl=LanguageManager.rtl(context)
        // One date formatter per render, created lazily on the first expanded
        // card: getDateTimeInstance() builds a fresh DateFormat (with locale
        // lookup) and was previously called once per expanded task on every
        // render, including the 900 ms refresh renders while work is active.
        // A fresh instance per render keeps locale changes effective, exactly
        // as creating one per card did.
        val createdFormat by lazy { java.text.DateFormat.getDateTimeInstance() }
        val dateFormat=SettingsRepository(context).read().dateFormat
        val direction=if(rtl)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        page.layoutDirection=direction
        page.addView(UiKit.text(context,if(rtl)"مركز العمليات" else "Operations center",26f,Ds.ink(),true))
        page.addView(UiKit.text(context,if(rtl)"تابع العمل الجاري وراجع النتائج السابقة." else "Track active work and review recent results.",14f,Ds.muted()))
        page.addView(View(context).apply{setBackgroundColor(Ds.BRAND)},LinearLayout.LayoutParams(dp(36),dp(3)).apply{topMargin=dp(8);bottomMargin=dp(14)})
        val running=summary.running;val waiting=summary.waiting;val done=summary.done;val failed=summary.failed
        page.addView(UiKit.card(context).apply{addView(UiKit.text(context,if(rtl)"نشطة $running  •  بانتظار التنفيذ $waiting  •  مكتملة $done  •  فاشلة $failed" else "$running active  •  $waiting waiting  •  $done completed  •  $failed failed",13f,Ds.teal(),true))})
        val filters=listOf("ALL" to if(rtl)"الكل" else "All","ACTIVE" to if(rtl)"النشطة" else "Active","WAITING" to if(rtl)"بانتظار التنفيذ" else "Waiting","FAILED" to if(rtl)"الفاشلة" else "Failed","CANCELLED" to if(rtl)"الملغاة" else "Cancelled","COMPLETED" to if(rtl)"المكتملة" else "Completed","RETRIED" to if(rtl)"اكتملت بعد إعادة المحاولة" else "Retried")
        val rail=android.widget.HorizontalScrollView(context).apply{isHorizontalScrollBarEnabled=false;clipToPadding=false;layoutDirection=direction;setPaddingRelative(dp(2),0,dp(8),0)};val filterRow=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;layoutDirection=direction}
        filters.forEach{(key,label)->filterRow.addView(UiKit.button(context,label,statusFilter==key){statusFilter=key;render(page)}.apply{isSelected=statusFilter==key;if(isSelected)contentDescription=label+if(rtl)"، محدد" else ", selected"},LinearLayout.LayoutParams(-2,dp(48)).apply{marginEnd=dp(6)})};rail.addView(filterRow);page.addView(rail,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(10)})
        val shown=tasks.filter{task->when(statusFilter){"ACTIVE"->task.status in setOf("Waiting","Running","Paused");"WAITING"->task.status=="Waiting";"FAILED"->task.status=="Failed";"CANCELLED"->task.status=="Cancelled";"COMPLETED"->task.status=="Completed";"RETRIED"->task.status=="Retried";else->true}}
        if(shown.isEmpty()){page.addView(UiKit.card(context).apply{addView(UiKit.text(context,if(rtl)"لا توجد عمليات في هذا القسم. ابدأ عملية من مدير الملفات وستظهر هنا." else "No operations in this view. Start one from the file manager and it will appear here.",15f,Ds.muted()).apply{accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE})});return}
        shown.forEach{task->
            expanded.putIfAbsent(task.id,task.status!="Completed")
            val isExpanded=expanded[task.id]==true;val percent=if(task.total<=0)0 else (task.completed*100/task.total).coerceIn(0,100);val color=statusColor(task.status)
            val status=when(task.status){"Waiting"->if(rtl)"بانتظار التنفيذ" else "Waiting";"Running"->if(rtl)"قيد التنفيذ" else "Running";"Paused"->if(rtl)"متوقفة مؤقتًا" else "Paused";"Completed"->if(rtl)"مكتملة" else "Completed";"Retried"->if(rtl)"اكتملت بعد إعادة المحاولة" else "Completed after retry";"Failed"->if(rtl)"فاشلة" else "Failed";"Cancelled"->if(rtl)"ملغاة" else "Cancelled";else->task.status}
            val card=UiKit.card(context).apply{setPadding(dp(15),dp(13),dp(15),dp(13))}
            val head=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
            head.addView(UiKit.text(context,typeLabel(task.type,rtl),16f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
            head.addView(UiKit.text(context,status,12f,color,true).apply{gravity=android.view.Gravity.CENTER;setPadding(dp(9),dp(4),dp(9),dp(4));background=android.graphics.drawable.GradientDrawable().apply{setColor(if(task.status=="Failed")0x332B1515 else if(task.status=="Waiting")0x33E3B321 else if(task.status=="Paused")0x339CA8A1 else if(task.status=="Completed")0x3368C58A else 0x3316B8A5);cornerRadius=dp(12).toFloat()}})
            card.addView(head)
            card.addView(UiKit.text(context,"$percent%  •  ${task.completed}/${task.total} ${if(rtl)"عنصر" else EnglishPlural.items(task.total)}",12f,Ds.muted()).apply{setPadding(0,dp(5),0,dp(1))})
            if(task.status!="Completed"){
                val bar=ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=percent;contentDescription=if(rtl)"تقدم العملية $percent%" else "Operation progress $percent%";progressTintList=OperationsProgressTints.of(color);progressBackgroundTintList=OperationsProgressTints.of(Ds.cardOutline())}
                card.addView(bar,LinearLayout.LayoutParams(-1,dp(7)).apply{topMargin=dp(5);bottomMargin=dp(4)})
            }
            if(isExpanded){
                card.addView(UiKit.text(context,"${if(rtl)"المصدر" else "Source"}: ${openAccount(task.source)}${if(task.source.contains(':'))" • ${task.source.substringAfter(':')}" else ""}",12f,Ds.muted()).apply{maxLines=3})
                if(task.target.isNotBlank())card.addView(UiKit.text(context,"${if(rtl)"الوجهة" else "Destination"}: ${task.target}",12f,Ds.muted()).apply{maxLines=3})
                val progress=lastProgress[task.id];val now=System.currentTimeMillis();var speed:Long?=null
                if(task.status=="Running"&&progress!=null){val elapsed=(now-progress.second).coerceAtLeast(1);val delta=(task.completed-progress.first).coerceAtLeast(0);if(delta>0)speed=delta*1000/elapsed}
                if(task.status=="Running")lastProgress[task.id]=task.completed to now
                if(speed!=null&&speed>0){val eta=((task.total-task.completed).coerceAtLeast(0)/speed).coerceAtLeast(0);card.addView(UiKit.text(context,"${if(rtl)"السرعة" else "Speed"}: $speed ${if(rtl)"عنصر/ثانية" else "items/s"}  •  ${if(rtl)"المتبقي تقريبًا" else "ETA"}: $eta ${if(rtl)"ثانية" else "s"}",12f,Ds.muted()))}
                if(task.error.isNotBlank())card.addView(UiKit.text(context,AppErrorMapper.userMessageFor(task.error,rtl),12f,Ds.danger()).apply{maxLines=6})
                card.addView(UiKit.text(context,"${if(rtl)"أُنشئت" else "Created"}: ${AppDateFormatter.format(task.created,dateFormat,rtl)}",11f,Ds.muted()))
            }
            val actions=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
            // Per-operation actions repeat on every card; name the operation
            // and its status so each control is unambiguous to a screen reader.
            val operationContext="${task.type.replace('_',' ')}، $status"
            val detailsLabel=if(isExpanded){if(rtl)"إخفاء التفاصيل" else "Hide details"}else{if(rtl)"عرض التفاصيل" else "Show details"}
            actions.addView(UiKit.button(context,detailsLabel){expanded[task.id]=!isExpanded;render(page)}.apply{textSize=12f*UiKit.textScale;minHeight=dp(48);contentDescription="$detailsLabel: $operationContext"},LinearLayout.LayoutParams(0,dp(48),1f))
            when(task.status){"Running"->actions.addView(UiKit.button(context,if(rtl)"إيقاف مؤقت" else "Pause"){queue.pause(task.id);render(page)}.apply{contentDescription="${if(rtl)"إيقاف مؤقت" else "Pause"}: $operationContext"},LinearLayout.LayoutParams(0,dp(48),1f));"Paused"->actions.addView(UiKit.button(context,if(rtl)"استئناف" else "Resume",true){queue.resume(task.id);render(page)}.apply{contentDescription="${if(rtl)"استئناف" else "Resume"}: $operationContext"},LinearLayout.LayoutParams(0,dp(48),1f));"Waiting"->Unit;else->Unit}
            if(task.status in setOf("Waiting","Running","Paused"))actions.addView(UiKit.button(context,if(rtl)"إلغاء العملية" else "Cancel operation"){confirmCancel(page,task.id,rtl)}.apply{contentDescription="${if(rtl)"إلغاء العملية" else "Cancel operation"}: $operationContext"},LinearLayout.LayoutParams(0,dp(48),.8f))
            if((task.status=="Failed"||task.status=="Cancelled")&&queue.canRetry(task.id))actions.addView(UiKit.button(context,if(rtl)"إعادة المحاولة" else "Retry",true){queue.retry(task.id);render(page)}.apply{contentDescription="${if(rtl)"إعادة المحاولة" else "Retry"}: $operationContext"},LinearLayout.LayoutParams(0,dp(48),1f))
            card.addView(actions,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)})
            page.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
        }
    }
    // Cancelling is not always reversible: retry is only offered when the
    // operation is persisted as safe to retry, so an accidental tap could
    // lose the remaining work with no way back. Confirm first and say so.
    private fun confirmCancel(page:LinearLayout,taskId:Long,rtl:Boolean){
        DialogThemes.builder(context)
            .setTitle(if(rtl)"إلغاء العملية؟" else "Cancel this operation?")
            .setMessage(if(rtl)"لن تكتمل العناصر المتبقية، وقد لا تكون إعادة المحاولة متاحة بعد الإلغاء." else "Remaining items will not finish, and retry may not be available after cancelling.")
            .setPositiveButton(if(rtl)"إلغاء العملية" else "Cancel operation"){_,_->queue.cancel(taskId);render(page)}
            .setNegativeButton(if(rtl)"الاحتفاظ بالعملية" else "Keep operation",null)
            .show()
    }
}

/** Formats an operation creation time with the render's shared [format]. */
internal fun formatOperationCreated(created: Long, format: java.text.DateFormat): String =
    format.format(java.util.Date(created))

/**
 * Shared progress-bar tint lists for the operations center.
 *
 * render() rebuilds every task card on each refresh (every 900 ms while a
 * task is active), and each non-completed card built two fresh
 * ColorStateList objects (each with its state and color arrays) for its
 * progress bar. The colors come from a finite set: statusColor() returns
 * one of a handful of status colors and Ds.cardOutline() one of three
 * theme variants, so the same few lists were re-allocated for every card
 * of every render. ColorStateList is immutable and ProgressBar only reads
 * it, so one shared instance per color is semantically identical. The
 * cache is keyed by the color value itself, so a theme change simply
 * selects (or creates) the entry for the new color; the size cap keeps it
 * bounded even if a future caller passes arbitrary colors, and clearing
 * is safe because live views keep their own reference.
 */
internal object OperationsProgressTints {
    private const val MAX_CACHED_TINTS = 32
    private val cache = HashMap<Int, android.content.res.ColorStateList>()

    @Synchronized
    fun of(color: Int): android.content.res.ColorStateList {
        cache[color]?.let { return it }
        if (cache.size >= MAX_CACHED_TINTS) cache.clear()
        return android.content.res.ColorStateList.valueOf(color).also { cache[color] = it }
    }
}
