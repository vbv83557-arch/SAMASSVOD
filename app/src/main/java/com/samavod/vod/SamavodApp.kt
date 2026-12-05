package com.samavod.vod

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.hardware.*
import android.os.*
import android.view.PixelCopy
import java.io.ByteArrayOutputStream

class SamavodApp:Application(){
    override fun onCreate(){super.onCreate();AppLog.init(this)
        val previous=Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler{thread,error->try{val sender=PendingIntent.getBroadcast(this,0,Intent("dev.appmama.action.REPORT_CRASH").setPackage(packageName),PendingIntent.FLAG_IMMUTABLE);startActivity(Intent("dev.appmama.action.REPORT_CRASH").setPackage("dev.appmama").putExtra("dev.appmama.extra.PACKAGE",packageName).putExtra("dev.appmama.extra.SENDER",sender).putExtra("dev.appmama.extra.TRACE",error.stackTraceToString().take(20000)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}catch(_:Throwable){};if(previous!=null)previous.uncaughtException(thread,error)else{android.os.Process.killProcess(android.os.Process.myPid());kotlin.system.exitProcess(10)}}
        val installed=try{packageManager.getPackageInfo("dev.appmama",0);true}catch(_:Exception){false};if(installed)registerActivityLifecycleCallbacks(ShakeFeedback(this))
    }
    private class ShakeFeedback(private val app:Application):ActivityLifecycleCallbacks{
        private val sensors=app.getSystemService(SensorManager::class.java);private var listener:SensorEventListener?=null
        override fun onActivityResumed(activity:Activity){val sensor=sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?:return;var hits=0;var start=0L;var last=0L;listener=object:SensorEventListener{override fun onSensorChanged(e:SensorEvent){val(x,y,z)=e.values;if(x*x+y*y+z*z<26f*26f)return;val now=SystemClock.elapsedRealtime();if(now-last<200)return;if(now-start>1500){hits=0;start=now};last=now;if(++hits==3)send(activity)};override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}};sensors.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_UI)}
        private fun send(a:Activity){val v=a.window.decorView;if(v.width==0||v.height==0)return;val bmp=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888);PixelCopy.request(a.window,bmp,{result->if(result!=PixelCopy.SUCCESS)return@request;val scale=minOf(1f,1080f/maxOf(bmp.width,bmp.height));val small=Bitmap.createScaledBitmap(bmp,(bmp.width*scale).toInt().coerceAtLeast(1),(bmp.height*scale).toInt().coerceAtLeast(1),true);val bytes=ByteArrayOutputStream().also{small.compress(Bitmap.CompressFormat.JPEG,75,it)}.toByteArray();try{val sender=PendingIntent.getBroadcast(app,1,Intent("dev.appmama.action.SEND_FEEDBACK").setPackage(app.packageName),PendingIntent.FLAG_IMMUTABLE);a.startActivity(Intent("dev.appmama.action.SEND_FEEDBACK").setPackage("dev.appmama").putExtra("dev.appmama.extra.PACKAGE",app.packageName).putExtra("dev.appmama.extra.SENDER",sender).putExtra("dev.appmama.extra.SCREENSHOT",bytes))}catch(_:Throwable){}},Handler(Looper.getMainLooper()))}
        override fun onActivityPaused(activity:Activity){listener?.let{sensors?.unregisterListener(it)};listener=null};override fun onActivityCreated(a:Activity,b:Bundle?){};override fun onActivityStarted(a:Activity){};override fun onActivityStopped(a:Activity){};override fun onActivitySaveInstanceState(a:Activity,b:Bundle){};override fun onActivityDestroyed(a:Activity){}
    }
}
