package com.samavod.vod

import android.content.Context

object Contrast {
    private const val KEY="high_contrast"
    fun enabled(context:Context)=context.getSharedPreferences("samavod_settings",0).getBoolean(KEY,false)
    fun set(context:Context,value:Boolean){context.getSharedPreferences("samavod_settings",0).edit().putBoolean(KEY,value).apply();Ds.contrast=value}
    fun load(context:Context){Ds.contrast=enabled(context)}
}
