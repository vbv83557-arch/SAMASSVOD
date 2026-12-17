package com.samavod.vod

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
        val scroll=ScrollView(context).apply{isFillViewport=true}
        val page=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(16),dp(18),dp(24))}
        scroll.addView(page)
        val refresher=object:Runnable{override fun run(){if(scroll.isAttachedToWindow){val tasks=db.tasks();val summary=OperationsCenterSummary.summarize(tasks);if(summary.signature!=lastSignature){render(page,tasks)};if(summary.hasActive)handler.postDelayed(this,900)}}}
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
    private fun statusColor(status:String)=when(status){"Running"->Ds.teal();"Waiting"->Ds.BRAND;"Completed","Retried"->0xFF68C58A.toInt();"Failed"->Ds.RED;"Paused"->0xFF9CA8A1.toInt();"Cancelled"->Ds.muted();else->Ds.muted()}
    private fun render(page:LinearLayout,tasks:List<FileOperation> = db.tasks()){
        val summary=OperationsCenterSummary.summarize(tasks);lastSignature=summary.signature
        page.removeAllViews();val rtl=LanguageManager.rtl(context)
        // One date formatter per render, created lazily on the first expanded
        // card: getDateTimeInstance() builds a fresh DateFormat (with locale
        // lookup) and was previously called once per expanded task on every
        // render, including the 900 ms refresh renders while work is active.
        // A fresh instance per render keeps locale changes effective, exactly
        // as creating one per card did.
        val createdFormat by lazy { java.text.DateFormat.getDateTimeInstance() }
        page.addView(UiKit.text(context,if(rtl)"مركز العمليات" else "Operations center",26f,Ds.ink(),true))
        page.addView(UiKit.text(context,if(rtl)"تابع العمل الجاري وراجع النتائج السابقة." else "Track active work and review recent results.",14f,Ds.muted()))
        page.addView(View(context).apply{setBackgroundColor(Ds.BRAND)},LinearLayout.LayoutParams(dp(36),dp(3)).apply{topMargin=dp(8);bottomMargin=dp(14)})
        val running=summary.running;val waiting=summary.waiting;val done=summary.done;val failed=summary.failed
        page.addView(UiKit.card(context).apply{addView(UiKit.text(context,if(rtl)"نشطة $running  •  انتظار $waiting  •  مكتملة $done  •  فاشلة $failed" else "$running active  •  $waiting waiting  •  $done completed  •  $failed failed",13f,Ds.teal(),true))})
        val filters=listOf("ALL" to if(rtl)"الكل" else "All","ACTIVE" to if(rtl)"النشطة" else "Active","WAITING" to if(rtl)"بانتظار" else "Waiting","FAILED" to if(rtl)"الفاشلة" else "Failed","CANCELLED" to if(rtl)"الملغاة" else "Cancelled","COMPLETED" to if(rtl)"المكتملة" else "Completed","RETRIED" to if(rtl)"اكتملت بعد إعادة المحاولة" else "Retried")
        val rail=android.widget.HorizontalScrollView(context).apply{isHorizontalScrollBarEnabled=false;clipToPadding=false;setPadding(dp(2),0,dp(8),0)};val filterRow=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL}
        filters.forEach{(key,label)->filterRow.addView(UiKit.button(context,label,statusFilter==key){statusFilter=key;render(page)},LinearLayout.LayoutParams(-2,dp(42)).apply{marginEnd=dp(6)})};rail.addView(filterRow);page.addView(rail,LinearLayout.LayoutParams(-1,dp(46)).apply{bottomMargin=dp(10)})
        val shown=tasks.filter{task->when(statusFilter){"ACTIVE"->task.status=="Waiting"||task.status=="Running"||task.status=="Paused";"WAITING"->task.status=="Waiting";"FAILED"->task.status=="Failed";"CANCELLED"->task.status=="Cancelled";"COMPLETED"->task.status=="Completed";"RETRIED"->task.status=="Retried";else->true}}
        if(shown.isEmpty()){page.addView(UiKit.card(context).apply{addView(UiKit.text(context,if(rtl)"لا توجد عمليات في هذا القسم." else "No operations in this view.",15f,Ds.muted()))});return}
        shown.forEach{task->
            expanded.putIfAbsent(task.id,task.status!="Completed")
            val isExpanded=expanded[task.id]==true;val percent=if(task.total<=0)0 else (task.completed*100/task.total).coerceIn(0,100);val color=statusColor(task.status)
            val status=when(task.status){"Waiting"->if(rtl)"بانتظار التنفيذ" else "Waiting";"Running"->if(rtl)"قيد التنفيذ" else "Running";"Paused"->if(rtl)"متوقف مؤقتاً" else "Paused";"Completed"->if(rtl)"مكتملة" else "Completed";"Retried"->if(rtl)"اكتملت بعد إعادة المحاولة" else "Completed by retry";"Failed"->if(rtl)"فاشلة" else "Failed";"Cancelled"->if(rtl)"ملغاة" else "Cancelled";else->task.status}
            val card=UiKit.card(context).apply{setPadding(dp(15),dp(13),dp(15),dp(13))}
            val head=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
            head.addView(UiKit.text(context,task.type.replace('_',' '),16f,Ds.ink(),true),LinearLayout.LayoutParams(0,-2,1f))
            head.addView(UiKit.text(context,status,12f,color,true).apply{gravity=android.view.Gravity.CENTER;setPadding(dp(9),dp(4),dp(9),dp(4));background=android.graphics.drawable.GradientDrawable().apply{setColor(if(task.status=="Failed")0x332B1515 else if(task.status=="Waiting")0x33E3B321 else if(task.status=="Paused")0x339CA8A1 else if(task.status=="Completed")0x3368C58A else 0x3316B8A5);cornerRadius=dp(12).toFloat()}})
            card.addView(head)
            card.addView(UiKit.text(context,"$percent%  •  ${task.completed}/${task.total} ${if(rtl)"عنصر" else "items"}",12f,Ds.muted()).apply{setPadding(0,dp(5),0,dp(1))})
            if(task.status!="Completed"){
                val bar=ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=percent;progressTintList=android.content.res.ColorStateList.valueOf(color);progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Ds.cardOutline())}
                card.addView(bar,LinearLayout.LayoutParams(-1,dp(7)).apply{topMargin=dp(5);bottomMargin=dp(4)})
            }
            if(isExpanded){
                card.addView(UiKit.text(context,"${if(rtl)"المصدر" else "Source"}: ${openAccount(task.source)}${if(task.source.contains(':'))" • ${task.source.substringAfter(':')}" else ""}",12f,Ds.muted()).apply{maxLines=3})
                if(task.target.isNotBlank())card.addView(UiKit.text(context,"${if(rtl)"الوجهة" else "Destination"}: ${task.target}",12f,Ds.muted()).apply{maxLines=3})
                val progress=lastProgress[task.id];val now=System.currentTimeMillis();var speed:Long?=null
                if(task.status=="Running"&&progress!=null){val elapsed=(now-progress.second).coerceAtLeast(1);val delta=(task.completed-progress.first).coerceAtLeast(0);if(delta>0)speed=delta*1000/elapsed}
                if(task.status=="Running")lastProgress[task.id]=task.completed to now
                if(speed!=null&&speed>0){val eta=((task.total-task.completed).coerceAtLeast(0)/speed).coerceAtLeast(0);card.addView(UiKit.text(context,"${if(rtl)"السرعة" else "Speed"}: $speed ${if(rtl)"عنصر/ثانية" else "items/s"}  •  ETA: $eta ${if(rtl)"ث" else "s"}",12f,Ds.muted()))}
                if(task.error.isNotBlank())card.addView(UiKit.text(context,task.error,12f,Ds.RED).apply{maxLines=6})
                card.addView(UiKit.text(context,formatOperationCreated(task.created,createdFormat),11f,Ds.muted()))
            }
            val actions=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
            actions.addView(UiKit.button(context,if(isExpanded){if(rtl)"إخفاء التفاصيل" else "Hide details"}else{if(rtl)"التفاصيل" else "Details"}){expanded[task.id]=!isExpanded;render(page)}.apply{textSize=12f*UiKit.textScale;minHeight=dp(40)},LinearLayout.LayoutParams(0,dp(42),1f))
            when(task.status){"Running"->actions.addView(UiKit.button(context,if(rtl)"إيقاف مؤقت" else "Pause"){queue.pause(task.id);render(page)},LinearLayout.LayoutParams(0,dp(42),1f));"Paused"->actions.addView(UiKit.button(context,if(rtl)"استئناف" else "Resume",true){queue.resume(task.id);render(page)},LinearLayout.LayoutParams(0,dp(42),1f));"Waiting"->Unit;else->Unit}
            if(task.status=="Waiting"||task.status=="Running"||task.status=="Paused")actions.addView(UiKit.button(context,if(rtl)"إلغاء" else "Cancel"){queue.cancel(task.id);render(page)},LinearLayout.LayoutParams(0,dp(42),.8f))
            if((task.status=="Failed"||task.status=="Cancelled")&&queue.canRetry(task.id))actions.addView(UiKit.button(context,if(rtl)"إعادة المحاولة" else "Retry",true){queue.retry(task.id);render(page)},LinearLayout.LayoutParams(0,dp(42),1f))
            card.addView(actions,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(7)})
            page.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(9)})
        }
    }
}

/** Formats an operation creation time with the render's shared [format]. */
internal fun formatOperationCreated(created: Long, format: java.text.DateFormat): String =
    format.format(java.util.Date(created))
