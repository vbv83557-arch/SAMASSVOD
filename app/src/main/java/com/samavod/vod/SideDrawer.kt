package com.samavod.vod

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

class SideDrawer(
    private val context:Context,
    private val active:Sections,
    private val counts:(Sections)->Int,
    private val close:()->Unit,
    private val navigate:(Sections)->Unit,
) {
    private fun dp(v:Int)=UiKit.dp(context,v)
    fun view():View {
        val direction = if (LanguageManager.rtl(context)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val scroll=ScrollView(context).apply {
            layoutDirection = direction
            isFillViewport = true
            setBackgroundColor(Ds.card())
        }
        val content=LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = direction
            setPadding(dp(16),dp(14),dp(16),dp(24))
        }
        val heading=LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = direction
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(UiKit.text(context,"▶  SAMAVOD",20f,Ds.BRAND,true),LinearLayout.LayoutParams(0,-2,1f))
        heading.addView(UiKit.button(context,"×",false){close()},LinearLayout.LayoutParams(dp(44),dp(42)))
        content.addView(heading)
        content.addView(UiKit.text(context,if(LanguageManager.rtl(context))"إدارة مكتبتك السحابية" else "Your cloud library",13f,Ds.muted()).apply{setPadding(dp(8),dp(2),dp(8),dp(16))})

        val groups=SideDrawerNavigation.groups(LanguageManager.rtl(context))
        groups.forEachIndexed{index,navGroup->
            val title=navGroup.title
            val sections=navGroup.sections
            val expanded=booleanArrayOf(sections.contains(active)||index==0)
            val group=LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = direction
            }
            val entries=LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = direction
            }
            fun fill(){entries.removeAllViews();if(expanded[0])sections.forEach{section->
                val label=Tr.text(context,section.key);val count=counts(section);val selected=section==active
                val row=LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutDirection = direction
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12),0,dp(12),0)
                    background=GradientDrawable().apply{setColor(if(selected)Ds.subtle() else android.graphics.Color.TRANSPARENT);cornerRadius=dp(14).toFloat();if(selected)setStroke(dp(1),Ds.teal())}
                }
                row.addView(UiKit.text(context,"${section.icon}  $label",15f,if(selected)Ds.ink() else Ds.muted(),selected),LinearLayout.LayoutParams(0,dp(48),1f))
                if(count>0)row.addView(UiKit.text(context,count.toString(),12f,Ds.teal(),true).apply{gravity=Gravity.CENTER})
                row.setOnClickListener{navigate(section)};entries.addView(row,LinearLayout.LayoutParams(-1,dp(48)).apply{bottomMargin=dp(3)})
            }}
            val toggle=UiKit.button(context,"${if(LanguageManager.rtl(context))"⌄" else "⌄"}  $title",false){expanded[0]=!expanded[0];fill()}.apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL;setTextColor(Ds.teal())}
            group.addView(toggle);group.addView(entries);fill();content.addView(group)
        }
        scroll.addView(content);return scroll
    }
}
