package com.samavod.vod

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object OperationNotifications {
    const val CHANNEL="samavod_operations"
    fun enabled(context:Context)=SettingsRepository(context).operationNotificationsEnabled()
    fun shouldNotify(context:Context,status:String):Boolean=
        SettingsRepository(context).shouldNotifyOperation(status)
    fun permissionGranted(context:Context)=Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
    // Operation notification IDs live in their own range so they can never
    // collide with the RemoteScanService foreground notification (73115):
    // a shared ID would let an operation update replace the scan FGS
    // notification (or vice versa).
    internal fun notificationId(taskId:Long):Int=100_000+(taskId.mod(1_000_000_000L)).toInt()
    /** Remove one task's notification; a no-op if it was never posted. */
    fun cancel(context:Context,taskId:Long){
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId(taskId))
    }
    /**
     * Sweep every operation notification this app posted. Call when the user
     * turns operation notifications off so no stale progress card remains;
     * other notifications (e.g. the scan foreground service) are untouched.
     */
    fun cancelAll(context:Context){
        val manager=context.getSystemService(NotificationManager::class.java)?:return
        manager.activeNotifications
            .filter{it.notification.channelId==CHANNEL&&OperationNotificationActionPolicy.isOperationNotificationId(it.id)}
            .forEach{manager.cancel(it.id)}
    }
    fun update(context:Context,task:FileOperation){
        // Disabled (master/sub-toggle/permission) must actively clear any
        // notification posted earlier, not silently leave it on screen.
        if(OperationNotificationActionPolicy.decide(shouldNotify(context,task.status),permissionGranted(context))==OperationNotificationActionPolicy.Action.CANCEL){
            cancel(context,task.id);return
        }
        val manager=context.getSystemService(NotificationManager::class.java)?:return
        if(!shouldNotify(context,task.status)){manager.cancel(notificationId(task.id));return}
        if(!permissionGranted(context))return
        val arabic=LanguageManager.rtl(context)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,NotificationTexts.operationsChannel(arabic),NotificationManager.IMPORTANCE_LOW))
        val percent=if(task.total>0)(task.completed*100/task.total).coerceIn(0,100) else 0
        val title=NotificationTexts.operationTitle(arabic,task.status,task.type,task.completed,task.total)
        val description=OperationNotificationTextPolicy.description(task.source,task.target,task.error,AppLog::redact)
        // Lock-screen (public) version carries no file names or paths at all.
        val publicVersion=android.app.Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle("File operation").build()
        val builder=android.app.Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle(title).setContentText(description).setOnlyAlertOnce(true).setAutoCancel(task.status in setOf("Completed","Failed","Cancelled")).setVisibility(android.app.Notification.VISIBILITY_PRIVATE).setPublicVersion(publicVersion)
        if(task.status in setOf("Running","Waiting","Paused"))builder.setProgress(100,percent,false).setSubText("$percent%  •  ${task.completed}/${task.total}") else builder.setProgress(0,0,false)
        manager.notify(notificationId(task.id),builder.build())
    }
}
