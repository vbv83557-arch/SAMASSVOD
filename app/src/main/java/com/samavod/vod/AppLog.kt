package com.samavod.vod

import android.content.Context

object AppLog {
    private var db: ScanDatabase?=null
    private val secrets=Regex("(?i)(authorization|token|password|cookie|set-cookie|api[_-]?key|secret)(\"?\\s*[:=]\\s*)(?:bearer\\s+)?(?:\"[^\"]*\"|'[^']*'|[^\\s,;}]+)")
    private val cookieHeader=Regex("(?im)(set-cookie|cookie)(\\s*:\\s*)[^\\r\\n]+")
    private val userinfo=Regex("(?i)(https?://)[^/@\\s:]+(?::[^/@\\s]*)?@")
    private val querySecrets=Regex("(?i)([?&](?:access_token|token|api[_-]?key|password|secret|sign|signature)=)[^&#\\s]+")
    fun init(c:Context){db=ScanDatabase(c.applicationContext)}
    fun info(action:String,detail:String){try{db?.operation(redact(action),redact(detail))}catch(_:Exception){}}
    fun error(action:String,e:Throwable){info("ERROR:$action",e.message?:e.javaClass.simpleName)}
    fun redact(value:String):String{val assignments=secrets.replace(value){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"};val cookies=cookieHeader.replace(assignments){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"};return querySecrets.replace(userinfo.replace(cookies){"${it.groupValues[1]}[redacted]@"}){"${it.groupValues[1]}[redacted]"}}
    fun entries()=db?.logs().orEmpty()
    fun clear(){db?.clearLogs()}
}
