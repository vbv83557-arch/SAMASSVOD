package com.samavod.vod

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.*

object UiKit {
    var textScale:Float=1f
    var iconScale:Float=1f
    var pageSize:Int=100
    var animationsEnabled:Boolean=true
    fun shouldAnimate():Boolean = MotionPolicy.shouldAnimate(animationsEnabled, android.animation.ValueAnimator.areAnimatorsEnabled())
    fun dp(c: Context, value: Int): Int = (value * c.resources.displayMetrics.density + 0.5f).toInt()
    fun font(c: Context): Typeface = try { Typeface.createFromAsset(c.assets, "cairo_vf.ttf") } catch (_: Exception) { Typeface.create("sans-serif", Typeface.NORMAL) }
    fun styleInput(input: EditText) { input.setTextColor(Ds.ink()); input.setHintTextColor(Ds.muted()); input.typeface=font(input.context); input.textSize=15f*textScale; input.minHeight=dp(input.context,48); input.background=GradientDrawable().apply{setColor(Ds.subtle());setStroke(dp(input.context,1),Ds.cardOutline());cornerRadius=dp(input.context,14).toFloat()}; input.setPadding(dp(input.context,14),dp(input.context,10),dp(input.context,14),dp(input.context,10)) }
    fun text(c: Context, value: String, size: Float = 15f, color: Int = Ds.ink(), bold: Boolean = false): TextView = TextView(c).apply { text=value; textSize=size*textScale; setTextColor(color); typeface=Typeface.create(font(c), if (bold) Typeface.BOLD else Typeface.NORMAL); gravity=if (LanguageManager.rtl(c)) Gravity.RIGHT or Gravity.CENTER_VERTICAL else Gravity.LEFT or Gravity.CENTER_VERTICAL; setPadding(0,dp(c,2),0,dp(c,2)); if(size>=20f) letterSpacing=-0.015f }
    fun card(c: Context): LinearLayout = LinearLayout(c).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(c,18),dp(c,16),dp(c,18),dp(c,16)); background=GradientDrawable().apply { setColor(Ds.card()); setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,22).toFloat() }; elevation=dp(c,2).toFloat(); clipToOutline=true }
    fun button(c: Context, label: String, primary: Boolean = false, action: () -> Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textSize=14f*textScale; minHeight=dp(c,46); typeface=Typeface.create(font(c),Typeface.BOLD); setTextColor(if(primary) 0xFF102A24.toInt() else Ds.ink()); setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8)); val shape=GradientDrawable().apply { setColor(if(primary) Ds.BRAND else Ds.subtle()); if(!primary) setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,14).toFloat() }; background=RippleDrawable(ColorStateList.valueOf(if(primary)0x44FFFFFF else 0x22000000),shape,null); isClickable=true; isFocusable=true; setOnClickListener{action()} }
    fun dangerButton(c: Context, label:String, action:()->Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textSize=14f*textScale; minHeight=dp(c,46); typeface=Typeface.create(font(c),Typeface.BOLD); setTextColor(0xFFFFFFFF.toInt()); setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8)); val shape=GradientDrawable().apply { setColor(Ds.RED); cornerRadius=dp(c,14).toFloat() }; background=RippleDrawable(ColorStateList.valueOf(0x44FFFFFF),shape,null); setOnClickListener{action()} }
    fun row(c: Context, vararg children: View) = LinearLayout(c).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; children.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply{marginStart=dp(c,4);marginEnd=dp(c,4)}) } }
    fun chip(c: Context, label:String, active:Boolean=false, action:()->Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textSize=12f*textScale; minHeight=dp(c,38); typeface=Typeface.create(font(c),Typeface.BOLD); setTextColor(if(active) 0xFF102A24.toInt() else Ds.ink()); setPadding(dp(c,12),dp(c,6),dp(c,12),dp(c,6)); val shape=GradientDrawable().apply{setColor(if(active) Ds.teal() else Ds.subtle()); if(!active) setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,20).toFloat()}; background=RippleDrawable(ColorStateList.valueOf(0x22000000),shape,null); setOnClickListener{action()} }
}
