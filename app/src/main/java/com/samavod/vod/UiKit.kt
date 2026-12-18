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
    const val MIN_TEXT_SIZE_SP:Float=12f
    var textScale:Float=1f
    var iconScale:Float=1f
    var pageSize:Int=100
    var animationsEnabled:Boolean=true
    /** Re-seed the display globals from persisted settings (startup, restore/import). Values are re-clamped so a corrupt snapshot cannot break layout. */
    internal fun applySettings(settings:AppSettings){
        textScale=SettingsPolicy.textScale(settings.textScale)
        iconScale=SettingsPolicy.iconScale(settings.iconScale)
        pageSize=SettingsPolicy.pageSize(settings.pageSize)
        animationsEnabled=settings.animationsEnabled
    }
    /** Fresh re-read + apply, for callers outside MainActivity after settings change on disk. */
    internal fun refreshFrom(repository:SettingsRepository){
        textScale=repository.textScale();iconScale=repository.iconScale()
        pageSize=repository.pageSize();animationsEnabled=repository.animationsEnabled()
    }
    // Ripple colours are two compile-time constants, yet every button/chip
    // built a fresh ColorStateList (with its state/colour arrays) for them.
    // ColorStateList is immutable and RippleDrawable only reads it, so one
    // shared instance per colour is exactly what each caller already got.
    // The GradientDrawable shape and RippleDrawable themselves stay
    // per-view: they carry bounds and theme colours. No Context is needed
    // to build these, so sharing them cannot leak an Activity.
    private val rippleOnPrimary:ColorStateList=ColorStateList.valueOf(0x44FFFFFF)
    private val rippleOnSurface:ColorStateList=ColorStateList.valueOf(0x22000000)
    internal fun rippleColorStateList(onPrimary:Boolean):ColorStateList =
        if(onPrimary) rippleOnPrimary else rippleOnSurface
    fun shouldAnimate():Boolean = MotionPolicy.shouldAnimate(animationsEnabled, android.animation.ValueAnimator.areAnimatorsEnabled())
    fun dp(c: Context, value: Int): Int = (value * c.resources.displayMetrics.density + 0.5f).toInt()
    // The Cairo variable font is opened and parsed once and shared by every
    // view. Previously font() ran createFromAsset on every call, and text(),
    // button(), dangerButton(), chip() and styleInput() each called it (plus
    // a fresh Typeface.create for bold), so rendering a listing of N entries
    // re-opened and re-parsed the same asset several times per entry; the
    // host's per-render TextView styling walk paid it again per view. The
    // asset is app-global, so one cached instance (and one cached bold
    // derivation) is exactly what every caller already received, just shared.
    // A failed load caches the same sans-serif fallback the old code built
    // per call, so a missing asset behaves identically, only without retrying
    // the open for every view.
    @Volatile private var cachedFont: Typeface? = null
    @Volatile private var cachedBoldFont: Typeface? = null
    fun font(c: Context): Typeface = cachedFont ?: synchronized(this) {
        cachedFont ?: loadFont(c).also { cachedFont = it }
    }
    private fun loadFont(c: Context): Typeface = try {
        Typeface.createFromAsset(c.assets, "cairo_vf.ttf")
    } catch (_: Exception) {
        Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private fun boldFont(c: Context): Typeface = cachedBoldFont ?: synchronized(this) {
        cachedBoldFont ?: Typeface.create(font(c), Typeface.BOLD).also { cachedBoldFont = it }
    }
    fun styleInput(input: EditText) { input.setTextColor(Ds.ink()); input.setHintTextColor(Ds.muted()); input.typeface=font(input.context); input.textSize=15f*textScale; input.minHeight=dp(input.context,48); input.background=GradientDrawable().apply{setColor(Ds.subtle());setStroke(dp(input.context,1),Ds.cardOutline());cornerRadius=dp(input.context,14).toFloat()}; input.setPadding(dp(input.context,14),dp(input.context,10),dp(input.context,14),dp(input.context,10)); input.gravity=Gravity.START or Gravity.CENTER_VERTICAL; input.textDirection=View.TEXT_DIRECTION_FIRST_STRONG }
    fun text(c: Context, value: String, size: Float = 15f, color: Int = Ds.ink(), bold: Boolean = false): TextView = TextView(c).apply { text=value; textSize=size.coerceAtLeast(MIN_TEXT_SIZE_SP)*textScale; setTextColor(color); typeface=if (bold) boldFont(c) else font(c); gravity=Gravity.START or Gravity.CENTER_VERTICAL; textDirection=View.TEXT_DIRECTION_FIRST_STRONG; setPadding(0,dp(c,2),0,dp(c,2)); if(size>=20f && value.none{it in '\u0600'..'\u06FF' || it in '\uFB50'..'\uFEFF'}) letterSpacing=-0.015f }
    fun card(c: Context): LinearLayout = LinearLayout(c).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(c,18),dp(c,16),dp(c,18),dp(c,16)); background=GradientDrawable().apply { setColor(Ds.card()); setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,22).toFloat() }; elevation=dp(c,2).toFloat(); clipToOutline=true }
    fun button(c: Context, label: String, primary: Boolean = false, action: () -> Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textDirection=View.TEXT_DIRECTION_FIRST_STRONG; textSize=14f*textScale; minHeight=dp(c,48); typeface=boldFont(c); setTextColor(if(primary) 0xFF102A24.toInt() else Ds.ink()); setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8)); val shape=GradientDrawable().apply { setColor(if(primary) Ds.BRAND else Ds.subtle()); if(!primary) setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,14).toFloat() }; background=RippleDrawable(rippleColorStateList(primary),shape,null); isClickable=true; isFocusable=true; setOnClickListener{action()} }
    fun dangerButton(c: Context, label:String, action:()->Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textDirection=View.TEXT_DIRECTION_FIRST_STRONG; textSize=14f*textScale; minHeight=dp(c,48); typeface=boldFont(c); setTextColor(0xFFFFFFFF.toInt()); setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8)); val shape=GradientDrawable().apply { setColor(Ds.dangerBg()); cornerRadius=dp(c,14).toFloat() }; background=RippleDrawable(rippleColorStateList(true),shape,null); setOnClickListener{action()} }
    fun row(c: Context, vararg children: View) = LinearLayout(c).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; children.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply{marginStart=dp(c,4);marginEnd=dp(c,4)}) } }
    fun chip(c: Context, label:String, active:Boolean=false, action:()->Unit): TextView = TextView(c).apply { text=label; gravity=Gravity.CENTER; textDirection=View.TEXT_DIRECTION_FIRST_STRONG; textSize=12f*textScale; minHeight=dp(c,48); typeface=boldFont(c); setTextColor(if(active) (if(Ds.dark||Ds.contrast) 0xFF102A24.toInt() else 0xFFFFFFFF.toInt()) else Ds.ink()); setPadding(dp(c,12),dp(c,6),dp(c,12),dp(c,6)); val shape=GradientDrawable().apply{setColor(if(active) Ds.teal() else Ds.subtle()); if(!active) setStroke(dp(c,1),Ds.cardOutline()); cornerRadius=dp(c,20).toFloat()}; background=RippleDrawable(rippleColorStateList(false),shape,null); setOnClickListener{action()} }
}
