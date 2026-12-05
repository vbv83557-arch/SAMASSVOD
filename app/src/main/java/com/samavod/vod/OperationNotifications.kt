package com.samavod.vod

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object OperationNotifications {
    const val CHANNEL="samavod_operations"
    fun enabled(context:Context)=context.getSharedPreferences("samavod_settings",0).getBoolean("operation_notifications",false)
    fun permissionGranted(context:Context)=Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
    fun update(context:Context,task:FileOperation){
        if(!enabled(context)||!permissionGranted(context))return
        val manager=context.getSystemService(NotificationManager::class.java)?:return
        if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel(CHANNEL,"File operations",NotificationManager.IMPORTANCE_LOW))
        val percent=if(task.total>0)(task.completed*100/task.total).coerceIn(0,100) else 0
        val title=when(task.status){"Completed"->"Operation completed";"Failed"->"Operation failed";"Cancelled"->"Operation cancelled";"Paused"->"Operation paused";else->task.type}
        val description=buildString{append(task.source);if(task.target.isNotBlank())append(" → ").append(task.target);if(task.error.isNotBlank())append(" • ").append(AppLog.redact(task.error))}
        val builder=android.app.Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_upload).setContentTitle(title).setContentText(description).setOnlyAlertOnce(true).setAutoCancel(task.status in setOf("Completed","Failed","Cancelled"))
        if(task.status in setOf("Running","Waiting","Paused"))builder.setProgress(100,percent,false).setSubText("$percent%  •  ${task.completed}/${task.total}") else builder.setProgress(0,0,false)
        manager.notify((task.id%Int.MAX_VALUE).toInt(),builder.build())
    }
}
