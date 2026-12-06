package com.samavod.vod

import android.app.Application

/** Application bootstrap for the standalone SAMAVOD Android app. */
class SamavodApp:Application(){
    override fun onCreate(){
        super.onCreate()
        AppLog.init(this)
    }
}
