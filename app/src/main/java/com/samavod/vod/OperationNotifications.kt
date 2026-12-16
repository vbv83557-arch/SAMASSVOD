package com.samavod.vod

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object OperationNotifications {
    const val CHANNEL="samavod_operations"
    fun enabled(context:Context)=SettingsRepository(context).read().operationNotifications
    fun shouldNotify(context:Context,status:String):Boolean{
        val settings=SettingsRepository(context).read()
        return SettingsPolicy.shouldNotifyOperation(
            status,settings.operationNotifications,settings.operationNotificationProgress,
            settings.operationNotificationCompletion,settings.operationNotificationFailure)
    }
    fun permissionGranted(context:Context)=Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
    // Operation notification IDs live in their own range so they can never
    // collide with the RemoteScanService foreground notification (73115):
    // a shared ID would let an operation update replace the scan FGS
    // notification (or vice versa).
    internal fun notificationId(taskId:Long):Int=100_000+(taskId.mod(1_000_000_000L)).toInt()
    fun update(context:Context,task:FileOperation){
        if(!shouldNotify(context,task.status)||!permissionGranted(context))return
        val manager=context.getSystemService(NotificationManager::class.java)?:return
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel(CHANNEL,"File operations",NotificationManager.IMPORTANCE_LOW))
        val percent=if(task.total>0)(task.completed*100/task.total).coerceIn(0,100) else 0
        val title=when(task.status){"Completed"->"Operation completed";"Failed"->"Operation failed";"Cancelled"->"Operation cancelled";"Paused"->"Operation paused";else->task.type}
        val description=buildString{append(task.source);if(task.target.isNotBlank())append(" → ").append(task.target);if(task.error.isNotBlank())append(" • ").append(AppLog.redact(task.error))}
        val builder=android.app.Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle(title).setContentText(description).setOnlyAlertOnce(true).setAutoCancel(task.status in setOf("Completed","Failed","Cancelled"))
        if(task.status in setOf("Running","Waiting","Paused"))builder.setProgress(100,percent,false).setSubText("$percent%  •  ${task.completed}/${task.total}") else builder.setProgress(0,0,false)
        manager.notify(notificationId(task.id),builder.build())
    }
}
