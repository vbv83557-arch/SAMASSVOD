package com.samavod.vod

import java.net.HttpURLConnection
import java.net.URL

data class ConnectionConfig(val baseUrl:String,val token:String="")
class RequestCancellation {
    @Volatile private var connection:HttpURLConnection?=null
    @Volatile var isCancelled:Boolean=false;private set
    @Synchronized fun attach(value:HttpURLConnection){connection=value;if(isCancelled)value.disconnect()}
    @Synchronized fun detach(value:HttpURLConnection){if(connection===value)connection=null}
    fun cancel(){
        val active=synchronized(this){isCancelled=true;connection.also{connection=null}}
        active?.let{conn->Thread({try{conn.disconnect()}catch(_:Exception){}},"openlist-request-cancel").apply{isDaemon=true;start()}}
    }
    fun throwIfCancelled(){if(isCancelled||Thread.currentThread().isInterrupted)throw InterruptedException("Request cancelled")}
}
object Connection {
    /** True only when [target] has the same scheme, host and port as [baseUrl]. The OpenList token must never be sent anywhere else. */
    internal fun sameOrigin(baseUrl:String,target:String):Boolean=try{
        val a=URL(baseUrl.trim());val b=URL(target.trim())
        a.protocol.equals(b.protocol,true)&&a.host.isNotEmpty()&&a.host.equals(b.host,true)&&(if(a.port!=-1)a.port else a.defaultPort)==(if(b.port!=-1)b.port else b.defaultPort)
    }catch(_:Exception){false}
    fun request(config:ConnectionConfig,path:String,method:String="GET",body:String?=null,cancellation:RequestCancellation?=null):String {
        val url=URL(config.baseUrl.trimEnd('/')+path);val conn=url.openConnection() as HttpURLConnection
        cancellation?.throwIfCancelled();cancellation?.attach(conn)
        try {conn.requestMethod=method;conn.connectTimeout=12000;conn.readTimeout=20000;conn.setRequestProperty("Accept","application/json");if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token);if(body!=null){conn.doOutput=true;conn.setRequestProperty("Content-Type","application/json");conn.outputStream.use{it.write(body.toByteArray())}};cancellation?.throwIfCancelled();val code=conn.responseCode;val stream=if(code in 200..299)conn.inputStream else conn.errorStream;val result=stream?.bufferedReader()?.use{it.readText()}.orEmpty();cancellation?.throwIfCancelled();if(code !in 200..299)throw IllegalStateException("HTTP $code: ${result.take(300)}");return result} finally {cancellation?.detach(conn);conn.disconnect()}
    }
    /** Redirects are followed manually so the Authorization header is only sent to the OpenList origin, never to a storage/CDN host. */
    fun download(config:ConnectionConfig,source:String,destination:java.io.OutputStream){
        var target=source;var hops=0
        while(true){
            val conn=URL(target).openConnection() as HttpURLConnection
            try{
                conn.instanceFollowRedirects=false;conn.connectTimeout=12000;conn.readTimeout=30000
                if(config.token.isNotBlank()&&sameOrigin(config.baseUrl,target))conn.setRequestProperty("Authorization",config.token)
                val code=conn.responseCode
                if(code==301||code==302||code==303||code==307||code==308){
                    val next=conn.getHeaderField("Location")?:throw IllegalStateException("HTTP $code without Location")
                    if(++hops>5)throw IllegalStateException("Too many redirects")
                    target=URL(URL(target),next).toString();continue
                }
                if(code !in 200..299)throw IllegalStateException("HTTP $code")
                conn.inputStream.use{it.copyTo(destination)};return
            }finally{conn.disconnect()}
        }
    }
    fun upload(config:ConnectionConfig,path:String,input:java.io.InputStream,length:Long,mime:String="application/octet-stream"):String{val conn=(URL(config.baseUrl.trimEnd('/')+"/api/fs/put").openConnection() as HttpURLConnection);try{conn.requestMethod="PUT";conn.connectTimeout=15000;conn.readTimeout=30000;conn.doOutput=true;conn.setFixedLengthStreamingMode(length);conn.setRequestProperty("Content-Type",mime);conn.setRequestProperty("File-Path",java.net.URLEncoder.encode(path,java.nio.charset.StandardCharsets.UTF_8.name()).replace("+","%20"));if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token);input.use{src->conn.outputStream.use{dst->src.copyTo(dst)}};val code=conn.responseCode;val body=(if(code in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty();if(code !in 200..299)throw IllegalStateException("HTTP $code: ${body.take(250)}");return body}finally{conn.disconnect()}}
}
