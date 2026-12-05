package com.samavod.vod

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.hardware.*
import android.os.*
import android.view.PixelCopy
import java.io.ByteArrayOutputStream

internal object ExternalFeedbackConsent {
    private const val PREFS = "samavod_settings"
    const val CRASH_REPORTS_KEY = "external_crash_reports"
    const val SHAKE_FEEDBACK_KEY = "external_shake_feedback"

    fun crashReportsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(CRASH_REPORTS_KEY, false)

    fun shakeFeedbackEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(SHAKE_FEEDBACK_KEY, false)
}

class SamavodApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            if (ExternalFeedbackConsent.crashReportsEnabled(this)) {
                try {
                    val sender = PendingIntent.getBroadcast(
                        this,
                        0,
                        Intent("dev.appmama.action.REPORT_CRASH").setPackage(packageName),
                        PendingIntent.FLAG_IMMUTABLE,
                    )
                    startActivity(
                        Intent("dev.appmama.action.REPORT_CRASH")
                            .setPackage("dev.appmama")
                            .putExtra("dev.appmama.extra.PACKAGE", packageName)
                            .putExtra("dev.appmama.extra.SENDER", sender)
                            .putExtra("dev.appmama.extra.TRACE", error.stackTraceToString().take(20_000))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } catch (_: Throwable) {
                    // Reporting is optional; always delegate to Android's previous crash handler.
                }
            }
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }

        val installed = try {
            packageManager.getPackageInfo("dev.appmama", 0)
            true
        } catch (_: Exception) {
            false
        }
        if (installed) registerActivityLifecycleCallbacks(ShakeFeedback(this))
    }

    private class ShakeFeedback(private val app: Application) : ActivityLifecycleCallbacks {
        private val sensors = app.getSystemService(SensorManager::class.java)
        private var listener: SensorEventListener? = null

        override fun onActivityResumed(activity: Activity) {
            stopListening()
            if (!ExternalFeedbackConsent.shakeFeedbackEnabled(app)) return
            val sensor = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            var hits = 0
            var start = 0L
            var last = 0L
            listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (!ExternalFeedbackConsent.shakeFeedbackEnabled(app)) return
                    val (x, y, z) = event.values
                    if (x * x + y * y + z * z < 26f * 26f) return
                    val now = SystemClock.elapsedRealtime()
                    if (now - last < 200) return
                    if (now - start > 1_500) {
                        hits = 0
                        start = now
                    }
                    last = now
                    if (++hits == 3) send(activity)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }

        private fun send(activity: Activity) {
            if (!ExternalFeedbackConsent.shakeFeedbackEnabled(app)) return
            val view = activity.window.decorView
            if (view.width == 0 || view.height == 0) return
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            PixelCopy.request(
                activity.window,
                bitmap,
                { result ->
                    if (result != PixelCopy.SUCCESS ||
                        !ExternalFeedbackConsent.shakeFeedbackEnabled(app)
                    ) {
                        bitmap.recycle()
                        return@request
                    }
                    val scale = minOf(1f, 1_080f / maxOf(bitmap.width, bitmap.height))
                    val small = Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                    val bytes = ByteArrayOutputStream().also {
                        small.compress(Bitmap.CompressFormat.JPEG, 75, it)
                    }.toByteArray()
                    bitmap.recycle()
                    if (small !== bitmap) small.recycle()
                    try {
                        val sender = PendingIntent.getBroadcast(
                            app,
                            1,
                            Intent("dev.appmama.action.SEND_FEEDBACK").setPackage(app.packageName),
                            PendingIntent.FLAG_IMMUTABLE,
                        )
                        activity.startActivity(
                            Intent("dev.appmama.action.SEND_FEEDBACK")
                                .setPackage("dev.appmama")
                                .putExtra("dev.appmama.extra.PACKAGE", app.packageName)
                                .putExtra("dev.appmama.extra.SENDER", sender)
                                .putExtra("dev.appmama.extra.SCREENSHOT", bytes),
                        )
                    } catch (_: Throwable) {
                        // Feedback is optional and must not interrupt the app.
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }

        private fun stopListening() {
            listener?.let { sensors?.unregisterListener(it) }
            listener = null
        }

        override fun onActivityPaused(activity: Activity) = stopListening()
        override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
